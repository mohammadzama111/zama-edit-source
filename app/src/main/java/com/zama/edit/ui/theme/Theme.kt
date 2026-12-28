package com.zama.edit.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object ZamaColors {
    var dark by mutableStateOf(false)

    // surfaces
    val Bg: Color get() = if (dark) Color(0xFF0E0F12) else Color(0xFFFBFAF7)
    val Surface: Color get() = if (dark) Color(0xFF16181D) else Color(0xFFFFFFFF)
    val SurfaceAlt: Color get() = if (dark) Color(0xFF1B1E24) else Color(0xFFF6F4EF)
    val Line: Color get() = if (dark) Color(0xFF262A31) else Color(0xFFEFEDE8)
    val Page: Color get() = Bg
    val PageAlt: Color get() = SurfaceAlt

    // ink
    val Ink: Color get() = if (dark) Color(0xFFF2F3F5) else Color(0xFF0B0B0F)
    val Muted: Color get() = if (dark) Color(0xFF9A9AA2) else Color(0xFF6B6B72)
    val Faint: Color get() = if (dark) Color(0xFF6E6E76) else Color(0xFF9B9BA3)

    // accent
    val Accent: Color get() = Color(0xFFF5A300)
    val AccentLight: Color get() = Color(0xFFFFC24B)
    val AccentDeep: Color get() = Color(0xFFF59E0B)
    val AccentInk: Color get() = Color(0xFF231703)
    val AccentTint: Color get() = if (dark) Color(0xFF2A2314) else Color(0xFFFFF4DC)
    val AccentBorder: Color get() = if (dark) Color(0xFF5A4A20) else Color(0xFFFFD48A)

    val Gold: Brush get() = Brush.linearGradient(listOf(AccentLight, AccentDeep))

    // dark panels (editor / media)
    val Panel: Color get() = if (dark) Color(0xFF121419) else Color(0xFF141416)
    val PanelAlt: Color get() = if (dark) Color(0xFF1E222A) else Color(0xFF232326)
    val PanelLine: Color get() = if (dark) Color(0xFF2C313A) else Color(0xFF323236)
    val PanelText: Color get() = Color(0xFFF4F5F7)
    val PanelMuted: Color get() = Color(0xFF9BA0A8)

    val TrackVideo: Color get() = Color(0xFFF5A300)
    val TrackAudio: Color get() = Color(0xFF35D0BA)
    val TrackText: Color get() = Color(0xFF4C8DFF)
}

private val ZamaTypography = Typography(
    displayLarge = TextStyle(fontSize = 34.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.8).sp, lineHeight = 40.sp),
    headlineMedium = TextStyle(fontSize = 28.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.5).sp, lineHeight = 34.sp),
    headlineSmall = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.3).sp, lineHeight = 26.sp),
    titleLarge = TextStyle(fontSize = 18.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.2).sp),
    titleMedium = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.SemiBold),
    bodyLarge = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Normal, lineHeight = 21.sp),
    bodyMedium = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Normal, lineHeight = 18.sp),
    labelLarge = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.1.sp),
    labelMedium = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.1.sp),
    labelSmall = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.2.sp)
)

@Composable
fun ZamaTheme(content: @Composable () -> Unit) {
    val dark = ZamaColors.dark
    val scheme = if (dark) darkColorScheme(
        primary = ZamaColors.Accent,
        onPrimary = ZamaColors.AccentInk,
        background = Color(0xFF0E0F12),
        onBackground = Color(0xFFF2F3F5),
        surface = Color(0xFF16181D),
        onSurface = Color(0xFFF2F3F5),
        outline = Color(0xFF262A31)
    ) else lightColorScheme(
        primary = ZamaColors.Accent,
        onPrimary = ZamaColors.AccentInk,
        secondary = Color(0xFF35D0BA),
        background = Color(0xFFFBFAF7),
        onBackground = Color(0xFF0B0B0F),
        surface = Color(0xFFFFFFFF),
        onSurface = Color(0xFF0B0B0F),
        surfaceVariant = Color(0xFFF6F4EF),
        onSurfaceVariant = Color(0xFF6B6B72),
        outline = Color(0xFFEFEDE8),
        error = Color(0xFFD92D20)
    )
    MaterialTheme(colorScheme = scheme, typography = ZamaTypography, content = content)
}
