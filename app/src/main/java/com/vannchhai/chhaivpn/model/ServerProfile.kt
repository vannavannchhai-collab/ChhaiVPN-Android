package com.vannchhai.chhaivpn.model

import java.util.UUID

enum class VpnProtocol(val label: String) {
    VLESS("VLESS"),
    VMESS("VMess"),
    TROJAN("Trojan"),
    SHADOWSOCKS("SS")
}

enum class ConnectionState {
    DISCONNECTED,
    CONNECTING,
    CONNECTED,
    DISCONNECTING
}

enum class RoutingMode(val labelKm: String) {
    GLOBAL("ប្រើប្រាស់គ្រប់កម្មវិធី (Global)"),
    BYPASS_LAN("រំលងបណ្តាញក្នុងស្រុក (Bypass LAN)")
}

data class ServerProfile(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val protocol: VpnProtocol,
    val address: String,
    val port: Int,
    val uuidOrPassword: String,
    val network: String = "tcp",
    val security: String = "none",
    val sni: String = "",
    val host: String = "",
    val path: String = "/",
    val flow: String = "",
    val fingerprint: String = "chrome",
    val publicKey: String = "",
    val shortId: String = "",
    val alpn: String = "",
    val method: String = "aes-256-gcm",
    val pingMs: Int? = null,
    val rawUri: String = "",
    val flag: String = "🌐",
    val isBuiltIn: Boolean = false
)

data class TrafficStats(
    val uploadSpeedBps: Long = 0L,
    val downloadSpeedBps: Long = 0L,
    val totalUploadBytes: Long = 0L,
    val totalDownloadBytes: Long = 0L,
    val connectedSeconds: Long = 0L,
    val downloadHistory: List<Float> = List(14) { 0f },
    val uploadHistory: List<Float> = List(14) { 0f }
)

data class AppSettings(
    val routingMode: RoutingMode = RoutingMode.BYPASS_LAN,
    val dnsServer: String = "1.1.1.1",
    val fallbackDns: String = "8.8.8.8",
    val enableIpv6: Boolean = false,
    val subscriptionUrl: String = ""
)
