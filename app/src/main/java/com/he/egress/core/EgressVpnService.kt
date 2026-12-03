package com.he.egress.core

import android.app.*
import android.content.Context
import android.content.Intent
import android.net.VpnService
import android.os.Build
import android.os.ParcelFileDescriptor
import android.util.Log
import kotlinx.coroutines.*
import java.io.File

class EgressVpnService : VpnService() {

    companion object {
        const val ACTION_START = "com.he.egress.VPN.START"
        const val ACTION_STOP = "com.he.egress.VPN.STOP"
        const val EXTRA_HOST = "host"
        const val EXTRA_PORT = "port"
        const val EXTRA_USER = "user"
        const val EXTRA_PASS = "pass"
        private const val CHANNEL_ID = "egress.vpn"
        private const val NOTIF_ID = 0xE902
        private const val TAG = "EgressVpn"

        init {
            System.loadLibrary("egress-jni")
        }
    }

    private external fun startTunnel(tunFd: Int, configPath: String): Int

    private var vpnInterface: ParcelFileDescriptor? = null
    private var tunnelThread: Thread? = null
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private var isRunning = false

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopTunnel()
            return START_NOT_STICKY
        }

        val host = intent?.getStringExtra(EXTRA_HOST) ?: return START_NOT_STICKY
        val port = intent.getIntExtra(EXTRA_PORT, 1080)
        val user = intent.getStringExtra(EXTRA_USER) ?: ""
        val pass = intent.getStringExtra(EXTRA_PASS) ?: ""

        createNotificationChannel()
        startForeground(NOTIF_ID, buildNotification())
        setupVpn(host, port, user, pass)
        return START_STICKY
    }

    private fun setupVpn(host: String, port: Int, user: String, pass: String) {
        if (isRunning) stopTunnel()
        isRunning = true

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
        
        // We deny the app itself from routing so it doesn't loop
        builder.addDisallowedApplication(packageName)

        vpnInterface = builder.establish()

        if (vpnInterface == null) {
            Log.e(TAG, "VPN interface failed to establish")
            stopSelf()
            return
        }

        // Write the YAML config for hev-socks5-tunnel
        val configFile = File(cacheDir, "socks5.yml")
        configFile.writeText("""
            tunnel:
              mtu: 1500
            socks5:
              port: 0
              address: $host
              udp: 'udp'
              username: '$user'
              password: '$pass'
            misc:
              task-stack-size: 20480
              connect-timeout: 5000
              read-write-timeout: 60000
              log-file: stderr
              log-level: warn
        """.trimIndent())

        tunnelThread = Thread {
            try {
                Log.i(TAG, "Starting tunnel thread...")
                val fd = vpnInterface!!.fd
                val ret = startTunnel(fd, configFile.absolutePath)
                Log.i(TAG, "Tunnel exited with $ret")
            } catch (e: Exception) {
                Log.e(TAG, "Tunnel crashed", e)
            }
        }
        tunnelThread?.start()
    }

    private fun stopTunnel() {
        isRunning = false
        tunnelThread?.interrupt()
        tunnelThread = null
        vpnInterface?.close()
        vpnInterface = null
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        stopTunnel()
        scope.cancel()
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
        val stopIntent = PendingIntent.getService(
            this, 1, Intent(this, EgressVpnService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_IMMUTABLE
        )
        return Notification.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_lock)
            .setContentTitle("egress · tunnel active")
            .setOngoing(true)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "disconnect", stopIntent)
            .build()
    }
}
