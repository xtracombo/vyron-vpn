package com.vyron.vpn

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.net.VpnService
import android.os.Build
import android.os.ParcelFileDescriptor
import hev.htproxy.TProxyService
import java.io.File

class VpnService : VpnService() {

    companion object {
        const val ACTION_START = "com.vyron.vpn.START"
        const val ACTION_STOP = "com.vyron.vpn.STOP"

        private const val CHANNEL_ID = "vyron_vpn_channel"
        private const val NOTIFICATION_ID = 1001
    }

    private var vpnInterface: ParcelFileDescriptor? = null
    private var hevService: TProxyService? = null

    override fun onStartCommand(
        intent: Intent?,
        flags: Int,
        startId: Int
    ): Int {

        when (intent?.action) {
            ACTION_STOP -> {
                stopVpn()
                return START_NOT_STICKY
            }

            ACTION_START -> {
                startForeground(
                    NOTIFICATION_ID,
                    createNotification("Menyiapkan koneksi...")
                )

                startVpn()
            }
        }

        return START_NOT_STICKY
    }

    private fun startVpn() {
        try {
            if (vpnInterface != null) return

            val builder = Builder()
                .setSession("VYRON VPN")
                .setMtu(1500)
                .addAddress("10.0.0.2", 32)
                .addRoute("0.0.0.0", 0)
                .addDnsServer("1.1.1.1")

            vpnInterface = builder.establish()
                ?: throw Exception("Gagal membuat interface VPN")

            val configFile = File(filesDir, "hev-config.yaml")

            assets.open("hev-config.yaml").use { input ->
                configFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            }

            hevService = TProxyService()

            val started = hevService!!.TProxyStartService(
                configFile.absolutePath,
                vpnInterface!!.fd
            )

            if (!started) {
                throw Exception("HEV gagal dijalankan")
            }

        } catch (e: Exception) {
            stopVpn()
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
        }
    }

    private fun stopVpn() {
        try {
            hevService?.TProxyStopService()
        } catch (_: Exception) {
        }

        hevService = null

        try {
            vpnInterface?.close()
        } catch (_: Exception) {
        }

        vpnInterface = null

        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun createNotification(message: String): Notification {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "VYRON VPN",
                NotificationManager.IMPORTANCE_LOW
            )

            getSystemService(NotificationManager::class.java)
                .createNotificationChannel(channel)
        }

        return Notification.Builder(this, CHANNEL_ID)
            .setContentTitle("VYRON VPN")
            .setContentText(message)
            .setSmallIcon(android.R.drawable.stat_sys_warning)
            .setOngoing(true)
            .build()
    }

    override fun onRevoke() {
        stopVpn()
        super.onRevoke()
    }

    override fun onDestroy() {
        try {
            hevService?.TProxyStopService()
            vpnInterface?.close()
        } catch (_: Exception) {
        }

        hevService = null
        vpnInterface = null

        super.onDestroy()
    }
}
