package com.elgansayer.renshuuislands

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.elgansayer.renshuuislands.core.ai.AiText
import com.elgansayer.renshuuislands.core.backup.UserState
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Android's regex engine is ICU, not the JVM's. Android 8 rejects `\p{IsHan}` (it crashed the app
 * at start-up), so script classes use `\p{sc=…}`. This runs on the device's own engine.
 */
@RunWith(AndroidJUnit4::class)
class RegexCompatTest {
    @Test
    fun scriptClassesCompileAndMatchOnThisDevice() {
        val han = Regex("\\p{sc=Han}")
        assertTrue(han.containsMatchIn("日本"))
        assertTrue(han.containsMatchIn("々"))
        assertFalse(han.containsMatchIn("にほん カタカナ"))
        val kana = Regex("^[\\p{sc=Hiragana}\\p{sc=Katakana}ー・。、！？?!…\\s]+$")
        assertTrue(kana.matches("にほん カタカナ。"))
        assertFalse(kana.matches("日本"))
        assertTrue(Regex("[\\p{sc=Latin}\\p{N}]").containsMatchIn("abc"))
        assertTrue(Regex("[\\p{L}\\p{N}]").containsMatchIn("５"))
        assertTrue(Regex("^(\\p{sc=Han}+)([ぁ-ん]+)$").matches("食べる"))

        // Initialise every object and companion that compiles script classes at class-load time.
        for (name in listOf(
            "com.elgansayer.renshuuislands.core.ai.AiText",
            "com.elgansayer.renshuuislands.core.backup.WebNormaliser",
            "com.elgansayer.renshuuislands.core.builder.IslandBuilder",
            "com.elgansayer.renshuuislands.core.exams.ExamCentre",
            "com.elgansayer.renshuuislands.core.words.KanjiWriting",
            "com.elgansayer.renshuuislands.core.ai.SpeechRules",
            "com.elgansayer.renshuuislands.core.ai.AiIslands",
        )) Class.forName(name, true, javaClass.classLoader)
        assertTrue(AiText.HAN.containsMatchIn("漢字"))
        UserState()
    }
}
