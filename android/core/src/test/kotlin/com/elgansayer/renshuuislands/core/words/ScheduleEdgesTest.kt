package com.elgansayer.renshuuislands.core.words

import com.elgansayer.renshuuislands.core.time.Days
import kotlinx.serialization.json.JsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime

/** Reviews follow the learner's local calendar day, whatever the clock time or zone. */
class ScheduleEdgesTest {
    private fun ms(local: String, zone: String) = ZonedDateTime.of(java.time.LocalDateTime.parse(local), ZoneId.of(zone)).toInstant().toEpochMilli()

    @Test
    fun `one minute either side of local midnight counts as two days`() {
        val zone = ZoneId.of("Europe/London")
        val late = Days.of(ms("2026-12-20T23:59:59.999", "Europe/London"), zone)
        val early = Days.of(ms("2026-12-21T00:00:00", "Europe/London"), zone)
        assertEquals("2026-12-20", late)
        assertEquals("2026-12-21", early)
        var bank = KanjiBank().grade("私", true, false, late)
        bank = bank.grade("私", true, false, late)
        assertEquals(1, bank.records["私"]!!.step)
        bank = bank.grade("私", true, false, early)
        assertEquals(2, bank.records["私"]!!.step)
        val w = WordBank.nextReview(WordBank.nextReview(null, true, late), true, early)
        assertEquals(Review("2026-12-24", 2, early), w)
    }

    @Test
    fun `the same instant is a different day in different zones`() {
        val instant = ms("2026-12-20T12:30:00", "UTC")
        assertEquals("2026-12-21", Days.of(instant, ZoneId.of("Pacific/Auckland")))
        assertEquals("2026-12-20", Days.of(instant, ZoneId.of("America/Los_Angeles")))
        val bank = KanjiBank().grade("山", true, false, "2026-12-20")
        assertFalse(bank.due("山", "2026-12-20"))
        assertTrue(bank.due("山", "2026-12-21"))
        // Travelling west after a review: the earlier date is still another day, as in the web app.
        assertEquals(2, bank.grade("山", true, false, "2026-12-19").records["山"]!!.step)
    }

    @Test
    fun `intervals are calendar days across daylight saving, month ends and leap days`() {
        assertEquals("2026-03-29", Days.add("2026-03-28", 1))
        assertEquals("2026-10-26", Days.add("2026-10-25", 1))
        assertEquals("2028-02-29", Days.add("2027-12-31", 60))
        assertEquals("2028-02-29", WordBank.nextReview(null, true, "2028-02-28").due)
        val r = WordBank.nextReview(Review("2026-03-01", 5, "2026-02-01"), true, "2026-03-28")
        assertEquals(Review("2026-05-27", 6, "2026-03-28"), r)
        val k = KanjiBank(records = mapOf("水" to KanjiRecord(3, false, "2026-10-20", "2026-10-27"))).grade("水", true, false, "2026-10-25")
        assertEquals(KanjiRecord(4, false, "2026-10-25", "2026-11-08"), k.records["水"])
    }

    @Test
    fun `due means on or before today and the list counts update at midnight`() {
        val vocab = WordsFixture.vocab
        val w = vocab.entries.first()
        val bank = WordBank.from(WordBank.answer(JsonObject(emptyMap()), w.id, Skill.MEANING, true, "2026-12-20"))
        assertFalse(bank.due(w.id, Skill.MEANING, "2026-12-20"))
        assertTrue(bank.due(w.id, Skill.MEANING, "2026-12-21"))
        assertTrue(bank.due(w.id, Skill.MEANING, "2027-01-05"))
        assertEquals(0, vocab.dueCount(bank, w.level, "2026-12-20"))
        assertEquals(1, vocab.dueCount(bank, w.level, "2026-12-21"))
    }
}
