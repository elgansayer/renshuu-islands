package com.elgansayer.renshuuislands.core.ai

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

/** engine.js 460-488 and 515 (`visible`, `kanaText`, `hidden`, `normalizeIsland`, `line`). */
class AiResultsTest {
    private fun failure(block: () -> Unit): String = assertThrows(AiFailure::class.java) { block() }.message!!

    @Test fun visibleTextRefusesKanjiMarkupBlankAndOverlong() {
        assertEquals("Hello", AiText.visible(JsonPrimitive("  Hello\u3000"), 10))
        assertEquals(AiText.FORMAT, failure { AiText.visible(JsonPrimitive("日本"), 10) })
        assertEquals(AiText.FORMAT, failure { AiText.visible(JsonPrimitive("a {b}"), 10) })
        assertEquals(AiText.FORMAT, failure { AiText.visible(JsonPrimitive("<i>"), 10) })
        assertEquals(AiText.FORMAT, failure { AiText.visible(JsonPrimitive("   "), 10) })
        assertEquals(AiText.FORMAT, failure { AiText.visible(JsonPrimitive("12345678901"), 10) })
        assertEquals(AiText.FORMAT, failure { AiText.visible(JsonPrimitive(5), 10) })
        assertEquals(AiText.FORMAT, failure { AiText.visible(null as kotlinx.serialization.json.JsonElement?, 10) })
    }

    @Test fun visibleTextIsNfcNormalised() {
        // か + combining dakuten becomes が.
        assertEquals("が", AiText.visible(JsonPrimitive("\u304B\u3099"), 10))
    }

    @Test fun kanaTextNeedsKanaAndOnlyKanaPunctuation() {
        assertEquals("こんにちは、せかい！", AiText.kanaText(JsonPrimitive("こんにちは、せかい！"), 50))
        assertEquals("「コーヒー」〜", AiText.kanaText(JsonPrimitive("「コーヒー」〜"), 50))
        assertEquals(AiText.OUTSIDE_KANA, failure { AiText.kanaText(JsonPrimitive("hello"), 50) })
        assertEquals(AiText.OUTSIDE_KANA, failure { AiText.kanaText(JsonPrimitive("。。。"), 50) })
    }

    @Test fun hiddenTextAllowsKanjiButNotMarkup() {
        assertEquals("東京に行きます。", AiText.hidden(JsonPrimitive(" 東京に行きます。 ")))
        assertEquals(AiText.BAD_AUDIO_TEXT, failure { AiText.hidden(JsonPrimitive("<speak>")) })
        assertEquals(AiText.BAD_AUDIO_TEXT, failure { AiText.hidden(JsonPrimitive("あ".repeat(1201))) })
        assertEquals(AiText.BAD_AUDIO_TEXT, failure { AiText.hidden(JsonPrimitive("")) })
    }

    @Test fun lineNoteIsOptionalWhenFalsy() {
        fun parse(note: String) = AiResults.line(Json.parseToJsonElement("""{"kana":"はい","ttsText":"はい","english":"Yes","note":$note}"""))
        assertEquals("", parse("\"\"").note)
        assertEquals("", parse("null").note)
        assertEquals("", parse("false").note)
        assertEquals("Short.", parse("\"Short.\"").note)
        assertEquals(AiText.FORMAT, failure { parse("7") })
        assertEquals(AiText.FORMAT, failure { AiResults.line(JsonPrimitive("not an object")) })
    }

    @Test fun islandIsNormalised() {
        val island = AiResults.island(AiFixtures.island())
        assertEquals("しゅうまつ の しま", island.kana)
        assertEquals("N4", island.sentences[0].level)
        assertEquals("N5", island.sentences[1].level) // unknown level falls back to N5
        assertEquals(1, island.sentences[0].blankIndex)
        assertEquals("東京", island.sentences[0].tokens[2].tts)
    }

    @Test fun islandShapeErrorsUseTheWebWording() {
        assertEquals("The AI returned an incomplete island. Please try again.", failure { AiResults.island(Json.parseToJsonElement("""{"name":"x","kana":"あ","description":"d","sentences":[]}""")) })
        assertEquals("The AI returned an incomplete island. Please try again.", failure { AiResults.island(Json.parseToJsonElement("[]")) })
        assertEquals("The AI returned an invalid drill. Please try again.", failure { AiResults.island(AiFixtures.island(AiFixtures.islandJson(blankIndex = "1.5"))) })
        assertEquals("The AI returned an invalid drill. Please try again.", failure { AiResults.island(AiFixtures.island(AiFixtures.islandJson(blankIndex = "5"))) })
        assertEquals("The AI returned an invalid drill. Please try again.", failure { AiResults.island(AiFixtures.island(AiFixtures.islandJson(blankIndex = "\"1\""))) })
        assertEquals("The AI returned an incomplete drill. Please try again.", failure { AiResults.island(AiFixtures.island(AiFixtures.islandJson(distractors = """["を","に"]"""))) })
        assertEquals("The AI returned duplicate drill answers. Please try again.", failure { AiResults.island(AiFixtures.island(AiFixtures.islandJson(distractors = """["を","は","が"]"""))) })
        assertEquals(AiText.OUTSIDE_KANA, failure { AiResults.island(AiFixtures.island(AiFixtures.islandJson(firstTokenKana = "watashi"))) })
        // A whole number written as 1.0 is still an integer index (JavaScript Number.isInteger).
        assertEquals(1, AiResults.island(AiFixtures.island(AiFixtures.islandJson(blankIndex = "1.0"))).sentences[0].blankIndex)
    }

    @Test fun userTextIsTrimmedAndLimited() {
        assertEquals("abc", AiText.userText("\u3000abc\n", 5)) // length is checked before trimming, as on the web
        assertEquals(AiFailure.Kind.INPUT, assertThrows(AiFailure::class.java) { AiText.userText("abcd", 3) }.kind)
    }
}
