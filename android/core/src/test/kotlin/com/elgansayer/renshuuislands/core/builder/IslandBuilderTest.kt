package com.elgansayer.renshuuislands.core.builder

import com.elgansayer.renshuuislands.core.backup.BackupException
import com.elgansayer.renshuuislands.core.content.Sentence
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class IslandBuilderTest {
    private fun create(source: String, name: String = "My commute", level: String = "N3", islands: List<JsonObject> = emptyList()) =
        IslandBuilder.create(name, level, source, islands, emptyList(), "seed")

    @Test fun `web test - validates all lines before saving`() {
        try { create("I walk. | あるきます。\nBad | 駅"); fail() } catch (e: BackupException) {
            assertEquals("Line 2. Use hiragana or katakana for all Japanese text, including the note.", e.message)
        }
    }

    @Test fun `web test - level, romaji and note`() {
        val r = create("I walk. | あるきます。\nLet’s go. | いきましょう。 | Suggest a plan")
        assertEquals("N3", r.island["level"]!!.jsonPrimitive.content)
        assertEquals("N3", r.sentences[1]["level"]!!.jsonPrimitive.content)
        val t0 = (r.sentences[0]["tokens"] as JsonArray)[0].jsonObject
        assertEquals("arukimasu", t0["romaji"]!!.jsonPrimitive.content)
        assertEquals("Suggest a plan", r.sentences[1]["patternNote"]!!.jsonPrimitive.content)
        assertEquals("custom-seed-0", r.sentences[0]["id"]!!.jsonPrimitive.content)
        assertEquals("personal", r.island["track"]!!.jsonPrimitive.content)
    }

    @Test fun `particles get spoken readings and distractors fill to three`() {
        val r = create("I am Ken. | わたし は けん です。")
        val tokens = r.sentences[0]["tokens"] as JsonArray
        val wa = tokens[1].jsonObject
        assertEquals("particle", wa["pos"]!!.jsonPrimitive.content)
        assertEquals("わ", wa["tts"]!!.jsonPrimitive.content)
        assertEquals("wa", wa["romaji"]!!.jsonPrimitive.content)
        assertEquals("わたしはけんです。", r.sentences[0]["ttsText"]!!.jsonPrimitive.content)
        assertEquals(3, (r.sentences[0]["distractors"] as JsonArray).size)
        assertEquals(3, r.sentences[0]["blankIndex"]!!.jsonPrimitive.content.toInt())
    }

    @Test fun `duplicate japanese, missing columns and duplicate names are rejected`() {
        for ((src, msg) in listOf(
            "A | あい。\nB | あい" to "Line 2 repeats the Japanese on line 1. Keep one copy.",
            "only english" to "Line 1. Use English | kana, followed by an optional third column for a note.",
            "あ | あ" to "Line 1. Put the English meaning first.",
            "Hi | <b>あ</b>" to "Line 1. Use plain text without angle brackets or control characters.",
        )) {
            try { create(src); fail(src) } catch (e: BackupException) { assertEquals(msg, e.message) }
        }
        val existing = listOf(JsonObject(mapOf("id" to JsonPrimitive("custom-x"), "name" to JsonPrimitive("My  Commute"))))
        try { create("I walk. | あるきます。", islands = existing); fail() } catch (e: BackupException) {
            assertTrue(e.message!!.startsWith("You already have an island with this name"))
        }
    }

    @Test fun `romanise matches the web table`() {
        assertEquals("kyou", Romanise("きょう"))
        assertEquals("shashin", Romanise("しゃしん"))
        assertEquals("kitte", Romanise("きって"))
        assertEquals("koohii", Romanise("コーヒー"))
        assertEquals("chotto", Romanise("ちょっと"))
        assertEquals("fairu", Romanise("ふぁいる"))
    }

    @Test fun `csv quotes every cell and uses CRLF`() {
        val s = Sentence.from(JsonObject(mapOf(
            "id" to JsonPrimitive("x"), "islandId" to JsonPrimitive("i"), "english" to JsonPrimitive("Say \"hi\""),
            "ttsText" to JsonPrimitive("やあ。"), "tokens" to JsonArray(listOf(JsonObject(mapOf("kana" to JsonPrimitive("やあ"), "romaji" to JsonPrimitive("yaa"))))),
            "end" to JsonPrimitive("。"), "patternNote" to JsonPrimitive("note"),
        )))
        val csv = IslandBuilder.csv(listOf(s))
        assertEquals("\"English\",\"Kana\",\"Romaji\",\"Notes\"\r\n\"Say \"\"hi\"\"\",\"${s.kana}\",\"yaa\",\"note\"", csv)
    }
}
