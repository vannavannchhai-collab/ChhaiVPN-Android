package com.vannchhai.chhaivpn

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build

class ChhaiVpnApp : Application() {
    companion object {
        const val VPN_CHANNEL_ID = "chhaivpn_tunnel_channel"
    }

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                VPN_CHANNEL_ID,
                "ការភ្ជាប់ ChhaiVPN",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "បង្ហាញស្ថានភាព និងល្បឿនអ៊ីនធឺណិតរបស់ ChhaiVPN"
                setShowBadge(false)
            }
            val nm = getSystemService(NotificationManager::class.java)
            nm?.createNotificationChannel(channel)
        }
    }
}
