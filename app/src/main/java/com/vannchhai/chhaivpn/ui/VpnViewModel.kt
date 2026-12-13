package com.vannchhai.chhaivpn.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.vannchhai.chhaivpn.core.ConfigParser
import com.vannchhai.chhaivpn.core.XrayConfigGenerator
import com.vannchhai.chhaivpn.data.BuiltInServers
import com.vannchhai.chhaivpn.data.VpnRepository
import com.vannchhai.chhaivpn.model.AppSettings
import com.vannchhai.chhaivpn.model.ConnectionState
import com.vannchhai.chhaivpn.model.ServerProfile
import com.vannchhai.chhaivpn.service.ChhaiVpnService
import com.vannchhai.chhaivpn.service.VpnStateManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.InetSocketAddress
import java.net.Proxy
import java.net.Socket
import java.util.concurrent.TimeUnit
import javax.net.ssl.SNIHostName
import javax.net.ssl.SSLParameters
import javax.net.ssl.SSLSocket
import javax.net.ssl.SSLSocketFactory

class VpnViewModel(application: Application) : AndroidViewModel(application) {
    private val repo = VpnRepository(application)
    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    val connectionState = VpnStateManager.connectionState
    val trafficStats = VpnStateManager.trafficStats
    val lastError = VpnStateManager.lastError

    private val _servers = MutableStateFlow<List<ServerProfile>>(repo.getServers())
    val servers: StateFlow<List<ServerProfile>> = _servers.asStateFlow()

    private val _selectedServerId = MutableStateFlow(
        repo.getSelectedServerId() ?: _servers.value.firstOrNull()?.id ?: ""
    )
    val selectedServerId: StateFlow<String> = _selectedServerId.asStateFlow()

    private val _settings = MutableStateFlow(repo.getSettings())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    private val _uiMessage = MutableStateFlow<String?>(null)
    val uiMessage: StateFlow<String?> = _uiMessage.asStateFlow()

    private val _isTestingPing = MutableStateFlow(false)
    val isTestingPing: StateFlow<Boolean> = _isTestingPing.asStateFlow()

    private val _isUpdatingServers = MutableStateFlow(false)
    val isUpdatingServers: StateFlow<Boolean> = _isUpdatingServers.asStateFlow()

    init {
        val autoUrl = _settings.value.subscriptionUrl.ifBlank { BuiltInServers.REMOTE_CONFIG_URL }
        if (autoUrl.startsWith("http")) {
            refreshRemoteServers(autoUrl, silent = true)
        }
    }

    fun selectServer(id: String) {
        _selectedServerId.value = id
        repo.setSelectedServerId(id)
    }

    fun toggleConnection() {
        val ctx = getApplication<Application>()
        if (connectionState.value.name in listOf("CONNECTED", "CONNECTING")) {
            ChhaiVpnService.stop(ctx)
        } else {
            ChhaiVpnService.start(ctx)
        }
    }

    fun importFromText(raw: String) {
        val parsed = ConfigParser.parseMultiple(raw)
        if (parsed.isEmpty()) {
            _uiMessage.value = "រកមិនឃើញតំណ VLESS / VMess / Trojan / SS ត្រឹមត្រូវទេ"
            return
        }
        val updated = parsed + _servers.value
        _servers.value = updated
        repo.saveServers(updated)
        selectServer(parsed.first().id)
        _uiMessage.value = "បាននាំចូលម៉ាស៊ីនមេចំនួន ${parsed.size} ដោយជោគជ័យ"
    }

    fun importSubscription(url: String) {
        if (!url.startsWith("http")) {
            _uiMessage.value = "តំណ Subscription មិនត្រឹមត្រូវទេ"
            return
        }
        refreshRemoteServers(url.trim(), silent = false)
    }

    fun refreshOwnerOrSubServers() {
        val url = _settings.value.subscriptionUrl.ifBlank { BuiltInServers.REMOTE_CONFIG_URL }
        if (url.startsWith("http")) {
            refreshRemoteServers(url, silent = false)
        } else {
            val builtIn = BuiltInServers.getDefaultServers()
            val userAdded = _servers.value.filterNot { it.isBuiltIn }
            val merged = builtIn + userAdded
            _servers.value = merged
            repo.saveServers(merged)
            if (merged.none { it.id == _selectedServerId.value }) {
                merged.firstOrNull()?.let { selectServer(it.id) }
            }
            _uiMessage.value = "បានធ្វើបច្ចុប្បន្នភាពម៉ាស៊ីនមេស្រាប់ចំនួន ${builtIn.size}"
        }
    }

    private fun refreshRemoteServers(url: String, silent: Boolean) {
        if (_isUpdatingServers.value) return
        _isUpdatingServers.value = true
        viewModelScope.launch {
            try {
                val body = withContext(Dispatchers.IO) {
                    val req = Request.Builder().url(url).build()
                    httpClient.newCall(req).execute().use { resp ->
                        if (!resp.isSuccessful) error("HTTP ${resp.code}")
                        resp.body?.string().orEmpty()
                    }
                }
                val parsed = ConfigParser.parseMultiple(body, markBuiltIn = true)
                if (parsed.isNotEmpty()) {
                    val userAdded = _servers.value.filterNot { it.isBuiltIn }
                    val merged = parsed + userAdded
                    _servers.value = merged
                    repo.saveServers(merged)
                    if (merged.none { it.id == _selectedServerId.value }) {
                        selectServer(parsed.first().id)
                    }
                    updateSettings(_settings.value.copy(subscriptionUrl = url))
                    if (!silent) {
                        _uiMessage.value = "បានធ្វើបច្ចុប្បន្នភាពម៉ាស៊ីនមេ ${parsed.size} ដោយជោគជ័យ"
                    }
                } else if (!silent) {
                    _uiMessage.value = "មិនមានម៉ាស៊ីនមេនៅក្នុងតំណនេះទេ"
                }
            } catch (e: Exception) {
                if (!silent) _uiMessage.value = "បញ្ហាធ្វើបច្ចុប្បន្នភាព៖ ${e.message}"
            } finally {
                _isUpdatingServers.value = false
            }
        }
    }

    fun deleteServer(id: String) {
        val updated = _servers.value.filterNot { it.id == id }
        _servers.value = updated
        repo.saveServers(updated)
        if (_selectedServerId.value == id) {
            updated.firstOrNull()?.let { selectServer(it.id) }
        }
    }

    fun testAllPings() {
        if (_isTestingPing.value) return
        _isTestingPing.value = true
        viewModelScope.launch {
            val current = _servers.value
            val activeId = _selectedServerId.value
            val isConnected = connectionState.value == ConnectionState.CONNECTED
            val tested = withContext(Dispatchers.IO) {
                current.map { server ->
                    async {
                        val ping = if (isConnected && server.id == activeId) {
                            measureHttp204ViaProxy().let { if (it > 0) it else measureRealServerPing(server) }
                        } else {
                            measureRealServerPing(server)
                        }
                        server.copy(pingMs = ping)
                    }
                }.awaitAll()
            }
            _servers.value = tested
            repo.saveServers(tested)
            _isTestingPing.value = false
        }
    }

    private fun measureHttp204ViaProxy(): Int {
        return runCatching {
            val proxyClient = OkHttpClient.Builder()
                .proxy(Proxy(Proxy.Type.HTTP, InetSocketAddress("127.0.0.1", XrayConfigGenerator.HTTP_PORT)))
                .connectTimeout(3, TimeUnit.SECONDS)
                .readTimeout(3, TimeUnit.SECONDS)
                .build()
            val req = Request.Builder().url("https://www.gstatic.com/generate_204").build()
            val start = System.currentTimeMillis()
            proxyClient.newCall(req).execute().use { resp ->
                if (resp.code in 200..299) (System.currentTimeMillis() - start).toInt() else -1
            }
        }.getOrDefault(-1)
    }

    private fun measureRealServerPing(server: ServerProfile): Int {
        return runCatching {
            val start = System.currentTimeMillis()
            if (server.security.equals("tls", ignoreCase = true)) {
                val sniHost = server.sni.ifBlank { server.host.ifBlank { server.address } }
                Socket().use { rawSocket ->
                    rawSocket.connect(InetSocketAddress(server.address, server.port), 2500)
                    rawSocket.soTimeout = 2500
                    val sslFactory = SSLSocketFactory.getDefault() as SSLSocketFactory
                    val sslSocket = sslFactory.createSocket(rawSocket, sniHost, server.port, true) as SSLSocket
                    sslSocket.sslParameters = SSLParameters().apply {
                        serverNames = listOf(SNIHostName(sniHost))
                    }
                    sslSocket.startHandshake()

                    if (server.network.equals("ws", ignoreCase = true)) {
                        val wsHost = server.host.ifBlank { sniHost }
                        val wsPath = server.path.ifBlank { "/" }
                        val req = listOf(
                            "GET $wsPath HTTP/1.1",
                            "Host: $wsHost",
                            "Upgrade: websocket",
                            "Connection: Upgrade",
                            "Sec-WebSocket-Key: dGhlIHNhbXBsZSBub25jZQ==",
                            "Sec-WebSocket-Version: 13",
                            "",
                            ""
                        ).joinToString(String(charArrayOf(13.toChar(), 10.toChar())))
                        sslSocket.outputStream.write(req.toByteArray(Charsets.UTF_8))
                        sslSocket.outputStream.flush()

                        val statusLine = BufferedReader(InputStreamReader(sslSocket.inputStream)).readLine().orEmpty()
                        val code = statusLine.split(" ").getOrNull(1)?.toIntOrNull() ?: 0
                        if (code in listOf(502, 503, 520, 521, 522, 523, 524)) {
                            return -1
                        }
                    }
                }
            } else {
                Socket().use { socket ->
                    socket.connect(InetSocketAddress(server.address, server.port), 2500)
                }
            }
            (System.currentTimeMillis() - start).toInt()
        }.getOrDefault(-1)
    }

    fun updateSettings(newSettings: AppSettings) {
        _settings.value = newSettings
        repo.saveSettings(newSettings)
    }

    fun clearMessage() {
        _uiMessage.value = null
    }
}
