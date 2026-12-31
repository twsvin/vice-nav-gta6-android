package com.vicenav.gta6.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * Dynamic GTA 6 / Vice City color palette.
 * - Night Mode (isLightMode == false): 100% unchanged original Vice Night hex values.
 * - Day Mode (isLightMode == true): High-contrast sunlit frosted light HUD with deep ink text & Vice Pink accent.
 */
object Gta6Colors {
    var isLightMode by mutableStateOf(false)
        internal set

    // Signature GTA 6 / Vice City Neon Accents
    val VicePink: Color
        get() = if (isLightMode) Color(0xFFFF2E93) else Color(0xFFFF3B9A)
    val VicePinkBright: Color
        get() = if (isLightMode) Color(0xFFD81B78) else Color(0xFFFF5CB0)
    val VicePinkGlow: Color
        get() = if (isLightMode) Color(0x55FF2E93) else Color(0x66FF2E93)
    val VicePurple: Color
        get() = if (isLightMode) Color(0xFF7E22CE) else Color(0xFFA855F7)
    val VicePurpleZone: Color
        get() = if (isLightMode) Color(0x287E22CE) else Color(0x30A855F7)
    val DiscoveryOrange: Color
        get() = if (isLightMode) Color(0xFFEA580C) else Color(0xFFFF7A1A)

    // Frosted Glass HUD Surfaces (Night: matte-dark glass / Day: sunlit crisp pearl-white glass)
    val HudBgDeep: Color
        get() = if (isLightMode) Color(0xF5F8FAFD) else Color(0xEB101319)
    val HudBgGlass: Color
        get() = if (isLightMode) Color(0xEFF4F7FB) else Color(0xD9171B24)
    val HudBgElevated: Color
        get() = if (isLightMode) Color(0xF2E6ECF5) else Color(0xE81F2532)
    val HudBorder: Color
        get() = if (isLightMode) Color(0xFFBDC8DA) else Color(0xFF313847)
    val HudBorderActive: Color
        get() = VicePink
    val HudDivider: Color
        get() = if (isLightMode) Color(0x260F172A) else Color(0x33FFFFFF)
    val SwitchUncheckedTrack: Color
        get() = if (isLightMode) Color(0xFFCBD5E1) else Color(0xFF222836)
    val TopScrimStart: Color
        get() = if (isLightMode) Color(0x88F4F7FB) else Color(0xA6090B10)

    // Typography Colors
    val TextPrimary: Color
        get() = if (isLightMode) Color(0xFF0F172A) else Color(0xFFF3F6FA)
    val TextSecondary: Color
        get() = if (isLightMode) Color(0xFF475569) else Color(0xFF9AA4B5)
    val TextMuted: Color
        get() = if (isLightMode) Color(0xFF64748B) else Color(0xFF687285)

    // Classic GTA Telemetry / Vital / Pursuit Colors
    val HealthGreen: Color
        get() = if (isLightMode) Color(0xFF15803D) else Color(0xFF4ADE80)
    val ArmorCyan: Color
        get() = if (isLightMode) Color(0xFF0369A1) else Color(0xFF38BDF8)
    val SpecialGold: Color
        get() = if (isLightMode) Color(0xFFB45309) else Color(0xFFFACC15)
    val PursuitRed: Color
        get() = if (isLightMode) Color(0xFFDC2626) else Color(0xFFEF4444)
    val PursuitBlue: Color
        get() = if (isLightMode) Color(0xFF2563EB) else Color(0xFF3B82F6)
    val SafeGreen: Color
        get() = if (isLightMode) Color(0xFF059669) else Color(0xFF34D399)
}

private val Gta6DarkColorScheme = darkColorScheme(
    primary = Color(0xFFFF3B9A),
    onPrimary = Color(0xFF0A0C10),
    secondary = Color(0xFFA855F7),
    onSecondary = Color.White,
    tertiary = Color(0xFFFF7A1A),
    background = Color(0xFF101319),
    onBackground = Color(0xFFF3F6FA),
    surface = Color(0xFF171B24),
    onSurface = Color(0xFFF3F6FA),
    surfaceVariant = Color(0xFF222836),
    onSurfaceVariant = Color(0xFF9AA4B5),
    outline = Color(0xFF313847)
)

private val Gta6LightColorScheme = lightColorScheme(
    primary = Color(0xFFFF2E93),
    onPrimary = Color.White,
    secondary = Color(0xFF7E22CE),
    onSecondary = Color.White,
    tertiary = Color(0xFFEA580C),
    background = Color(0xFFF4F6FA),
    onBackground = Color(0xFF0F172A),
    surface = Color(0xFFF8FAFD),
    onSurface = Color(0xFF0F172A),
    surfaceVariant = Color(0xFFE6ECF5),
    onSurfaceVariant = Color(0xFF475569),
    outline = Color(0xFFBDC8DA)
)

val Gta6Typography = Typography(
    displaySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Black,
        fontSize = 28.sp,
        letterSpacing = 2.0.sp
    ),
    headlineSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 18.sp,
        letterSpacing = 1.6.sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 14.sp,
        letterSpacing = 1.3.sp
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 12.sp,
        letterSpacing = 1.4.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 10.sp,
        letterSpacing = 1.2.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 13.sp,
        letterSpacing = 0.3.sp
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 11.sp,
        letterSpacing = 0.3.sp
    )
)

@Composable
fun Gta6Theme(
    isDayMode: Boolean = false,
    content: @Composable () -> Unit
) {
    Gta6Colors.isLightMode = isDayMode
    MaterialTheme(
        colorScheme = if (isDayMode) Gta6LightColorScheme else Gta6DarkColorScheme,
        typography = Gta6Typography,
        content = content
    )
}
