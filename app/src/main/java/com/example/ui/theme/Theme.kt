package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.example.model.VpnSkin

private val OmniDarkColorScheme = darkColorScheme(
    primary = OmniCyan,
    onPrimary = Color(0xFF04131B),
    secondary = OmniGold,
    onSecondary = Color(0xFF1A1200),
    tertiary = OmniEmerald,
    onTertiary = Color(0xFF001F14),
    background = OmniSlateBg,
    onBackground = Color(0xFFF1F5F9),
    surface = OmniSlateCard,
    onSurface = Color(0xFFF1F5F9),
    surfaceVariant = Color(0xFF1F2937),
    onSurfaceVariant = Color(0xFF94A3B8),
    outline = Color(0xFF334155),
    error = OmniCrimson,
    onError = Color.White
)

private val OmniLightColorScheme = lightColorScheme(
    primary = Color(0xFF1565C0),
    onPrimary = Color.White,
    secondary = Color(0xFFB7791F),
    onSecondary = Color.White,
    tertiary = Color(0xFF059669),
    onTertiary = Color.White,
    background = OmniLightBg,
    onBackground = Color(0xFF0F172A),
    surface = OmniLightCard,
    onSurface = Color(0xFF0F172A),
    surfaceVariant = Color(0xFFE2E8F0),
    onSurfaceVariant = Color(0xFF475569),
    outline = Color(0xFFCBD5E1),
    error = OmniCrimson,
    onError = Color.White
)

@Composable
fun OmniTunnelTheme(
    darkTheme: Boolean = true,
    activeSkin: VpnSkin = VpnSkin.EXPRESS_VPN,
    content: @Composable () -> Unit
) {
    val baseScheme = if (darkTheme) OmniDarkColorScheme else OmniLightColorScheme
    val skinPrimary = Color(activeSkin.brandColorHex)
    val colorScheme = baseScheme.copy(
        primary = if (darkTheme && activeSkin == VpnSkin.HTTP_CUSTOM) HttpCustomPalette.SteelAccent else skinPrimary
    )

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
