package com.elgansayer.shimasanpo.core.ai

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.URI
import java.net.URLDecoder

class AiReportTest {
    private fun query(url: String): Map<String, String> =
        URI(url).rawQuery.split("&").associate { pair ->
            val (k, v) = pair.split("=", limit = 2)
            k to URLDecoder.decode(v, "UTF-8")
        }

    @Test
    fun prefillsTheIssueFormFields() {
        val url = AiReport.issueUrl(AiReport.Feature.COACH_REPLY, AiReport.Reason.OFFENSIVE, "  こんにちは & more  ", "rude?", "1.0.0")
        assertTrue(url.startsWith(AiReport.ISSUES + "?"))
        val q = query(url)
        assertEquals(AiReport.TEMPLATE, q["template"])
        assertEquals("AI content report: Coach conversation reply", q["title"])
        assertEquals("Coach conversation reply", q["feature"])
        assertEquals("Offensive, hateful or harassing", q["reason"])
        assertEquals("こんにちは & more", q["content"])
        assertEquals("rude?", q["note"])
        assertEquals("1.0.0", q["version"])
    }

    @Test
    fun encodesSpacesAsPercent20AndNeverPlus() {
        val url = AiReport.issueUrl(AiReport.Feature.ISLAND, AiReport.Reason.OTHER, "a b+c", "", "1")
        assertFalse(url.contains("+"))
        assertTrue(url.contains("content=a%20b%2Bc"))
    }

    @Test
    fun leavesOutAnEmptyNote() {
        val url = AiReport.issueUrl(AiReport.Feature.SOUND_HOOK, AiReport.Reason.WRONG, "x", "   ", "1")
        assertFalse(query(url).containsKey("note"))
    }

    @Test
    fun clipsLongTextByItsEncodedLength() {
        val url = AiReport.issueUrl(AiReport.Feature.ISLAND, AiReport.Reason.HARMFUL, "あ".repeat(5000), "の ".repeat(900), "1")
        val raw = URI(url).rawQuery.split("&").associate { it.substringBefore("=") to it.substringAfter("=") }
        assertTrue(raw["content"]!!.length <= AiReport.MAX_CONTENT_ENCODED)
        assertTrue(raw["note"]!!.length <= AiReport.MAX_NOTE_ENCODED)
        assertTrue(url.length < 6000)
        val q = query(url)
        assertTrue(q["content"]!!.endsWith("あ…"))
        assertTrue(q["note"]!!.endsWith("の…"))
    }

    @Test
    fun cutsAtWholeCharactersOnlyWhenTooLong() {
        assertEquals("abc", AiReport.clipEncoded("  abc ", 100))
        assertEquals("%E3%81%82%E3%81%82", AiReport.clipEncoded("ああ", 18))
        assertEquals("%E3%81%82%E2%80%A6", AiReport.clipEncoded("あああ", 18))
    }
}
