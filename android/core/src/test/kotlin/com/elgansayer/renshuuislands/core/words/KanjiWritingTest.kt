package com.elgansayer.renshuuislands.core.words

import com.elgansayer.renshuuislands.core.words.KanjiWriting.Companion.markup
import com.elgansayer.renshuuislands.core.words.WordsFixture.writing
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class KanjiWritingTest {
    private val today = "2026-12-20"
    private val han = Regex("\\p{sc=Han}")
    private fun known(vararg ks: String, mode: String = KanjiBank.LEARNED, ruby: Boolean = true) =
        ks.fold(KanjiBank(mode = mode, ruby = ruby)) { b, k -> b.grade(k, correct = true, manual = true, today = today) }

    @Test
    fun `learned writing keeps unknown compounds in kana and respects furigana`() {
        val text = "今日は月曜日です。"
        val reading = "きょうは げつようびです。"
        assertFalse(han.containsMatchIn(markup(writing.render(text, reading, known("日")))))
        assertEquals("<ruby>今日<rt>きょう</rt></ruby>は げつようびです。", markup(writing.render(text, reading, known("日", "今"))))
        assertTrue(markup(writing.render("今日は雨です。", "きょうは あめです。", known("日", "今"))).startsWith("<ruby>今日<rt>きょう"))
        assertEquals("今日は あめです。", markup(writing.render("今日は雨です。", "きょうは あめです。", known("日", "今", ruby = false))))
        assertFalse(markup(writing.render("今日は雨です。", "きょうは あめです。", known("日", "今", mode = KanjiBank.KANA))).contains("今日"))
        assertEquals("今日は雨です。", markup(writing.render("今日は雨です。", "きょうは あめです。", KanjiBank(mode = KanjiBank.ALL, ruby = false))))
        assertEquals("今日は雨です。", markup(writing.render("今日は雨です。", "きょうは あめです。", KanjiBank(), preview = true)))
        assertEquals("きょうはあめです。", markup(writing.render("今日は雨です。", "きょうは あめです。", KanjiBank(), spacing = false)))
        assertEquals("<ruby>私<rt>わたし</rt></ruby>", markup(writing.render("私", "わたし", known("私"))))
        assertEquals("わたし", WordsFixture.writing.render("私", "わたし", KanjiBank()).single().text)
    }

    @Test
    fun `every course line aligns and keeps its reading in all-kanji mode`() {
        val bank = KanjiBank(mode = KanjiBank.ALL, ruby = true)
        val failures = ArrayList<String>()
        for (s in WordsFixture.sentences) {
            val reading = WordsFixture.kana(s)
            val pieces = writing.render(s.ttsText, reading, bank)
            val back = KanjiWriting.spoken(pieces).filterNot(JapaneseText::isSpace)
            if (back != reading.filterNot(JapaneseText::isSpace)) failures += s.id
        }
        assertEquals(failures.take(20).joinToString(","), 0, failures.size)
        assertEquals(9300, WordsFixture.sentences.size)
    }

    @Test
    fun `segments pair whole runs with their reading`() {
        val plan = writing.segments("今日は月曜日です。", "きょうは げつようびです。")!!
        assertEquals(listOf("今日" to "きょう", "月曜日" to "げつようび"), plan.map { it.part to it.yomi })
        assertEquals(0, plan[0].from)
        assertEquals(3, plan[0].to)
        assertEquals(listOf("今日", "は", "ABC１２", "、", "日々"), KanjiWriting.split("今日はABC１２、日々"))
    }
}
