package com.he.egress.core

import android.app.*
import android.content.Intent
import android.graphics.drawable.Icon
import android.net.VpnService
import android.os.ParcelFileDescriptor
import android.util.Log
import com.he.egress.MainActivity
import com.he.egress.vm.ProxyState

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

    private external fun StartBox(configJSON: String): Int
    private external fun StopBox(): Int

    private var isRunning = false
    private var vpnInterface: ParcelFileDescriptor? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopTunnel()
                return START_NOT_STICKY
            }
            ACTION_START -> {
                val profileId = intent.getStringExtra(EXTRA_PROFILE_ID)
                    ?: return START_NOT_STICKY
                createNotificationChannel()
                startForeground(NOTIF_ID, buildNotification())
                setupTunnel(profileId)
            }
        }
        return START_STICKY
    }

    private fun setupTunnel(profileId: String) {
        if (isRunning) stopTunnel()
        TunnelState.set(ProxyState.CONNECTING)

        val store = ProfileStore(this)
        val profile = store.loadAll().firstOrNull { it.id == profileId }
        if (profile == null || !profile.hasProxy) {
            Log.e(TAG, "profile missing or has no proxy")
            fail(); return
        }
        val proxy = profile.proxy!!
        if (proxy.type != ProxyType.SOCKS5) {
            Log.e(TAG, "only SOCKS5 is supported in this build")
            fail(); return
        }
        if (profile.appAllowlist.isEmpty()) {
            Log.e(TAG, "app allowlist is empty — refusing to start")
            fail(); return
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

        builder.addDisallowedApplication(packageName)
        for (pkg in profile.appAllowlist) {
            try { builder.addAllowedApplication(pkg) }
            catch (e: Exception) { Log.w(TAG, "skip app $pkg", e) }
        }

        val pfd = try { builder.establish() } catch (e: Exception) {
            Log.e(TAG, "establish failed", e); null
        }
        if (pfd == null) { fail(); return }
        vpnInterface = pfd

        val fd = pfd.detachFd()
        Log.i(TAG, "tun fd=$fd for profile=${profile.name}")

        val configJSON = try {
            SingBoxConfig.build(profile, fd)
        } catch (e: Exception) {
            Log.e(TAG, "config gen failed", e)
            fail(); return
        }

        val result = StartBox(configJSON)
        if (result != 0) {
            Log.e(TAG, "StartBox returned $result")
            fail(); return
        }

        isRunning = true
        TunnelState.set(ProxyState.CONNECTED)
        Log.i(TAG, "tunnel UP")
    }

    private fun fail() {
        TunnelState.set(ProxyState.ERROR)
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun stopTunnel() {
        if (isRunning) runCatching { StopBox() }
        isRunning = false
        runCatching { vpnInterface?.close() }
        vpnInterface = null
        TunnelState.set(ProxyState.OFFLINE)
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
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
