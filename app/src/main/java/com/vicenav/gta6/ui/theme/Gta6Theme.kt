package com.vicenav.gta6.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object Gta6Colors {
    // Signature GTA 6 / Vice City Neon Accents
    val VicePink = Color(0xFFFF3B9A)
    val VicePinkBright = Color(0xFFFF5CB0)
    val VicePinkGlow = Color(0x66FF2E93)
    val VicePurple = Color(0xFFA855F7)
    val VicePurpleZone = Color(0x30A855F7)
    val DiscoveryOrange = Color(0xFFFF7A1A)

    // Frosted Matte-Grey Glass HUD Surfaces (GTA 6 iFruit / Radar Panel)
    val HudBgDeep = Color(0xEB101319)
    val HudBgGlass = Color(0xD9171B24)
    val HudBgElevated = Color(0xE81F2532)
    val HudBorder = Color(0xFF313847)
    val HudBorderActive = Color(0xFFFF3B9A)
    val HudDivider = Color(0x33FFFFFF)

    // Typography Colors
    val TextPrimary = Color(0xFFF3F6FA)
    val TextSecondary = Color(0xFF9AA4B5)
    val TextMuted = Color(0xFF687285)

    // Classic GTA Telemetry / Vital / Pursuit Colors
    val HealthGreen = Color(0xFF4ADE80)
    val ArmorCyan = Color(0xFF38BDF8)
    val SpecialGold = Color(0xFFFACC15)
    val PursuitRed = Color(0xFFEF4444)
    val PursuitBlue = Color(0xFF3B82F6)
    val SafeGreen = Color(0xFF34D399)
}

private val Gta6DarkColorScheme = darkColorScheme(
    primary = Gta6Colors.VicePink,
    onPrimary = Color(0xFF0A0C10),
    secondary = Gta6Colors.VicePurple,
    onSecondary = Color.White,
    tertiary = Gta6Colors.DiscoveryOrange,
    background = Color(0xFF101319),
    onBackground = Gta6Colors.TextPrimary,
    surface = Color(0xFF171B24),
    onSurface = Gta6Colors.TextPrimary,
    surfaceVariant = Color(0xFF222836),
    onSurfaceVariant = Gta6Colors.TextSecondary,
    outline = Gta6Colors.HudBorder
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
fun Gta6Theme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = Gta6DarkColorScheme,
        typography = Gta6Typography,
        content = content
    )
}
