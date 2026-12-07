package com.he.egress.core

import android.app.*
import android.content.Context
import android.content.Intent
import android.graphics.drawable.Icon
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkRequest
import android.net.VpnService
import android.os.ParcelFileDescriptor
import com.he.egress.MainActivity
import com.he.egress.vm.ProxyState
import java.io.File

class EgressVpnService : VpnService() {
    companion object {
        const val ACTION_START = "com.he.egress.VPN.START"
        const val ACTION_STOP = "com.he.egress.VPN.STOP"
        const val EXTRA_PROFILE_ID = "profile_id"
        private const val CHANNEL_ID = "egress.vpn"
        private const val NOTIF_ID = 0xE902

        init { System.loadLibrary("egress_singbox") }
    }

    private external fun StartTun2Socks(tunFd: Int, proxyUrl: String, logPath: String): Int
    private external fun StopTun2Socks(): Int

    private var isRunning = false
    private var vpnInterface: ParcelFileDescriptor? = null
    private var currentFd: Int = -1
    private var connectivityManager: ConnectivityManager? = null
    private var networkCallback: ConnectivityManager.NetworkCallback? = null

    private fun log(msg: String) {
        try { File(filesDir, "egress.log").appendText("[${System.currentTimeMillis()}] $msg\n") } catch (_: Exception) { }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val store = ProfileStore(this)
        
        if (store.isKilled && intent?.action != ACTION_STOP) {
            log("K: service restarted in KILLED state. Blocking traffic.")
            createNotificationChannel()
            startForeground(NOTIF_ID, buildNotification("Kill Switch Active"))
            TunnelState.set(ProxyState.KILLED)
            
            val builder = Builder().setSession("egress").setMtu(1500).addAddress("10.0.0.2", 32)
                .addRoute("0.0.0.0", 0).addDnsServer("1.1.1.1").setBlocking(true)
            
            val activeProfile = store.loadAll().firstOrNull { it.id == store.activeId }
            activeProfile?.appAllowlist?.forEach { pkg -> 
                try { builder.addAllowedApplication(pkg) } catch (_: Exception) {} 
            }
            vpnInterface = builder.establish()
            return START_STICKY
        }

        when (intent?.action) {
            ACTION_STOP -> { log("K: ACTION_STOP received"); stopTunnel(); return START_NOT_STICKY }
            ACTION_START -> {
                val profileId = intent.getStringExtra(EXTRA_PROFILE_ID) ?: run { log("K: missing profileId"); return START_NOT_STICKY }
                createNotificationChannel()
                startForeground(NOTIF_ID, buildNotification())
                setupTunnel(profileId)
            }
        }
        return START_STICKY
    }

    private fun setupTunnel(profileId: String) {
        log("K: setupTunnel start")
        if (isRunning) stopTunnel()
        TunnelState.set(ProxyState.CONNECTING)

        val store = ProfileStore(this)
        val profile = store.loadAll().firstOrNull { it.id == profileId }
        if (profile == null || !profile.hasProxy) { log("K: profile missing"); fail(); return }
        if (profile.appAllowlist.isEmpty()) { log("K: allowlist empty"); fail(); return }

        val builder = Builder().setSession("egress").setMtu(1500).addAddress("10.0.0.2", 32)
            .addRoute("0.0.0.0", 0).addDnsServer("1.1.1.1").setBlocking(true)
            .setConfigureIntent(PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE))

        for (pkg in profile.appAllowlist) {
            try { builder.addAllowedApplication(pkg); log("K: allow $pkg") } catch (e: Exception) { log("K: skip $pkg") }
        }

        val pfd = try { builder.establish() } catch (e: Exception) { log("K: establish exception"); null }
        if (pfd == null) { log("K: establish returned null"); fail(); return }

        val fd = pfd.detachFd()
        currentFd = fd
        log("K: tun fd=$fd")

        val proxyUrl = try { SingBoxConfig.buildProxyUrl(profile) } catch (e: Exception) { closeFd(); fail(); return }
        log("K: proxyUrl=$proxyUrl")

        setupConnectivityListener()

        val logPath = File(filesDir, "egress.log").absolutePath
        val result = try { StartTun2Socks(fd, proxyUrl, logPath) } catch (e: Throwable) { -98 }
        
        if (result != 0) {
            log("K: KILL SWITCH ENGAGED. TUN kept open, internet blocked.")
            store.isKilled = true
            TunnelState.set(ProxyState.KILLED)
            updateNotification("Kill Switch Active")
            return
        }

        isRunning = true
        TunnelState.set(ProxyState.CONNECTED)
        log("K: tunnel UP")
    }

    private fun setupConnectivityListener() {
        connectivityManager = getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val request = NetworkRequest.Builder().build()
        
        networkCallback = object : ConnectivityManager.NetworkCallback() {
            override fun onLost(network: Network) {
                super.onLost(network)
                log("K: Network LOST. Forcing kill switch.")
                if (TunnelState.state.value == ProxyState.CONNECTED) {
                    TunnelState.set(ProxyState.KILLED)
                    updateNotification("Kill Switch Active (No Net)")
                }
            }
            override fun onAvailable(network: Network) {
                super.onAvailable(network)
                log("K: Network AVAILABLE.")
            }
        }
        connectivityManager?.registerNetworkCallback(request, networkCallback!!)
    }

    private fun closeFd() {
        val fd = currentFd; currentFd = -1
        if (fd >= 0) try { ParcelFileDescriptor.adoptFd(fd).close() } catch (_: Exception) {}
        try { vpnInterface?.close() } catch (_: Exception) {}
        vpnInterface = null
    }

    private fun fail() {
        TunnelState.set(ProxyState.ERROR)
        closeFd()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun stopTunnel() {
        log("K: stopTunnel")
        val store = ProfileStore(this)
        store.isKilled = false
        if (isRunning) { currentFd = -1; try { StopTun2Socks() } catch (_: Exception) {} }
        isRunning = false
        closeFd()
        networkCallback?.let { connectivityManager?.unregisterNetworkCallback(it) }
        TunnelState.set(ProxyState.OFFLINE)
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() { log("K: onDestroy"); stopTunnel(); super.onDestroy() }

    private fun createNotificationChannel() {
        val cm = getSystemService(NotificationManager::class.java)
        if (cm.getNotificationChannel(CHANNEL_ID) == null) {
            cm.createNotificationChannel(NotificationChannel(CHANNEL_ID, "Egress Tunnel", NotificationManager.IMPORTANCE_LOW))
        }
    }

    private fun updateNotification(text: String) {
        getSystemService(NotificationManager::class.java).notify(NOTIF_ID, buildNotification(text))
    }

    private fun buildNotification(text: String = "egress · tunnel active"): Notification {
        val stop = PendingIntent.getService(this, 1, Intent(this, EgressVpnService::class.java).setAction(ACTION_STOP), PendingIntent.FLAG_IMMUTABLE)
        return Notification.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_lock)
            .setContentTitle(text)
            .setOngoing(true)
            .addAction(Notification.Action.Builder(Icon.createWithResource(this, android.R.drawable.ic_menu_close_clear_cancel), "disconnect", stop).build())
            .build()
    }
}
