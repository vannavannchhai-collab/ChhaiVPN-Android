package com.vannchhai.chhaivpn.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val ObsidianBg = Color(0xFF060913)
val CardSurface = Color(0xFF0F1629)
val CardBorder = Color(0xFF1E2942)
val ElectricCyan = Color(0xFF00E5FF)
val NeonEmerald = Color(0xFF00E676)
val CyberIndigo = Color(0xFF6C63FF)
val AmberPing = Color(0xFFFFB300)
val CoralError = Color(0xFFFF5252)
val TextPrimary = Color(0xFFF1F5F9)
val TextMuted = Color(0xFF8B9BB4)

private val ChhaiDarkScheme = darkColorScheme(
    primary = ElectricCyan,
    secondary = NeonEmerald,
    tertiary = CyberIndigo,
    background = ObsidianBg,
    surface = CardSurface,
    onPrimary = ObsidianBg,
    onBackground = TextPrimary,
    onSurface = TextPrimary
)

@Composable
fun ChhaiVpnTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = ChhaiDarkScheme,
        content = content
    )
}
