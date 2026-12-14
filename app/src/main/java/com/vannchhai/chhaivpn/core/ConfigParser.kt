package com.vannchhai.chhaivpn.core

import android.util.Base64
import com.google.gson.Gson
import com.google.gson.JsonObject
import com.vannchhai.chhaivpn.model.ServerProfile
import com.vannchhai.chhaivpn.model.VpnProtocol
import java.net.URI
import java.net.URLDecoder

object ConfigParser {
    private val gson = Gson()

    fun parseMultiple(input: String, markBuiltIn: Boolean = false): List<ServerProfile> {
        val trimmed = input.trim()
        val decoded = if (!trimmed.contains("://") && trimmed.length > 16) {
            runCatching { decodeBase64(trimmed) }.getOrDefault(trimmed)
        } else {
            trimmed
        }

        return decoded.lines()
            .map { it.trim() }
            .filter { it.isNotEmpty() && !it.startsWith("#") }
            .mapNotNull { parseSingle(it)?.copy(isBuiltIn = markBuiltIn) }
    }

    fun parseSingle(uriStr: String): ServerProfile? {
        return runCatching {
            when {
                uriStr.startsWith("vless://", ignoreCase = true) -> parseVless(uriStr)
                uriStr.startsWith("trojan://", ignoreCase = true) -> parseTrojan(uriStr)
                uriStr.startsWith("vmess://", ignoreCase = true) -> parseVmess(uriStr)
                uriStr.startsWith("ss://", ignoreCase = true) -> parseShadowsocks(uriStr)
                else -> null
            }
        }.getOrNull()
    }

    private fun parseVless(raw: String): ServerProfile {
        val uri = URI(raw)
        val uuid = uri.userInfo ?: ""
        val host = uri.host ?: ""
        val port = if (uri.port > 0) uri.port else 443
        val params = parseQuery(uri.rawQuery)
        val name = uri.fragment?.let { decodeUrl(it) }?.ifBlank { "$host:$port" } ?: "$host:$port"
        val defaultSec = if (port == 443) "tls" else "none"

        return ServerProfile(
            name = name,
            protocol = VpnProtocol.VLESS,
            address = host,
            port = port,
            uuidOrPassword = uuid,
            network = params["type"] ?: "tcp",
            security = params["security"]?.ifBlank { defaultSec } ?: defaultSec,
            sni = params["sni"] ?: params["peer"] ?: "",
            host = params["host"] ?: "",
            path = params["path"]?.let { decodeUrl(it) } ?: "/",
            flow = params["flow"] ?: "",
            fingerprint = params["fp"] ?: "chrome",
            publicKey = params["pbk"] ?: "",
            shortId = params["sid"] ?: "",
            alpn = params["alpn"] ?: "",
            rawUri = raw,
            flag = inferFlag(name)
        )
    }

    private fun parseTrojan(raw: String): ServerProfile {
        val uri = URI(raw)
        val password = uri.userInfo ?: ""
        val host = uri.host ?: ""
        val port = if (uri.port > 0) uri.port else 443
        val params = parseQuery(uri.rawQuery)
        val name = uri.fragment?.let { decodeUrl(it) }?.ifBlank { "$host:$port" } ?: "$host:$port"

        return ServerProfile(
            name = name,
            protocol = VpnProtocol.TROJAN,
            address = host,
            port = port,
            uuidOrPassword = password,
            network = params["type"] ?: "tcp",
            security = params["security"] ?: "tls",
            sni = params["sni"] ?: host,
            host = params["host"] ?: "",
            path = params["path"]?.let { decodeUrl(it) } ?: "/",
            fingerprint = params["fp"] ?: "chrome",
            alpn = params["alpn"] ?: "",
            rawUri = raw,
            flag = inferFlag(name)
        )
    }

    private fun parseVmess(raw: String): ServerProfile {
        val b64 = raw.removePrefix("vmess://").trim()
        val jsonStr = decodeBase64(b64)
        val obj = gson.fromJson(jsonStr, JsonObject::class.java)
        val name = obj.get("ps")?.asString?.ifBlank { null } ?: "ម៉ាស៊ីនមេ VMess"
        val add = obj.get("add")?.asString ?: ""
        val port = obj.get("port")?.asString?.toIntOrNull() ?: 443
        val id = obj.get("id")?.asString ?: ""
        val net = obj.get("net")?.asString ?: "tcp"
        val tls = obj.get("tls")?.asString ?: "none"
        val sni = obj.get("sni")?.asString ?: ""
        val host = obj.get("host")?.asString ?: ""
        val path = obj.get("path")?.asString ?: "/"

        return ServerProfile(
            name = name,
            protocol = VpnProtocol.VMESS,
            address = add,
            port = port,
            uuidOrPassword = id,
            network = net,
            security = if (tls.equals("tls", true)) "tls" else "none",
            sni = sni.ifBlank { host },
            host = host,
            path = path,
            rawUri = raw,
            flag = inferFlag(name)
        )
    }

    private fun parseShadowsocks(raw: String): ServerProfile {
        val withoutScheme = raw.removePrefix("ss://")
        val hashParts = withoutScheme.split("#", limit = 2)
        val name = if (hashParts.size > 1) decodeUrl(hashParts[1]) else "ម៉ាស៊ីនមេ Shadowsocks"
        val mainPart = hashParts[0]
        val atParts = mainPart.split("@", limit = 2)
        val userInfo = if (atParts[0].contains(":")) atParts[0] else decodeBase64(atParts[0])
        val cred = userInfo.split(":", limit = 2)
        val hostPort = atParts[1].split(":", limit = 2)

        return ServerProfile(
            name = name,
            protocol = VpnProtocol.SHADOWSOCKS,
            address = hostPort[0],
            port = hostPort[1].substringBefore("?").toIntOrNull() ?: 8388,
            uuidOrPassword = cred[1],
            method = cred[0],
            rawUri = raw,
            flag = inferFlag(name)
        )
    }

    private fun parseQuery(query: String?): Map<String, String> {
        if (query.isNullOrBlank()) return emptyMap()
        return query.split("&").mapNotNull { pair ->
            val idx = pair.indexOf('=')
            if (idx > 0) {
                decodeUrl(pair.substring(0, idx)) to decodeUrl(pair.substring(idx + 1))
            } else null
        }.toMap()
    }

    private fun decodeUrl(value: String): String {
        return runCatching { URLDecoder.decode(value, "UTF-8") }.getOrDefault(value)
    }

    private fun decodeBase64(value: String): String {
        val normalized = value.replace('-', '+').replace('_', '/')
        val padded = normalized.padEnd((normalized.length + 3) / 4 * 4, '=')
        return String(Base64.decode(padded, Base64.DEFAULT), Charsets.UTF_8)
    }

    private fun inferFlag(name: String): String {
        val lower = name.lowercase()
        return when {
            lower.contains("sg") || lower.contains("singapore") || name.contains("សិង្ហបុរី") -> "🇸🇬"
            lower.contains("jp") || lower.contains("tokyo") || lower.contains("japan") -> "🇯🇵"
            lower.contains("hk") || lower.contains("hong") -> "🇭🇰"
            lower.contains("us") || lower.contains("america") || lower.contains("san jose") -> "🇺🇸"
            lower.contains("de") || lower.contains("frankfurt") || lower.contains("germany") -> "🇩🇪"
            lower.contains("kh") || lower.contains("cambodia") || name.contains("ខ្មែរ") -> "🇰🇭"
            lower.contains("th") || lower.contains("bangkok") -> "🇹🇭"
            lower.contains("vn") || lower.contains("vietnam") -> "🇻🇳"
            else -> "🌐"
        }
    }
}
