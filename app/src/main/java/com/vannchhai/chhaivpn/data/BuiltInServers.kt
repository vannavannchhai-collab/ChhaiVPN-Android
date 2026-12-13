package com.vannchhai.chhaivpn.data

import com.vannchhai.chhaivpn.core.ConfigParser
import com.vannchhai.chhaivpn.model.ServerProfile

/**
 * ============================================================
 * កន្លែងសម្រាប់ម្ចាស់កម្មវិធីដាក់ Config ស្រាប់ៗ (Owner Configs)
 * ============================================================
 * ១. ដាក់តំណ VLESS / VMess / Trojan / SS របស់អ្នកនៅក្នុង DEFAULT_LINKS
 *    នោះអ្នកប្រើប្រាស់ដំឡើង APK ភ្លាម ឃើញ Server លេងបានភ្លាម!
 * ២. ដាក់តំណ REMOTE_CONFIG_URL (ឧ. GitHub Raw Link ឬ Subscription)
 *    ដើម្បីឲ្យកម្មវិធី Update Server ថ្មីៗដោយស្វ័យប្រវត្តិមិនបាច់ Build APK ថ្មី!
 */
object BuiltInServers {

    // ដាក់តំណ Raw GitHub / Subscription របស់អ្នកនៅទីនេះ (បើមិនប្រើទុកទទេ "")
    const val REMOTE_CONFIG_URL = "https://raw.githubusercontent.com/vannavannchhai-collab/servers/main/servers.txt"

    // ដាក់តំណ vless:// ឬ vmess:// ឬ trojan:// របស់អ្នកនៅខាងក្រោម (១ បន្ទាត់ = ១ Server)
    private const val DEFAULT_LINKS = """
vless://00000000-0000-0000-0000-000000000000@your-domain.us.kg:443?encryption=none&security=tls&type=ws&host=your-domain.us.kg&sni=your-domain.us.kg&path=%2Fvless-ws#%F0%9F%87%B8%F0%9F%87%AC%20%E1%9E%9F%E1%9E%B7%E1%9E%84%E1%9F%92%E1%9E%A0%E1%9E%94%E1%9E%BB%E1%9E%9A%E1%9E%B8%20CF-CDN
    """

    fun getDefaultServers(): List<ServerProfile> {
        return ConfigParser.parseMultiple(DEFAULT_LINKS, markBuiltIn = true)
    }
}
