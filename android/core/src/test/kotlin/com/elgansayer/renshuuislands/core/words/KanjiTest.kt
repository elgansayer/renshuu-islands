package com.elgansayer.renshuuislands.core.words

import com.elgansayer.renshuuislands.core.words.WordsFixture.journey
import com.elgansayer.renshuuislands.core.words.WordsFixture.kanji
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class KanjiTest {
    private val today = "2026-12-20"
    private val noExams = JsonObject(emptyMap())

    /** Passes both checks on the current character (`passK`). */
    private fun pass(m: KanjiMove, day: String, seed: Int = 1): KanjiMove {
        var page = journey.check(m.page, Random(seed))
        var bank = m.bank
        var move = journey.answer(page, bank, page.q!!.options.indexOf(page.q!!.answer), day)
        assertEquals("a right reading does not grade yet", bank, move.bank)
        page = journey.spell(move.page, Random(seed + 1))
        assertEquals(KanjiStep.SPELL, page.q!!.step)
        move = journey.answer(page, move.bank, page.q!!.options.indexOf(page.q!!.answer), day)
        return move
    }

    private fun fail(m: KanjiMove, day: String): KanjiMove {
        val page = journey.check(m.page, Random(9))
        return journey.answer(page, m.bank, page.q!!.options.indexOfFirst { it != page.q!!.answer }, day)
    }

    @Test
    fun `the bank holds every island, vocabulary and exam character with genuine words and readings`() {
        val han = Regex("\\p{sc=Han}")
        val texts = WordsFixture.sentences.map { it.ttsText } + WordsFixture.words.map { it.jp } +
            WordsFixture.papers.values.flatten().flatten().map { KanjiIndex.questionText(it) }
        val expected = texts.joinToString("").let { t -> han.findAll(t).map { it.value }.toSet() }
        assertEquals(1488, kanji.sorted.size)
        assertEquals(expected.size, kanji.sorted.size)
        assertEquals(kanji.sorted.size, kanji.sorted.toSet().size)
        assertEquals(115, kanji.start.size)
        assertEquals(kanji.start, kanji.sorted.take(115))
        for (ch in expected) {
            assertTrue(ch, kanji.cue(ch).isNotEmpty())
            val data = kanji.info(ch)!!
            assertTrue(ch, data.words.isNotEmpty())
            assertTrue(ch, data.words.all { it.jp.contains(ch) && !han.containsMatchIn(it.k) && it.k.isNotEmpty() && it.meaning.isNotEmpty() })
            assertTrue(ch, data.lines.all { it.ttsText.contains(ch) })
        }
        assertEquals("日", kanji.info("日")!!.words[0].jp)
        assertEquals("学校", kanji.info("学")!!.words[0].jp)
        assertEquals("N5", kanji.info("私")!!.level)
        assertTrue(kanji.info("雨")!!.papers.any { it.startsWith("N5 · ") })
    }

    @Test
    fun `a character unlocks only after both checks and reviews need a different day`() {
        var m = journey.choose(KanjiPage(), KanjiBank(), "私")
        assertEquals("私", m.bank.last)
        assertFalse(m.bank.known("私"))
        val read = journey.check(m.page, Random(2))
        val q = read.q!!
        assertEquals(KanjiStep.READ, q.step)
        assertEquals(kanji.info("私")!!.words[0].k, q.answer)
        assertEquals(4, q.options.toSet().size)
        m = pass(m, today)
        assertTrue(m.bank.known("私"))
        assertEquals(KanjiRecord(1, false, today, "2026-12-21"), m.bank.records["私"])
        assertEquals("Unlocked", m.bank.status("私", today))
        m = pass(journey.choose(m.page, m.bank, "私"), today)
        assertEquals(1, m.bank.records["私"]!!.step)
        m = pass(journey.choose(m.page, m.bank, "私"), "2026-12-21")
        assertEquals(KanjiRecord(2, false, "2026-12-21", "2026-12-24"), m.bank.records["私"])
        assertEquals("Retained", m.bank.status("私", "2026-12-21"))
        assertEquals("Due now", m.bank.status("私", "2026-12-24"))
        m = fail(journey.choose(m.page, m.bank, "私"), "2026-12-22")
        assertFalse(m.bank.known("私"))
        val r = m.bank.records["私"]!!
        assertEquals(0, r.step)
        assertEquals(r.last, r.due)
        assertEquals("Due now", m.bank.status("私", "2026-12-22"))
    }

    @Test
    fun `a wrong spelling also locks the character`() {
        var m = journey.choose(KanjiPage(), KanjiBank(), "雨")
        var page = journey.check(m.page, Random(1))
        m = journey.answer(page, m.bank, page.q!!.options.indexOf(page.q!!.answer), today)
        page = journey.spell(m.page, Random(2))
        m = journey.answer(page, m.bank, page.q!!.options.indexOfFirst { it != page.q!!.answer }, today)
        assertEquals(KanjiRecord(0, false, today, today), m.bank.records["雨"])
        assertEquals("Due now", m.bank.status("雨", today))
        assertNull("spell only after a right reading", journey.spell(journey.check(m.page, Random(3)), Random(4)).q!!.let { if (it.step == KanjiStep.SPELL) it else null })
    }

    @Test
    fun `marking known lasts a week and a later miss clears it`() {
        var bank = KanjiBank().grade("山", correct = true, manual = true, today = today)
        assertEquals(KanjiRecord(0, true, today, "2026-12-27"), bank.records["山"])
        assertTrue(bank.known("山"))
        assertEquals("Marked known", bank.status("山", today))
        assertEquals(KanjiSummary(unlocked = 1, marked = 1, retained = 0, due = 0), bank.summary(today))
        bank = bank.grade("山", correct = true, manual = false, today = "2026-12-21")
        assertEquals(KanjiRecord(1, false, "2026-12-21", "2026-12-22"), bank.records["山"])
        bank = bank.grade("山", correct = false, manual = false, today = "2026-12-22")
        assertFalse(bank.known("山"))
        assertEquals("Due now", bank.status("山", "2026-12-22"))
        assertEquals("New", bank.status("川", today))
    }

    @Test
    fun `a change made on an older copy is applied without undoing newer saved changes`() {
        val old = KanjiBank()
        val saved = old.grade("水", true, false, today).copy(last = "水")
        val mine = old.grade("火", true, true, today).copy(mode = KanjiBank.ALL)
        val merged = saved.rebase(old, mine)
        assertEquals(saved.records["水"], merged.records["水"])
        assertEquals(mine.records["火"], merged.records["火"])
        assertEquals(KanjiBank.ALL, merged.mode)
        assertEquals("水", merged.last)
    }

    @Test
    fun `checks offer four distinct choices that never repeat the answer's reading or spelling`() {
        for ((i, ch) in kanji.sorted.take(200).withIndex()) {
            val data = kanji.info(ch)!!
            for (step in KanjiStep.entries) {
                val q = kanji.question(ch, 0, step, Random(i))!!
                val s = data.words[0]
                assertEquals(if (step == KanjiStep.READ) s.k else s.jp, q.answer)
                assertEquals(ch, q.options.size, q.options.map { JapaneseText.fold(it) }.toSet().size)
                assertTrue(q.answer in q.options)
                assertTrue(ch, q.options.size == 4)
                if (step == KanjiStep.SPELL) assertTrue(q.options.all { JapaneseText.hasHan(it) })
            }
        }
    }

    @Test
    fun `the active set takes precedence and corrected reviews stay due today`() {
        var m = journey.start(KanjiPage(), KanjiBank(), today, noExams)
        val keys = m.bank.session!!.keys
        assertEquals(5, keys.size)
        assertEquals(kanji.sorted.take(5), keys)
        assertEquals(keys[0], m.page.current)
        m = pass(m, today)
        assertEquals("Next character", if (journey.sessionPart(m.page, m.bank) != null) "Next character" else "")
        m = journey.advance(m.page, m.bank)
        val k = keys[1]
        assertEquals(KanjiSession(keys, 1), m.bank.session)
        assertEquals(k, m.page.current)
        val hub = journey.list(m.page)
        assertEquals(KanjiNext(k, "Your current set"), journey.next(m.bank, today, noExams))
        m = journey.continueSet(hub, m.bank)
        assertEquals(k, m.page.current)
        m = fail(m, today)
        val due = journey.filter(journey.list(m.page), KanjiSource.DUE)
        assertEquals(listOf(k), journey.pool(due, m.bank, today, noExams))
        m = journey.batch(due, m.bank, today, noExams)
        assertEquals(k, m.page.current)
        assertEquals(KanjiSession(listOf(k), 0), m.bank.session)
        m = pass(m, today)
        m = journey.advance(m.page, m.bank)
        assertNull(m.bank.session)
        assertEquals(listOf(k), m.page.complete)
        assertNull(m.page.current)
        val after = journey.list(m.page)
        assertTrue(journey.pool(after, m.bank, today, noExams).isEmpty())
        assertEquals("You’re up to date.", journey.emptyText(after))
    }

    @Test
    fun `a missed check in a set can come back later and retry from the completion screen`() {
        var m = journey.begin(KanjiPage(), KanjiBank(), listOf("水", "火"))
        m = fail(m, today)
        assertNotNull(journey.sessionPart(m.page, m.bank))
        m = journey.advance(m.page, m.bank)
        assertEquals("火", m.page.current)
        m = journey.markKnown(m.page, m.bank, today)
        assertEquals("Marked known. You can relearn this character at any time.", m.toast)
        m = journey.advance(m.page, m.bank)
        assertEquals(listOf("水", "火"), m.page.complete)
        m = journey.again(m.page, m.bank)
        assertEquals(KanjiSession(listOf("水"), 0), m.bank.session)
        assertEquals("Choose a collection with characters first.", journey.begin(KanjiPage(), KanjiBank(), emptyList()).toast)
    }

    @Test
    fun `focused lists open one character directly and practise the word itself`() {
        val one = journey.listFrom(KanjiBank(), listOf("雨"), "Kanji in this word")
        assertEquals("雨", one.page.current)
        val two = journey.listFrom(KanjiBank(), kanji.chars("今日"), "Kanji in this word")
        assertNull(two.page.current)
        assertEquals(KanjiSource.SET, two.page.source)
        assertEquals(listOf("今", "日"), journey.pool(two.page, two.bank, today, noExams))
        val m = journey.choose(two.page, two.bank, "日")
        assertEquals("今日", kanji.info("日")!!.words[m.page.word].jp)
        val search = KanjiPage(query = "RAIN")
        assertTrue("雨" in journey.pool(search, KanjiBank(), today, noExams))
        val n4 = KanjiPage(level = "N4")
        assertTrue(journey.pool(n4, KanjiBank(), today, noExams).all { kanji.info(it)!!.level == "N4" })
        assertEquals(0, journey.clampPage(5, 0))
        assertEquals(1, journey.clampPage(5, 13))
    }

    private fun run(level: String, form: Int, ids: List<Int>, answers: List<Int>, mode: String = "practice") = buildJsonObject {
        put("mode", mode); put("form", form); put("level", level)
        put("ids", JsonArray(ids.map(::JsonPrimitive))); put("answers", JsonArray(answers.map(::JsonPrimitive)))
    }

    @Test
    fun `exam mistakes put tested characters first and a later right answer supersedes them`() {
        val paper = WordsFixture.papers.getValue("N5")[0]
        val i = paper.indexOfFirst { (it["passage"] as? JsonPrimitive)?.contentOrNull?.contains("【雨】") == true }
        assertTrue(i >= 0)
        val wrong = run("N5", 0, listOf(i), listOf(1))
        val exams = buildJsonObject { put("history", JsonArray(listOf(wrong))); put("active", JsonNull) }
        val missed = kanji.missed(exams, "N5")
        assertEquals("雨", missed.first())
        assertTrue(kanji.missed(exams, "N4").isEmpty())
        assertEquals(missed, kanji.missed(exams, "all"))
        val corrected = buildJsonObject { put("history", JsonArray(listOf(run("N5", 0, listOf(i), listOf(0)), wrong))); put("active", JsonNull) }
        assertTrue(kanji.missed(corrected, "N5").isEmpty())
        val blank = buildJsonObject { put("history", JsonArray(listOf(run("N5", 0, listOf(i), listOf(-1))))); put("active", JsonNull) }
        assertTrue(kanji.missed(blank, "N5").isEmpty())
        val timed = buildJsonObject { put("history", JsonArray(emptyList())); put("active", run("N5", 0, listOf(i), listOf(2), "timed")) }
        assertTrue(kanji.missed(timed, "N5").isEmpty())
        val untimed = buildJsonObject { put("history", JsonArray(emptyList())); put("active", run("N5", 0, listOf(i), listOf(2))) }
        assertEquals("雨", kanji.missed(untimed, "N5").first())
        val page = journey.fromMistakes("N5")
        assertEquals(KanjiSource.MISSED, page.source)
        assertEquals("From exam mistakes", page.title)
        assertEquals("雨", journey.pool(page, KanjiBank(), today, exams).first())
        assertEquals(KanjiNext("雨", "From a missed question"), journey.next(KanjiBank(), today, exams))
        assertEquals(KanjiNext(kanji.sorted.first(), "Up next"), journey.next(KanjiBank(), today, noExams))
        val start = journey.start(KanjiPage(), KanjiBank(), today, exams)
        assertEquals("雨", start.bank.session!!.keys.first())
        assertEquals(paper[i]["type"]!!.jsonPrimitive.content, "Kanji reading")
    }
}
