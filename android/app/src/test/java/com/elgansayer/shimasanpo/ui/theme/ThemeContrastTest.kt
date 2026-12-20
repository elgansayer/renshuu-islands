package com.elgansayer.shimasanpo.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.sp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The accessibility floors of the design system, for both themes. */
class ThemeContrastTest {
    private val themes = listOf("dark" to DarkTokens, "light" to LightTokens)

    private fun ratio(a: Color, b: Color): Double {
        val (hi, lo) = listOf(a.luminance().toDouble(), b.luminance().toDouble()).sortedDescending()
        return (hi + 0.05) / (lo + 0.05)
    }

    private fun assertAtLeast(min: Double, fg: Color, bg: Color, what: String) {
        val r = ratio(fg, bg)
        assertTrue("$what is %.2f:1, needs %.1f:1".format(r, min), r >= min)
    }

    private fun RiColors.surfaces() = listOf("bg" to bg, "surface1" to surface1, "surface2" to surface2, "surface3" to surface3)

    @Test fun textReachesSixToOneOnEverySurface() {
        for ((name, t) in themes) for ((s, bg) in t.surfaces()) {
            assertAtLeast(6.0, t.textPrimary, bg, "$name textPrimary on $s")
            assertAtLeast(6.0, t.textSecondary, bg, "$name textSecondary on $s")
        }
    }

    @Test fun accentAndStatusColoursReadAsText() {
        for ((name, t) in themes) for ((s, bg) in t.surfaces()) {
            for ((c, fg) in listOf("primary" to t.primary, "info" to t.info, "warning" to t.warning, "danger" to t.danger)) {
                assertAtLeast(4.5, fg, bg, "$name $c on $s")
            }
        }
    }

    @Test fun levelColoursReadOnEverySurfaceAndTheirOwnFill() {
        for ((name, t) in themes) {
            val accents = listOf("green" to t.green, "blue" to t.blue, "violet" to t.violet, "amber" to t.amber, "pink" to t.pink)
            for ((a, c) in accents) {
                for ((s, bg) in t.surfaces()) assertAtLeast(4.5, c.fg, bg, "$name $a on $s")
                assertAtLeast(4.5, c.fg, c.container, "$name $a on its container")
                assertAtLeast(4.5, t.textPrimary, c.container, "$name text on $a container")
            }
            for ((s, bg) in t.surfaces()) assertAtLeast(6.0, t.reading, bg, "$name reading on $s")
        }
    }

    @Test fun eachLevelHasItsOwnColour() {
        for ((_, t) in themes) {
            val levels = listOf("N5", "N4", "N3", "N2", "mine").map { t.level(it) }
            assertEquals(levels.size, levels.toSet().size)
            assertEquals(t.level("N5"), t.level(" n5 "))
            assertEquals(t.green, t.level(null))
        }
    }

    @Test fun appTextSizeScalesEveryStyle() {
        val base = typography(DarkTokens)
        val big = typography(DarkTokens, 1.5f)
        assertEquals(base.bodyLarge.fontSize.value * 1.5f, big.bodyLarge.fontSize.value, 0.01f)
        assertEquals(base.labelSmall.fontSize.value * 1.5f, big.labelSmall.fontSize.value, 0.01f)
        assertEquals(base.titleLarge.lineHeight.value * 1.5f, big.titleLarge.lineHeight.value, 0.01f)
    }

    @Test fun textOnFilledColoursIsReadable() {
        for ((name, t) in themes) {
            assertAtLeast(7.0, t.onPrimary, t.primary, "$name onPrimary on primary")
            assertAtLeast(7.0, t.onPrimaryContainer, t.primaryContainer, "$name onPrimaryContainer on primaryContainer")
            assertAtLeast(4.5, t.primary, t.primaryContainer, "$name primary on primaryContainer")
            assertAtLeast(4.5, t.onDanger, t.danger, "$name onDanger on danger")
        }
    }

    @Test fun controlEdgesReachThreeToOne() {
        for ((name, t) in themes) for ((s, bg) in t.surfaces().take(3)) {
            assertAtLeast(3.0, t.borderStrong, bg, "$name borderStrong on $s")
        }
    }

    @Test fun darkCardsStandOutFromTheBackground() {
        val t = DarkTokens
        assertAtLeast(1.2, t.surface1, t.bg, "dark surface1 on bg")
        assertAtLeast(2.0, t.borderSubtle, t.bg, "dark borderSubtle on bg")
        assertAtLeast(1.6, t.borderSubtle, t.surface1, "dark borderSubtle on surface1")
    }

    @Test fun uiTextIsAtLeastThirteenSp() {
        for ((name, t) in themes) {
            val ty = typography(t)
            val styles = mapOf(
                "displaySmall" to ty.displaySmall, "headlineMedium" to ty.headlineMedium, "headlineSmall" to ty.headlineSmall,
                "titleLarge" to ty.titleLarge, "titleMedium" to ty.titleMedium, "titleSmall" to ty.titleSmall,
                "bodyLarge" to ty.bodyLarge, "bodyMedium" to ty.bodyMedium, "bodySmall" to ty.bodySmall,
                "labelLarge" to ty.labelLarge, "labelMedium" to ty.labelMedium, "labelSmall" to ty.labelSmall,
            )
            for ((k, s) in styles) assertTrue("$name $k is ${s.fontSize}", s.fontSize.value >= 13f)
            for (k in listOf("bodyLarge", "bodyMedium", "bodySmall")) assertTrue("$name $k below 14sp", styles.getValue(k).fontSize.value >= 14f)
        }
    }

    @Test fun japaneseStylesKeepTheirFloorsAndLocale() {
        val smallest = JpType(30.0)
        assertEquals(20f, smallest.hero.fontSize.value, 0.01f)
        assertEquals(18f, smallest.body.fontSize.value, 0.01f)
        assertEquals(16f, smallest.inline.fontSize.value, 0.01f)
        for (s in listOf(smallest.hero, smallest.body, smallest.inline, smallest.ruby(smallest.inline))) assertEquals(JA, s.localeList)
        // Furigana: 60% of the text it sits on, never under 12sp.
        assertEquals(12f, smallest.ruby(TextStyle(fontSize = 16.sp)).fontSize.value, 0.01f)
        assertEquals(19.2f, smallest.ruby(TextStyle(fontSize = 32.sp)).fontSize.value, 0.01f)
        assertEquals(12f, smallest.ruby(TextStyle()).fontSize.value, 0.01f)
        val largest = JpType(68.0)
        assertTrue(largest.hero.fontSize.value > 40f)
    }

    @Test fun themeModeFollowsTheSystemUnlessChosen() {
        assertEquals(ThemeMode.SYSTEM, ThemeMode.of("", null))
        assertEquals(ThemeMode.SYSTEM, ThemeMode.of("", true))
        // The web app defaulted to dark, so a learner who turned it off chose light.
        assertEquals(ThemeMode.LIGHT, ThemeMode.of("", false))
        assertEquals(ThemeMode.DARK, ThemeMode.of("dark", false))
        assertEquals(ThemeMode.SYSTEM, ThemeMode.of("system", false))
        assertEquals(ThemeMode.SYSTEM, ThemeMode.of("unknown", null))
    }
}
