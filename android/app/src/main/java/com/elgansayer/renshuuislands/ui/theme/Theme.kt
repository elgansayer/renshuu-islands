package com.elgansayer.renshuuislands.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Colour tokens of the reference site (style.css), dark and light. */
@Immutable
data class RiColors(
    val bg: Color, val panel: Color, val panelSoft: Color, val panelDeep: Color,
    val text: Color, val muted: Color, val faint: Color, val border: Color,
    val accent: Color, val accentInk: Color, val accentSoft: Color,
    val blue: Color, val gold: Color, val red: Color, val dark: Boolean,
)

val DarkTokens = RiColors(
    bg = Color(0xFF10191E), panel = Color(0xFF172329), panelSoft = Color(0xFF1B2A30), panelDeep = Color(0xFF121E24),
    text = Color(0xFFEDF0E5), muted = Color(0xFFA0B1B1), faint = Color(0xFF7B9395), border = Color(0xFF2C3B40),
    accent = Color(0xFFBAD6A8), accentInk = Color(0xFF1C3225), accentSoft = Color(0x12BAD6A8),
    blue = Color(0xFFA7CBD9), gold = Color(0xFFE2C28F), red = Color(0xFFF2ADAB), dark = true,
)

val LightTokens = RiColors(
    bg = Color(0xFFF2F4ED), panel = Color(0xFFFFFFFF), panelSoft = Color(0xFFEDF1E9), panelDeep = Color(0xFFF6F7F3),
    text = Color(0xFF21352D), muted = Color(0xFF52675E), faint = Color(0xFF687C71), border = Color(0xFFD4DED2),
    accent = Color(0xFF426B3E), accentInk = Color(0xFFFFFFFF), accentSoft = Color(0x10426B3E),
    blue = Color(0xFF326A83), gold = Color(0xFF87602A), red = Color(0xFFA93938), dark = false,
)

val LocalRi = staticCompositionLocalOf { DarkTokens }

object Ri {
    val c: RiColors @Composable get() = LocalRi.current
}

private val shapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(17.dp),
    extraLarge = RoundedCornerShape(19.dp),
)

private fun typography(t: RiColors) = Typography(
    displaySmall = TextStyle(fontSize = 34.sp, fontWeight = FontWeight.Medium, letterSpacing = (-1).sp, lineHeight = 40.sp),
    headlineMedium = TextStyle(fontSize = 28.sp, fontWeight = FontWeight.Medium, letterSpacing = (-0.6).sp, lineHeight = 34.sp),
    headlineSmall = TextStyle(fontSize = 22.sp, fontWeight = FontWeight.Medium, lineHeight = 28.sp),
    titleLarge = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.3).sp, lineHeight = 26.sp),
    titleMedium = TextStyle(fontSize = 17.sp, fontWeight = FontWeight.SemiBold, lineHeight = 23.sp),
    titleSmall = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.SemiBold, lineHeight = 21.sp),
    bodyLarge = TextStyle(fontSize = 16.sp, lineHeight = 25.sp),
    bodyMedium = TextStyle(fontSize = 14.sp, lineHeight = 22.sp),
    bodySmall = TextStyle(fontSize = 12.5.sp, lineHeight = 18.sp, color = t.muted),
    labelLarge = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.SemiBold),
    labelMedium = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.6.sp),
    labelSmall = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.6.sp),
)

@Composable
fun RenshuuTheme(dark: Boolean? = null, content: @Composable () -> Unit) {
    val isDark = dark ?: isSystemInDarkTheme()
    val t = if (isDark) DarkTokens else LightTokens
    val scheme = if (isDark) {
        darkColorScheme(
            primary = t.accent, onPrimary = t.accentInk, primaryContainer = t.panelSoft, onPrimaryContainer = t.accent,
            secondary = t.blue, onSecondary = t.accentInk, tertiary = t.gold,
            background = t.bg, onBackground = t.text, surface = t.bg, onSurface = t.text,
            surfaceVariant = t.panelSoft, onSurfaceVariant = t.muted, surfaceContainer = t.panel,
            surfaceContainerLow = t.panelDeep, surfaceContainerHigh = t.panelSoft, surfaceContainerHighest = t.panelSoft,
            surfaceContainerLowest = t.panelDeep, outline = t.faint, outlineVariant = t.border, error = t.red, onError = t.accentInk,
            secondaryContainer = t.panelSoft, onSecondaryContainer = t.accent,
        )
    } else {
        lightColorScheme(
            primary = t.accent, onPrimary = t.accentInk, primaryContainer = t.panelSoft, onPrimaryContainer = t.accent,
            secondary = t.blue, onSecondary = Color.White, tertiary = t.gold,
            background = t.bg, onBackground = t.text, surface = t.bg, onSurface = t.text,
            surfaceVariant = t.panelSoft, onSurfaceVariant = t.muted, surfaceContainer = t.panel,
            surfaceContainerLow = t.panelDeep, surfaceContainerHigh = t.panelSoft, surfaceContainerHighest = t.panelSoft,
            surfaceContainerLowest = t.panel, outline = t.faint, outlineVariant = t.border, error = t.red, onError = Color.White,
            secondaryContainer = t.panelSoft, onSecondaryContainer = t.accent,
        )
    }
    CompositionLocalProvider(LocalRi provides t) {
        MaterialTheme(colorScheme = scheme, typography = typography(t), shapes = shapes, content = content)
    }
}
