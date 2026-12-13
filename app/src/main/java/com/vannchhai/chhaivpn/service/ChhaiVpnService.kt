package com.vannchhai.chhaivpn.service

import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.VpnService
import android.os.Build
import android.os.ParcelFileDescriptor
import android.util.Log
import androidx.core.app.NotificationCompat
import com.vannchhai.chhaivpn.ChhaiVpnApp
import com.vannchhai.chhaivpn.MainActivity
import com.vannchhai.chhaivpn.R
import com.vannchhai.chhaivpn.core.XrayConfigGenerator
import com.vannchhai.chhaivpn.data.VpnRepository
import com.vannchhai.chhaivpn.model.ConnectionState
import com.vannchhai.chhaivpn.model.TrafficStats
import hev.htproxy.TProxyService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import libv2ray.CoreCallbackHandler
import libv2ray.CoreController
import libv2ray.Libv2ray
import java.io.File

class ChhaiVpnService : VpnService() {

    companion object {
        const val ACTION_START = "com.vannchhai.chhaivpn.START"
        const val ACTION_STOP = "com.vannchhai.chhaivpn.STOP"
        private const val NOTIFICATION_ID = 1001
        private const val TAG = "ChhaiVpnService"

        fun start(context: Context) {
            val intent = Intent(context, ChhaiVpnService::class.java).apply {
                action = ACTION_START
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            val intent = Intent(context, ChhaiVpnService::class.java).apply {
                action = ACTION_STOP
            }
            context.startService(intent)
        }
    }

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var tunInterface: ParcelFileDescriptor? = null
    private var coreController: CoreController? = null
    private var statsJob: Job? = null
    private var currentServerName: String = "ChhaiVPN"

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> stopVpn()
            else -> startVpn()
        }
        return START_STICKY
    }

    private fun startVpn() {
        if (VpnStateManager.connectionState.value == ConnectionState.CONNECTED ||
            VpnStateManager.connectionState.value == ConnectionState.CONNECTING
        ) {
            return
        }

        VpnStateManager.setError(null)
        VpnStateManager.setState(ConnectionState.CONNECTING)
        startForeground(NOTIFICATION_ID, buildNotification("កំពុងភ្ជាប់..."))

        serviceScope.launch {
            try {
                val repo = VpnRepository(applicationContext)
                val servers = repo.getServers()
                val selectedId = repo.getSelectedServerId()
                val profile = servers.firstOrNull { it.id == selectedId } ?: servers.firstOrNull()
                    ?: throw IllegalStateException("មិនទាន់មានម៉ាស៊ីនមេនៅក្នុងបញ្ជីទេ")

                currentServerName = profile.name
                val settings = repo.getSettings()
                val xrayJson = XrayConfigGenerator.generate(profile, settings)

                Libv2ray.initCoreEnv(filesDir.absolutePath, "")
                val controller = Libv2ray.newCoreController(object : CoreCallbackHandler {
                    override fun startup(): Long = 0L
                    override fun shutdown(): Long {
                        serviceScope.launch { stopVpn() }
                        return 0L
                    }
                    override fun onEmitStatus(p0: Long, p1: String?): Long = 0L
                })
                coreController = controller
                controller.startLoop(xrayJson, 0)


                val builder = Builder()
                    .setSession("ChhaiVPN - ${profile.name}")
                    .setMtu(1500)
                    .addAddress("10.0.0.2", 30)
                    .addRoute("0.0.0.0", 0)
                    .addDnsServer(settings.dnsServer)
                    .addDisallowedApplication(packageName)

                if (settings.enableIpv6) {
                    builder.addAddress("fd00::2", 126)
                    builder.addRoute("::", 0)
                }

                tunInterface = builder.establish()
                    ?: throw IllegalStateException("បរាជ័យក្នុងការបង្កើត VPN Tunnel")

                val tunFd = tunInterface!!.fd
                val hevConfigFile = writeHevConfig(settings.enableIpv6)
                val started = TProxyService.TProxyStartService(hevConfigFile.absolutePath, tunFd)
                if (!started) {
                    throw IllegalStateException("បរាជ័យក្នុងការចាប់ផ្តើម hev-socks5-tunnel")
                }

                VpnStateManager.setState(ConnectionState.CONNECTED)
                startStatsLoop()
            } catch (e: Exception) {
                Log.e(TAG, "VPN start failed", e)
                VpnStateManager.setError(e.message ?: "ការភ្ជាប់បានបរាជ័យ")
                stopVpn()
            }
        }
    }

    private fun writeHevConfig(ipv6: Boolean): File {
        val file = File(cacheDir, "hev_tunnel.yml")
        val content = buildString {
            appendLine("tunnel:")
            appendLine("  mtu: 1500")
            appendLine("  ipv4: 10.0.0.2")
            if (ipv6) appendLine("  ipv6: 'fd00::2'")
            appendLine("socks5:")
            appendLine("  port: ${XrayConfigGenerator.SOCKS_PORT}")
            appendLine("  address: 127.0.0.1")
            appendLine("  udp: 'udp'")
            appendLine("misc:")
            appendLine("  task-stack-size: 81920")
        }
        file.writeText(content)
        return file
    }

    private fun startStatsLoop() {
        statsJob?.cancel()
        statsJob = serviceScope.launch {
            var seconds = 0L
            var prevTx = 0L
            var prevRx = 0L
            val downHist = ArrayDeque(List(14) { 0f })
            val upHist = ArrayDeque(List(14) { 0f })

            while (isActive && VpnStateManager.connectionState.value == ConnectionState.CONNECTED) {
                delay(1000)
                seconds++
                val stats = runCatching { TProxyService.TProxyGetStats() }.getOrNull()
                val txBytes = stats?.getOrNull(1) ?: 0L
                val rxBytes = stats?.getOrNull(3) ?: 0L

                val upSpeed = (txBytes - prevTx).coerceAtLeast(0L)
                val downSpeed = (rxBytes - prevRx).coerceAtLeast(0L)
                prevTx = txBytes
                prevRx = rxBytes

                downHist.removeFirst()
                downHist.addLast(downSpeed.toFloat())
                upHist.removeFirst()
                upHist.addLast(upSpeed.toFloat())

                VpnStateManager.updateStats(
                    TrafficStats(
                        uploadSpeedBps = upSpeed,
                        downloadSpeedBps = downSpeed,
                        totalUploadBytes = txBytes,
                        totalDownloadBytes = rxBytes,
                        connectedSeconds = seconds,
                        downloadHistory = downHist.toList(),
                        uploadHistory = upHist.toList()
                    )
                )

                val notifText = "↓ ${formatSpeed(downSpeed)}  ↑ ${formatSpeed(upSpeed)} • $currentServerName"
                val nm = getSystemService(android.app.NotificationManager::class.java)
                nm?.notify(NOTIFICATION_ID, buildNotification(notifText))
            }
        }
    }

    private fun stopVpn() {
        VpnStateManager.setState(ConnectionState.DISCONNECTING)
        statsJob?.cancel()
        runCatching { TProxyService.TProxyStopService() }
        runCatching { coreController?.stopLoop() }
        coreController = null
        runCatching { tunInterface?.close() }
        tunInterface = null
        VpnStateManager.resetStats()
        VpnStateManager.setState(ConnectionState.DISCONNECTED)
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun buildNotification(contentText: String): Notification {
        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val stopIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, ChhaiVpnService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        return NotificationCompat.Builder(this, ChhaiVpnApp.VPN_CHANNEL_ID)
            .setContentTitle("ChhaiVPN")
            .setContentText(contentText)
            .setSmallIcon(R.drawable.ic_vpn_tile)
            .setOngoing(true)
            .setContentIntent(openIntent)
            .addAction(0, "ផ្តាច់", stopIntent)
            .build()
    }

    private fun formatSpeed(bytesPerSec: Long): String {
        return when {
            bytesPerSec < 1024 -> "${bytesPerSec} B/s"
            bytesPerSec < 1024 * 1024 -> "${bytesPerSec / 1024} KB/s"
            else -> String.format("%.1f MB/s", bytesPerSec / (1024.0 * 1024.0))
        }
    }

    override fun onRevoke() {
        stopVpn()
        super.onRevoke()
    }

    override fun onDestroy() {
        stopVpn()
        serviceScope.cancel()
        super.onDestroy()
    }
}
