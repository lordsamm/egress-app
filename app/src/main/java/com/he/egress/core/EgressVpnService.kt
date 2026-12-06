package com.he.egress.core

import android.app.*
import android.content.Intent
import android.graphics.drawable.Icon
import android.net.VpnService
import android.os.ParcelFileDescriptor
import android.util.Log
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
        private const val TAG = "EgressVpn"

        init {
            System.loadLibrary("egress_singbox")
        }
    }

    private external fun StartTun2Socks(tunFd: Int, proxyUrl: String, logPath: String): Int
    private external fun StopTun2Socks(): Int

    private var isRunning = false
    private var vpnInterface: ParcelFileDescriptor? = null
    private var currentFd: Int = -1

    private fun log(msg: String) {
        try {
            File(filesDir, "egress.log").appendText("[${System.currentTimeMillis()}] $msg\n")
        } catch (_: Exception) { }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                log("K: ACTION_STOP received")
                stopTunnel()
                return START_NOT_STICKY
            }
            ACTION_START -> {
                val profileId = intent.getStringExtra(EXTRA_PROFILE_ID)
                    ?: run { log("K: missing profileId"); return START_NOT_STICKY }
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
        if (profile == null || !profile.hasProxy) {
            log("K: profile missing or has no proxy"); fail(); return
        }
        log("K: profile=${profile.name} allowlist=${profile.appAllowlist.size}")

        if (profile.appAllowlist.isEmpty()) {
            log("K: app allowlist empty"); fail(); return
        }

        val builder = Builder()
            .setSession("egress")
            .setMtu(1500)
            .addAddress("10.0.0.2", 32)
            .addRoute("0.0.0.0", 0)
            .addDnsServer("1.1.1.1")
            .setBlocking(true)
            .setConfigureIntent(
                PendingIntent.getActivity(
                    this, 0, Intent(this, MainActivity::class.java),
                    PendingIntent.FLAG_IMMUTABLE
                )
            )

        for (pkg in profile.appAllowlist) {
            try {
                builder.addAllowedApplication(pkg)
                log("K: allow $pkg")
            } catch (e: Exception) {
                log("K: skip $pkg ${e.message}")
            }
        }

        val pfd = try { builder.establish() } catch (e: Exception) {
            log("K: establish exception: ${e.message}"); null
        }
        if (pfd == null) { log("K: establish returned null"); fail(); return }

        val fd = pfd.detachFd()
        vpnInterface = null
        currentFd = fd
        log("K: tun fd=$fd")

        val proxyUrl = try {
            SingBoxConfig.buildProxyUrl(profile)
        } catch (e: Exception) {
            log("K: url build failed: ${e.message}")
            closeFd()
            fail()
            return
        }
        log("K: proxyUrl=$proxyUrl")

        val logPath = File(filesDir, "egress.log").absolutePath
        log("K: calling StartTun2Socks fd=$fd")
        val result = try { StartTun2Socks(fd, proxyUrl, logPath) } catch (e: Throwable) {
            log("K: StartTun2Socks threw: ${e.javaClass.simpleName}: ${e.message}")
            -98
        }
        log("K: StartTun2Socks returned $result")

        if (result != 0) {
            closeFd()
            log("K: closed fd, tearing down")
            fail()
            return
        }

        isRunning = true
        TunnelState.set(ProxyState.CONNECTED)
        log("K: tunnel UP")
    }

    private fun closeFd() {
        val fd = currentFd
        currentFd = -1
        if (fd >= 0) {
            // adoptFd wraps the raw int back into a PFD and closes it properly
            try { ParcelFileDescriptor.adoptFd(fd).close() } catch (_: Exception) {}
        }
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
        if (isRunning) {
            // StopBox will close the fd internally; mark ours as invalid first
            // so we don't double-close on the next line
            currentFd = -1
            try { StopTun2Socks() } catch (_: Exception) {}
        }
        isRunning = false
        closeFd()
        TunnelState.set(ProxyState.OFFLINE)
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        log("K: onDestroy")
        stopTunnel()
        super.onDestroy()
    }

    private fun createNotificationChannel() {
        val cm = getSystemService(NotificationManager::class.java)
        if (cm.getNotificationChannel(CHANNEL_ID) == null) {
            cm.createNotificationChannel(
                NotificationChannel(CHANNEL_ID, "Egress Tunnel", NotificationManager.IMPORTANCE_LOW)
            )
        }
    }

    private fun buildNotification(): Notification {
        val stop = PendingIntent.getService(
            this, 1, Intent(this, EgressVpnService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_IMMUTABLE
        )
        return Notification.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_lock)
            .setContentTitle("egress · tunnel active")
            .setOngoing(true)
            .addAction(
                Notification.Action.Builder(
                    Icon.createWithResource(this, android.R.drawable.ic_menu_close_clear_cancel),
                    "disconnect",
                    stop
                ).build()
            )
            .build()
    }
}
