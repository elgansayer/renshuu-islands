package com.elgansayer.renshuuislands.core.exams

import com.elgansayer.renshuuislands.core.backup.WebNormaliser
import com.elgansayer.renshuuislands.core.support.Ids
import com.elgansayer.renshuuislands.core.support.TestData
import com.elgansayer.renshuuislands.core.walk.Lang
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.put
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/** Ported from web/tests/app.test.mjs exam cases, driven by a fake wall clock over the real paper bank. */
class ExamCentreTest {
    private class FakeClock(var now: Long = 1_800_000_000_000L) { fun advance(ms: Long) { now += ms } }

    private val centre = ExamCentre(bank)
    private val clock = FakeClock()
    private val today = "2026-12-20"
    private val min = 60_000L

    /** Persist and reload, as an app restart does. */
    private fun restart(s: ExamsState) = centre.load(s.toJson(), clock.now, today)
    private fun expire(s: ExamsState) = centre.expire(s, clock.now, today)

    @Test fun `bank has five full papers per level with the web skill counts`() {
        val expected = mapOf("N5" to listOf(21, 17, 5, 24), "N4" to listOf(28, 21, 8, 28), "N3" to listOf(35, 22, 16, 28), "N2" to listOf(30, 21, 20, 30))
        var total = 0
        for ((level, counts) in expected) {
            assertEquals(5, bank.forms(level))
            for (f in 0 until 5) {
                val p = bank.paper(level, f)
                assertEquals(counts, ExamCentre.SKILLS.map { k -> p.count { it.kind == k } })
                assertTrue(p.all { it.options.size in 3..4 })
                total += p.size
            }
        }
        assertEquals(1770, total)
    }

    @Test fun `timed mock keeps order and answers on resume, enforces sections, breaks and the audio lock`() {
        var s = centre.timed(ExamsState(), 0, clock.now, today, Random(1))
        assertEquals(clock.now + 20 * min, s.active!!.until)
        s = centre.answer(s, 1); s = centre.flag(s)
        val order0 = s.active!!.order!![0]
        s = restart(s)
        val t = s.active!!
        assertEquals(1, t.answers[0]); assertEquals(listOf(0), t.flag); assertEquals(order0, t.order!![0])
        assertSame(s, centre.go(s, t.ids.size - 1)) // outside the vocabulary section
        clock.advance(20 * min + 10); s = expire(s)
        assertTrue(s.active!!.pause); assertNull(s.active!!.until)
        assertSame(s, centre.answer(s, 0)) // nothing works during a break
        s = centre.continueSection(s, clock.now)
        assertEquals(clock.now + 40 * min, s.active!!.until)
        clock.advance(40 * min + 10); s = expire(s)
        assertTrue(s.active!!.pause)
        s = centre.continueSection(s, clock.now)
        val pos = s.active!!.at
        assertTrue(centre.item(s.active!!).listening)
        assertSame(s, centre.answer(s, 0)) // not heard yet
        assertSame(s, centre.reveal(s)) // no script in a timed mock
        assertTrue(centre.canListen(s.active!!))
        s = centre.markPlayed(s, pos)
        assertFalse(centre.canListen(s.active!!)) // one completed play per item
        assertSame(s, centre.markPlayed(s, pos))
        s = centre.answer(s, 0); assertEquals(0, s.active!!.answers[pos])
        s = centre.answer(s, 2); assertEquals(2, s.active!!.answers[pos]) // can change within the section
        s = centre.answer(s, 0)
        clock.advance(30 * min + 10); s = expire(s)
        assertNull(s.active); assertEquals(1, s.history.size)
        assertEquals(today, s.history[0].date); assertNull(s.history[0].order); assertNull(s.history[0].until)
        s = centre.retry(s, 0, clock.now, today, Random(2))
        assertEquals(ExamCentre.REVIEW, s.active!!.mode)
        assertEquals(t.ids.size - 1, s.active!!.ids.size)
    }

    @Test fun `a resumed exam keeps its remaining time and a tampered deadline is capped`() {
        var s = centre.timed(ExamsState(), 1, clock.now, today, Random(3))
        clock.advance(5 * min + 400)
        s = restart(s)
        assertEquals(15 * 60L, centre.remainingSeconds(s.active!!, clock.now))
        val far = s.toJson().let { j ->
            JsonObject(j + ("active" to JsonObject(j["active"]!!.jsonObject + ("until" to JsonPrimitive(clock.now + 999 * min)))))
        }
        assertEquals(clock.now + 20 * min, centre.load(far, clock.now, today).active!!.until)
        val missing = s.toJson().let { j -> JsonObject(j + ("active" to JsonObject(j["active"]!!.jsonObject - "until"))) }
        assertTrue(centre.isExpired(centre.load(missing, clock.now, today).active, clock.now))
    }

    @Test fun `an exam left open closes only the expired section and waits for the next start`() {
        var s = centre.timed(ExamsState(), 0, clock.now, today, Random(4))
        clock.advance(3 * 60 * min) // away for three hours
        s = expire(restart(s))
        val r = s.active!!
        assertTrue(r.pause)
        assertEquals(1, centre.currentSection(r))
        assertEquals(centre.bounds(r).first(), r.at)
        s = centre.continueSection(s, clock.now)
        assertEquals(40 * 60L, centre.remainingSeconds(s.active!!, clock.now))
    }

    @Test fun `N2 runs two sections`() {
        var s = centre.setLevel(ExamsState(), "N2")
        s = centre.timed(s, 4, clock.now, today, Random(5))
        assertEquals("Language & reading", ExamCentre.sectionTitle("N2", centre.currentSection(s.active!!)))
        clock.advance(105 * min + 1); s = expire(s)
        assertTrue(s.active!!.pause)
        s = centre.continueSection(s, clock.now)
        clock.advance(50 * min + 1); s = expire(s)
        assertNull(s.active); assertEquals(4, s.history[0].form)
    }

    @Test fun `all twenty timed forms run through their section boundaries, playback gates and scoring`() {
        var s = ExamsState()
        var total = 0; var plays = 0
        for (level in ExamCentre.LEVELS) {
            s = centre.setLevel(s, level)
            for (form in 0 until 5) {
                s = centre.timed(s, form, clock.now, today, Random(form))
                while (s.active != null) {
                    val r = s.active!!
                    if (centre.item(r).listening) { s = centre.markPlayed(s, r.at); plays++ }
                    s = centre.answer(s, 0); total++
                    val last = centre.bounds(s.active!!).last()
                    if (s.active!!.at == last) {
                        s = centre.submitSection(s, today)
                        if (s.active != null) s = centre.continueSection(s, clock.now)
                    } else s = centre.go(s, s.active!!.at + 1)
                }
                val h = s.history[0]
                assertEquals(level, h.level); assertEquals(form, h.form)
                assertTrue(h.answers.all { it == 0 })
                assertEquals(ExamCentre.Score(h.ids.size, h.ids.size), centre.score(h))
            }
        }
        assertEquals(1770, total); assertEquals(550, plays)
        assertEquals(20, restart(s).history.size)
    }

    @Test fun `scores per skill and overall like the web, unanswered counting as wrong`() {
        var s = centre.drill(ExamsState(), "Grammar", clock.now, today, Random(6))
        val r0 = s.active!!
        assertEquals(17, r0.ids.size)
        assertTrue(r0.ids.all { bank.paper("N5", 0)[it].kind == "Grammar" })
        s = centre.answer(s, 0) // q0 correct
        s = centre.go(s, 1); s = centre.answer(s, 1) // q1 wrong
        assertSame(s, centre.answer(s, 0)) // untimed answers are final
        s = centre.go(s, 2) // q2 unanswered
        s = centre.submitSection(s, today)
        val h = s.history[0]
        assertEquals(ExamCentre.Score(1, 17), centre.score(h))
        assertEquals(ExamCentre.Score(1, 17), centre.score(h, "Grammar"))
        assertEquals(ExamCentre.Score(0, 0), centre.score(h, "Reading"))
        assertNull(centre.score(h, "Reading").ratio)
        assertEquals("Grammar", centre.weakest(h))
        assertEquals(16, h.answers.count { it != 0 })
    }

    @Test fun `untimed listening needs a play or the script, which counts as help`() {
        var s = centre.drill(ExamsState(), "Listening", clock.now, today, Random(7))
        assertSame(s, centre.answer(s, 0))
        s = centre.reveal(s)
        assertEquals(listOf(0), s.active!!.revealed)
        s = centre.answer(s, 0)
        assertEquals(0, s.active!!.answers[0])
        s = centre.go(s, 1)
        assertTrue(centre.canListen(s.active!!))
        s = centre.markPlayed(s, 1)
        assertTrue(centre.canListen(s.active!!)) // untimed replays are allowed
    }

    @Test fun `read-aloud help is recorded only before answering an ordinary question`() {
        var s = centre.practice(ExamsState(), 0, clock.now, today, Random(8))
        val items = bank.paper("N5", 0)
        val plain = items.indexOfFirst { !it.listening && !it.testsKanji }
        s = centre.go(s, plain)
        s = centre.markHelped(s, plain)
        assertEquals(listOf(plain), s.active!!.revealed)
        val kanji = items.indexOfFirst { it.testsKanji }
        s = centre.go(s, kanji)
        assertSame(s, centre.markHelped(s, kanji))
    }

    @Test fun `diagnostics sample every skill, rotate forms and weight the weakest skill`() {
        var s = centre.diagnostic(ExamsState(), clock.now, today, Random(9))
        val r = s.active!!
        assertEquals(0, r.form)
        assertEquals(listOf(3, 3, 3, 3), ExamCentre.SKILLS.map { k -> r.ids.count { bank.paper("N5", 0)[it].kind == k } })
        // Answer everything correctly except reading.
        for (i in r.ids.indices) {
            s = centre.go(s, i)
            if (centre.item(s.active!!).listening) s = centre.reveal(s)
            s = centre.answer(s, if (centre.item(s.active!!).kind == "Reading") 1 else 0)
        }
        s = centre.submitSection(s, today)
        assertEquals("Reading", centre.weakest(s.history[0]))
        assertEquals("Stay with N5 and practise your weakest skill first. This short sample only suggests a starting point.", centre.diagnosticAdvice(s.history[0]))
        s = centre.diagnostic(s, clock.now, today, Random(10))
        val next = s.active!!
        assertEquals(1, next.form)
        assertEquals(listOf(2, 3, 5, 2), ExamCentre.SKILLS.map { k -> next.ids.count { bank.paper("N5", 1)[it].kind == k } })
    }

    @Test fun `history keeps the newest eighty`() {
        var s = ExamsState()
        repeat(81) { n ->
            s = centre.drill(s, "Reading", clock.now, "2026-12-%02d".format(1 + n % 28), Random(n))
            s = centre.submitSection(s, "2026-12-%02d".format(1 + n % 28))
        }
        assertEquals(80, s.history.size)
        assertEquals("2026-12-25", s.history[0].date) // the 81st attempt (n = 80)
    }

    @Test fun `option order is a fresh permutation and never puts the answer at a predictable position`() {
        val positions = mutableMapOf(3 to IntArray(3), 4 to IntArray(4))
        var s = ExamsState()
        for (level in ExamCentre.LEVELS) {
            s = centre.setLevel(s, level)
            for (form in 0 until 5) {
                s = centre.timed(s, form, clock.now, today, Random(level.hashCode() * 31 + form))
                val r = s.active!!
                r.order!!.forEachIndexed { i, o ->
                    val len = centre.item(r, i).options.size
                    assertEquals((0 until len).toList(), o.sorted())
                    positions.getValue(len)[o.indexOf(0)]++
                }
                s = centre.discard(s)
            }
        }
        for ((len, counts) in positions) {
            val n = counts.sum().toDouble()
            counts.forEach { c -> assertTrue("answer position spread for $len options: ${counts.toList()}", c / n in (1.0 / len - .1)..(1.0 / len + .1)) }
        }
        // Two attempts of the same paper do not share one fixed layout.
        val a = centre.timed(ExamsState(), 0, clock.now, today, Random(100)).active!!.order
        val b = centre.timed(ExamsState(), 0, clock.now, today, Random(101)).active!!.order
        assertNotEquals(a, b)
    }

    @Test fun `a run stored without an order gets the same seeded order on every load`() {
        val s = centre.timed(ExamsState(), 2, clock.now, today, Random(11))
        val stripped = s.toJson().let { j -> JsonObject(j + ("active" to JsonObject(j["active"]!!.jsonObject - "order"))) }
        val first = centre.load(stripped, clock.now, today).active!!.order!!
        clock.advance(min)
        assertEquals(first, centre.load(stripped, clock.now, today).active!!.order)
        val atZero = first.count { it[0] == 0 }
        assertTrue("seeded orders must not favour the first slot: $atZero of ${first.size}", atZero < first.size / 2)
        // A broken per-question order is repaired; valid ones are kept.
        val broken = s.toJson().let { j ->
            val o = (j["active"]!!.jsonObject["order"] as JsonArray).toMutableList()
            o[0] = JsonArray(listOf(JsonPrimitive(0), JsonPrimitive(0)))
            JsonObject(j + ("active" to JsonObject(j["active"]!!.jsonObject + ("order" to JsonArray(o)))))
        }
        val repaired = centre.load(broken, clock.now, today).active!!.order!!
        assertEquals((0 until repaired[0].size).toList(), repaired[0].sorted())
        assertEquals(s.active!!.order!!.drop(1), repaired.drop(1))
    }

    @Test fun `saved exam state survives WebNormaliser unchanged`() {
        var s = centre.practice(ExamsState(), 3, clock.now, today, Random(12))
        s = centre.answer(s, 2); s = centre.flag(s); s = centre.submitSection(s, today)
        s = centre.setLevel(s, "N3")
        s = centre.timed(s, 1, clock.now, today, Random(13))
        s = centre.answer(s, 1); s = centre.flag(s); s = centre.go(s, 1)
        roundTrip(s) // running timed section with a deadline
        clock.advance(30 * min + 1); s = expire(s)
        assertTrue(s.active!!.pause)
        roundTrip(s) // on a break
        s = centre.discard(s)
        roundTrip(s) // history only
        s = centre.diagnostic(s, clock.now, today, Random(14))
        s = centre.reveal(s)
        roundTrip(s)
        roundTrip(restart(s))
    }

    private fun roundTrip(s: ExamsState) {
        val json = s.toJson()
        val raw = buildJsonObject {
            put("version", 1); put("customIslands", JsonArray(emptyList())); put("customSentences", JsonArray(emptyList()))
            put("exams", json)
        }
        val back = WebNormaliser.normalise(raw, Ids.ids).state.exams
        assertEquals(json, back)
        assertEquals(json.toString(), back.toString())
        assertEquals(s, centre.load(back, clock.now, today))
    }

    @Test fun `explanations split into Japanese readings and English`() {
        val q = bank.paper("N5", 0)[0]
        assertEquals("雨（あめ） means rain.", q.why)
        assertEquals(listOf("あめ" to Lang.JA, "means rain." to Lang.EN), ExamCentre.explanation(q))
    }

    companion object {
        val bank: PaperBank by lazy { PaperBank.of(TestData.json("papers").jsonObject) }
    }
}
