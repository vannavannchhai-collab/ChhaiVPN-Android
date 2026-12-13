# ChhaiVPN Android (Xray Core + Jetpack Compose)

កម្មវិធី VPN សម្រាប់ Android ប្រើប្រាស់ភាសាខ្មែរពេញលេញ ដំណើរការដោយ **Xray-core** (`AndroidLibXrayLite`) និង **hev-socks5-tunnel** គាំទ្រ **VLESS (Reality, WebSocket + TLS/Cloudflare CDN, gRPC)**, **VMess**, **Trojan**, និង **Shadowsocks**។

## របៀបដាក់ Config ស្រាប់ៗសម្រាប់ម្ចាស់កម្មវិធី
បើកឯកសារ `app/src/main/java/com/vannchhai/chhaivpn/data/BuiltInServers.kt`:
- បិទភ្ជាប់តំណ `vless://...` ឬ `vmess://...` របស់អ្នកចូលក្នុង `DEFAULT_LINKS` (អ្នកប្រើប្រាស់ដំឡើង APK ភ្លាម អាចចុចភ្ជាប់លេងបានភ្លាម)។
- ឬដាក់តំណ GitHub Raw / Subscription URL នៅក្នុង `REMOTE_CONFIG_URL` ដើម្បីឲ្យកម្មវិធីទាញ Server ថ្មីៗដោយស្វ័យប្រវត្តិមិនបាច់ Build APK ឡើងវិញ។
