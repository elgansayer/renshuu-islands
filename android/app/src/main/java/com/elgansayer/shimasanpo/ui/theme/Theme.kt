package com.elgansayer.shimasanpo.ui.theme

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
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.isSpecified
import androidx.compose.ui.unit.sp

/**
 * A colour family. [fg] reads as text and icons on every surface (4.5:1 or more); [container] is a
 * tinted fill for tags, icon tiles and selected cards, on which [fg] and textPrimary both read.
 */
@Immutable
data class Accent(val fg: Color, val container: Color)

/**
 * Colour tokens ("Matcha"). Text pairs are checked by ThemeContrastTest: primary and secondary text
 * reach at least 6:1 on every surface, accents 4.5:1, and [borderStrong] 3:1 for controls. There is
 * deliberately no fainter text colour.
 */
@Immutable
data class RiColors(
    /** Screen background. */
    val bg: Color,
    /** Cards. */
    val surface1: Color,
    /** Inputs, selected options and areas nested in a card. */
    val surface2: Color,
    /** Pressed states and segmented-control tracks. */
    val surface3: Color,
    /** Card edges and dividers. Decorative: never the only cue for a control. */
    val borderSubtle: Color,
    /** Edges of controls: inputs, secondary buttons, unselected options. */
    val borderStrong: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    /** One filled button per area, selection, progress. */
    val primary: Color,
    val onPrimary: Color,
    /** Tonal buttons and selected options; text on it is [onPrimaryContainer] or [primary]. */
    val primaryContainer: Color,
    val onPrimaryContainer: Color,
    val info: Color,
    val warning: Color,
    val danger: Color,
    val onDanger: Color,
    /** Kana readings and romaji under Japanese, so they stand apart from the line and its meaning. */
    val reading: Color,
    val green: Accent,
    val blue: Accent,
    val violet: Accent,
    val amber: Accent,
    val pink: Accent,
    val dark: Boolean,
) {
    /** JLPT levels keep one colour everywhere: N5 green, N4 blue, N3 violet, N2 amber; personal islands pink. */
    fun level(level: String?): Accent = when (level?.trim()?.uppercase()) {
        "N5" -> green; "N4" -> blue; "N3" -> violet; "N2" -> amber; "MINE" -> pink
        else -> green
    }
}

val DarkTokens = RiColors(
    bg = Color(0xFF0F1611), surface1 = Color(0xFF1C281F), surface2 = Color(0xFF253429), surface3 = Color(0xFF2F4034),
    borderSubtle = Color(0xFF475D4C), borderStrong = Color(0xFF85A28D),
    textPrimary = Color(0xFFEAF3EA), textSecondary = Color(0xFFB8CABB),
    primary = Color(0xFF7FD99A), onPrimary = Color(0xFF0A2413),
    primaryContainer = Color(0xFF24482F), onPrimaryContainer = Color(0xFFCDF3D7),
    info = Color(0xFF8CC0FF), warning = Color(0xFFFFB870), danger = Color(0xFFFF9DA0), onDanger = Color(0xFF3A0A0C),
    reading = Color(0xFFA3CFFF),
    green = Accent(Color(0xFF7FD99A), Color(0xFF1F3D29)),
    blue = Accent(Color(0xFF8CC0FF), Color(0xFF1B3049)),
    violet = Accent(Color(0xFFCDA8FF), Color(0xFF34274B)),
    amber = Accent(Color(0xFFFFB870), Color(0xFF45311B)),
    pink = Accent(Color(0xFFFF9DBF), Color(0xFF472131)),
    dark = true,
)

val LightTokens = RiColors(
    bg = Color(0xFFF0F5EA), surface1 = Color(0xFFFFFFFF), surface2 = Color(0xFFF5F9F1), surface3 = Color(0xFFE2EBDC),
    borderSubtle = Color(0xFFC3D2BF), borderStrong = Color(0xFF687C6D),
    textPrimary = Color(0xFF16241B), textSecondary = Color(0xFF3B5143),
    primary = Color(0xFF155C30), onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFCDEBD5), onPrimaryContainer = Color(0xFF0B2E17),
    info = Color(0xFF1F5FA8), warning = Color(0xFF7A4A00), danger = Color(0xFFA12A2A), onDanger = Color(0xFFFFFFFF),
    reading = Color(0xFF1A5599),
    green = Accent(Color(0xFF155C30), Color(0xFFD6EFDD)),
    blue = Accent(Color(0xFF1F5FA8), Color(0xFFDDE9FA)),
    violet = Accent(Color(0xFF6A3FA0), Color(0xFFECE1F8)),
    amber = Accent(Color(0xFF8F4700), Color(0xFFFBE6D0)),
    pink = Accent(Color(0xFFA8325E), Color(0xFFF9DEE8)),
    dark = false,
)

/** Spacing scale (4dp steps). Screens use [gutter] at their edges. */
object Space {
    val xs = 4.dp
    val sm = 8.dp
    val md = 12.dp
    val lg = 16.dp
    val xl = 24.dp
    val xxl = 32.dp
    val xxxl = 48.dp
    /** Screen edge padding on phones. */
    val gutter = lg
    /** Inside a card. */
    val card = lg
}

/** Corner radii. A shape nested inside another uses the outer radius minus the inset. */
object Radius {
    /** Tags, chips, segmented-control items. */
    val sm = RoundedCornerShape(8.dp)
    /** Buttons, inputs, option tiles, segmented-control tracks. */
    val md = RoundedCornerShape(12.dp)
    /** Cards, sheets, dialogs. */
    val lg = RoundedCornerShape(16.dp)
}

private val ShapeScale = Shapes(extraSmall = Radius.sm, small = Radius.sm, medium = Radius.md, large = Radius.lg, extraLarge = Radius.lg)

/**
 * UI text never goes below 13sp; reading text is 14sp or more. [scale] is the learner's app text
 * size; Android's own font size applies on top of it.
 */
internal fun typography(t: RiColors, scale: Float = 1f) = Typography(
    displaySmall = TextStyle(fontSize = 32.sp, fontWeight = FontWeight.Medium, letterSpacing = (-0.5).sp, lineHeight = 40.sp),
    headlineMedium = TextStyle(fontSize = 24.sp, fontWeight = FontWeight.SemiBold, lineHeight = 32.sp),
    headlineSmall = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.SemiBold, lineHeight = 28.sp),
    titleLarge = TextStyle(fontSize = 18.sp, fontWeight = FontWeight.SemiBold, lineHeight = 26.sp),
    titleMedium = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.SemiBold, lineHeight = 24.sp),
    titleSmall = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.SemiBold, lineHeight = 24.sp),
    bodyLarge = TextStyle(fontSize = 16.sp, lineHeight = 24.sp),
    bodyMedium = TextStyle(fontSize = 14.sp, lineHeight = 20.sp),
    bodySmall = TextStyle(fontSize = 14.sp, lineHeight = 20.sp, color = t.textSecondary),
    labelLarge = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.SemiBold, lineHeight = 22.sp),
    labelMedium = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.2.sp, lineHeight = 18.sp),
    labelSmall = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.8.sp, lineHeight = 18.sp),
).let { if (scale == 1f) it else it.scaled(scale) }

private fun TextStyle.scaled(f: Float) = copy(fontSize = fontSize * f, lineHeight = lineHeight * f)

private fun Typography.scaled(f: Float) = copy(
    displayLarge = displayLarge.scaled(f), displayMedium = displayMedium.scaled(f), displaySmall = displaySmall.scaled(f),
    headlineLarge = headlineLarge.scaled(f), headlineMedium = headlineMedium.scaled(f), headlineSmall = headlineSmall.scaled(f),
    titleLarge = titleLarge.scaled(f), titleMedium = titleMedium.scaled(f), titleSmall = titleSmall.scaled(f),
    bodyLarge = bodyLarge.scaled(f), bodyMedium = bodyMedium.scaled(f), bodySmall = bodySmall.scaled(f),
    labelLarge = labelLarge.scaled(f), labelMedium = labelMedium.scaled(f), labelSmall = labelSmall.scaled(f),
)

val JA = LocaleList("ja-JP")

/** The Player's line size in sp for the web `fontSize` setting (30 to 68 px). */
fun jaSize(webPx: Double): Float = (webPx.toFloat() * 0.62f).coerceIn(20f, 44f)

/**
 * Japanese text styles. They carry the ja-JP locale, so kanji use Japanese glyph forms on phones set
 * to another language, and they follow the learner's Japanese text size setting.
 */
@Immutable
class JpType(webPx: Double) {
    private val heroSp = jaSize(webPx)
    private fun style(size: Float, line: Float) = TextStyle(fontSize = size.sp, lineHeight = (size * line).sp, localeList = JA)

    /** The line being studied or played. */
    val hero = style(heroSp, 1.5f).copy(fontWeight = FontWeight.Medium)
    /** Lines in lists and practice prompts. */
    val body = style(maxOf(18f, heroSp * 0.75f), 1.6f)
    /** Readings and Japanese inside running text. */
    val inline = style(maxOf(16f, heroSp * 0.6f), 1.6f)

    /** Furigana for [base]: 60% of its size, never below 12sp. */
    fun ruby(base: TextStyle): TextStyle {
        val size: TextUnit = base.fontSize
        val baseSp = if (size.isSpecified) size.value else 16f
        return style(maxOf(12f, baseSp * 0.6f), 1.2f)
    }
}

val LocalRi = staticCompositionLocalOf { DarkTokens }
val LocalJp = staticCompositionLocalOf { JpType(44.0) }
val LocalTextScale = staticCompositionLocalOf { 1f }

object Ri {
    val c: RiColors @Composable get() = LocalRi.current
    val jp: JpType @Composable get() = LocalJp.current
    /** Android's font size times the app text size: what layouts compare against to stack or wrap. */
    val fontScale: Float @Composable get() = LocalDensity.current.fontScale * LocalTextScale.current
}

/** The learner's appearance choice. */
enum class ThemeMode(val key: String, val label: String) {
    SYSTEM("system", "System"), LIGHT("light", "Light"), DARK("dark", "Dark");

    companion object {
        /**
         * The stored choice, or for learners who never chose here: light if they turned dark mode off
         * in the web app (its default was dark), otherwise the system setting.
         */
        fun of(key: String, webDark: Boolean?): ThemeMode =
            entries.firstOrNull { it.key == key } ?: if (webDark == false) LIGHT else SYSTEM
    }
}

@Composable
fun ThemeMode.isDark(): Boolean = when (this) {
    ThemeMode.SYSTEM -> isSystemInDarkTheme()
    ThemeMode.LIGHT -> false
    ThemeMode.DARK -> true
}

@Composable
fun ShimaSanpoTheme(dark: Boolean = isSystemInDarkTheme(), jpWebPx: Double = 44.0, textScale: Float = 1f, content: @Composable () -> Unit) {
    val t = if (dark) DarkTokens else LightTokens
    val base = if (dark) darkColorScheme() else lightColorScheme()
    val scheme = base.copy(
        primary = t.primary, onPrimary = t.onPrimary, primaryContainer = t.primaryContainer, onPrimaryContainer = t.onPrimaryContainer,
        inversePrimary = if (dark) LightTokens.primary else DarkTokens.primary,
        secondary = t.info, onSecondary = t.onPrimary,
        secondaryContainer = t.primaryContainer, onSecondaryContainer = t.onPrimaryContainer,
        tertiary = t.warning,
        background = t.bg, onBackground = t.textPrimary, surface = t.bg, onSurface = t.textPrimary,
        surfaceVariant = t.surface2, onSurfaceVariant = t.textSecondary, surfaceTint = Color.Transparent,
        surfaceContainerLowest = t.bg, surfaceContainerLow = t.surface1, surfaceContainer = t.surface1,
        surfaceContainerHigh = t.surface2, surfaceContainerHighest = t.surface3,
        inverseSurface = t.textPrimary, inverseOnSurface = t.bg,
        outline = t.borderStrong, outlineVariant = t.borderSubtle,
        error = t.danger, onError = t.onDanger,
    )
    val jp = remember(jpWebPx) { JpType(jpWebPx) }
    val type = remember(t, textScale) { typography(t, textScale) }
    CompositionLocalProvider(LocalRi provides t, LocalJp provides jp, LocalTextScale provides textScale) {
        MaterialTheme(colorScheme = scheme, typography = type, shapes = ShapeScale, content = content)
    }
}
