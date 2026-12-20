package com.elgansayer.renshuuislands.core.backup

import com.elgansayer.renshuuislands.core.progress.DayActivity
import com.elgansayer.renshuuislands.core.progress.KnownReason
import com.elgansayer.renshuuislands.core.progress.Progress
import com.elgansayer.renshuuislands.core.progress.ProgressState
import com.elgansayer.renshuuislands.core.time.Days
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneId

/** Ports of tests/progress.test.mjs behaviour. */
class ProgressTest {
    private val empty = ProgressState()

    @Test fun unaidedListeningOnTwoDaysIsCheckedKnown() {
        var p = Progress.recordCheck(empty, "a", true, "2026-12-01", "listening", false)
        assertEquals("Learning", Progress.status(p.record("a")).label)
        assertTrue(Progress.status(p.record("a")).detail.startsWith("One day of listening success"))
        assertEquals("2026-12-02", p.record("a").nextReview)
        p = Progress.recordCheck(p, "a", true, "2026-12-01", "listening", false)
        assertEquals(1, p.record("a").listenDays.size)
        p = Progress.recordCheck(p, "a", true, "2026-12-03", "listening", false)
        assertEquals(KnownReason.CHECKED, Progress.status(p.record("a")).reason)
        assertEquals("2026-12-10", p.record("a").nextReview)
    }

    @Test fun hintedOrReadingChecksNeverCreateListeningEvidence() {
        var p = Progress.recordCheck(empty, "a", true, "2026-12-01", "listening", true)
        p = Progress.recordCheck(p, "a", true, "2026-12-02", "blank", false)
        p = Progress.recordCheck(p, "a", true, "2026-12-03", "listening", null)
        assertTrue(p.record("a").listenDays.isEmpty())
        assertEquals(3L, p.record("a").attempts)
    }

    @Test fun missResetsListeningButNotManualKnown() {
        var p = Progress.mark(empty, "a", "known", "2026-12-01")
        p = Progress.recordCheck(p, "a", true, "2026-12-02", "listening", false)
        p = Progress.recordCheck(p, "a", false, "2026-12-03", "listening", false)
        assertTrue(p.record("a").listenDays.isEmpty())
        assertTrue(p.record("a").manualKnown)
        assertEquals("2026-12-03", p.record("a").nextReview)
    }

    @Test fun listenOnlySetsNextReviewWhenEmptyAndNeverMastery() {
        var p = Progress.recordListen(empty, "a", "2026-12-01")
        assertEquals("2026-12-01", p.record("a").nextReview)
        repeat(50) { p = Progress.recordListen(p, "a", "2026-12-0${(it % 9) + 1}") }
        assertFalse(Progress.status(p.record("a")).known)
        assertEquals(51L, p.record("a").listens)
    }

    @Test fun invalidEventsReturnTheSameState() {
        assertSame(empty, Progress.recordCheck(empty, "a", null, "2026-12-01", "listening", false))
        assertSame(empty, Progress.recordCheck(empty, "a", true, "2026-02-30", "listening", false))
        assertSame(empty, Progress.recordListen(empty, "__proto__", "2026-12-01"))
    }

    @Test fun parkingAndDue() {
        var p = Progress.mark(empty, "a", "easy", "2026-12-01")
        assertTrue(p.record("a").parked)
        assertFalse(Progress.due(p, "a", "2026-12-30"))
        p = Progress.mark(p, "a", "restore", null)
        assertFalse(p.record("a").parked)
        assertTrue(Progress.due(p, "a", "2026-12-08"))
        assertFalse(Progress.due(p, "a", "2026-12-07"))
        assertTrue(Progress.due(empty, "b", "2026-12-07"))
    }

    @Test fun rankPrioritisesDueHardItems() {
        var p = Progress.mark(empty, "parked", "easy", "2026-12-01")
        p = Progress.mark(p, "hard", "hard", "2026-12-01")
        p = Progress.mark(p, "known", "known", "2026-12-01")
        assertEquals(listOf("hard", "new", "known", "parked"), Progress.rank(p, listOf("parked", "known", "new", "hard"), "2026-12-02"))
    }

    @Test fun midnightAndTimezoneChangeUseTheNewLocalDate() {
        val beforeMidnight = 1_765_234_799_000L // 2025-12-08T22:59:59Z
        assertEquals("2025-12-08", Days.of(beforeMidnight, ZoneId.of("Europe/London")))
        assertEquals("2025-12-09", Days.of(beforeMidnight + 3_601_000, ZoneId.of("Europe/London")))
        assertEquals("2025-12-09", Days.of(beforeMidnight, ZoneId.of("Asia/Tokyo")))
        assertEquals("2026-03-01", Days.add("2026-02-28", 1))
        assertFalse(Days.isDate("2026-02-29"))
    }

    @Test fun dailyGoalCountsDistinctLines() {
        var a = DayActivity()
        a = a.touch("input", "x").touch("input", "x").touch("shadow", "y")
        assertEquals(listOf("x", "y"), a.ids)
        val o = Progress.overview(empty, mapOf("2026-12-08" to a), setOf("x", "y", "z"), "2026-12-08", 2)
        assertEquals(2, o.today)
        assertEquals(7, o.last7.size)
    }
}
