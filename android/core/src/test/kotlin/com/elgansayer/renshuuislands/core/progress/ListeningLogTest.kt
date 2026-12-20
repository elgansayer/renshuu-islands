package com.elgansayer.renshuuislands.core.progress

import com.elgansayer.renshuuislands.core.backup.UserState
import com.elgansayer.renshuuislands.core.backup.WebNormaliser
import com.elgansayer.renshuuislands.core.content.RiJson
import com.elgansayer.renshuuislands.core.content.parseObject
import com.elgansayer.renshuuislands.core.support.Ids
import com.elgansayer.renshuuislands.core.time.ReminderTime
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.jsonArray
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneId

/** The native-listening log (backup field `listening`) and the daily reminder time. */
class ListeningLogTest {
    private val day = "2026-12-20"

    @Test fun `logging a session adds its minutes to practice time and cleans the note`() {
        val s = ListeningLog.add(UserState(), ListeningSession(day, 15, 2, "  <b>anime</b> ep 3\u202e "))
        assertEquals(1, s.listening.size)
        assertEquals(" b anime /b  ep 3".trim(), s.listening[0].note)
        assertEquals(900.0, s.activity[day]!!.seconds, 0.0)
        // Out-of-range sessions change nothing.
        assertEquals(s, ListeningLog.add(s, ListeningSession(day, 0, 2)))
        assertEquals(s, ListeningLog.add(s, ListeningSession(day, 15, 5)))
        assertEquals(s, ListeningLog.add(s, ListeningSession("yesterday", 15, 2)))
    }

    @Test fun `stored log is validated and round-trips through a backup`() {
        val raw = RiJson.parseToJsonElement(
            """[{"day":"2026-12-19","minutes":10,"understood":1},
                {"day":"2026-12-20","minutes":20,"understood":3,"note":"news"},
                {"day":"bad","minutes":10,"understood":1},
                {"day":"2026-12-20","minutes":"10","understood":1},
                {"day":"2026-12-20","minutes":10.5,"understood":1},
                {"day":"2026-12-20","minutes":601,"understood":1},
                {"day":"2026-12-20","minutes":10,"understood":9},
                "junk"]""",
        ).jsonArray
        val log = ListeningLog.normalise(raw)
        assertEquals(listOf(ListeningSession("2026-12-19", 10, 1), ListeningSession(day, 20, 3, "news")), log)
        assertEquals(log, ListeningLog.normalise(ListeningLog.json(log)))
        assertEquals(emptyList<ListeningSession>(), ListeningLog.normalise(null))

        val state = WebNormaliser.normalise(parseObject("""{"version":1,"customIslands":[],"customSentences":[],"listening":$raw}"""), Ids.ids).state
        assertEquals(log, state.listening)
        val again = WebNormaliser.normalise(WebNormaliser.toWebJson(state, null), Ids.ids).state
        assertEquals(log, again.listening)
        // Only the newest sessions are kept.
        val many = JsonArray(List(ListeningLog.MAX_SESSIONS + 5) { ListeningLog.json(listOf(ListeningSession(day, 5, 2)))[0] })
        assertEquals(ListeningLog.MAX_SESSIONS, ListeningLog.normalise(many).size)
    }

    @Test fun `trend compares the latest sessions with the ones before`() {
        assertEquals(ListeningTrend(0, 0, null, null), ListeningLog.trend(emptyList(), day))
        val older = List(5) { ListeningSession("2026-11-0${it + 1}", 10, 1) }
        val newer = List(5) { ListeningSession(if (it < 3) "2026-12-1${it + 4}" else "2026-12-${it + 16}", 10, 3) }
        val t = ListeningLog.trend(older + newer, day)
        assertEquals(3.0, t.recent!!, 0.0)
        assertEquals(1.0, t.earlier!!, 0.0)
        // This week is 14 to 20 December.
        assertEquals(5, t.sessionsThisWeek)
        assertEquals(50, t.minutesThisWeek)
        assertNull(ListeningLog.trend(newer, day).earlier)
        assertEquals("Most of it", ListeningLog.label(2.6))
        assertEquals("Almost nothing", ListeningLog.label(-1.0))
    }

    @Test fun `reminder fires at the next chosen local time`() {
        val zone = ZoneId.of("Europe/London")
        fun at(s: String) = LocalDateTime.parse(s).atZone(zone).toInstant().toEpochMilli()
        assertEquals(at("2026-12-20T21:00"), ReminderTime.next(at("2026-12-20T08:00"), zone, 21 * 60))
        // Exactly at the time, or after it, means tomorrow.
        assertEquals(at("2026-12-21T21:00"), ReminderTime.next(at("2026-12-20T21:00"), zone, 21 * 60))
        assertEquals(at("2026-12-21T07:00"), ReminderTime.next(at("2026-12-20T22:30"), zone, 7 * 60))
        assertEquals("12:30", ReminderTime.label(12 * 60 + 30))
        assertTrue(ReminderTime.DEFAULT in ReminderTime.CHOICES)
        assertThrows(IllegalArgumentException::class.java) { ReminderTime.next(0, zone, 24 * 60) }
    }

    @Test fun `reminder skips a time removed by daylight saving`() {
        val zone = ZoneId.of("Europe/London")
        // 29 March 2026: clocks go from 01:00 to 02:00, so 01:30 does not exist and resolves to 02:30.
        val before = LocalDateTime.parse("2026-03-29T00:10").atZone(zone).toInstant().toEpochMilli()
        val next = ReminderTime.next(before, zone, 90)
        assertEquals(LocalDateTime.parse("2026-03-29T02:30").atZone(zone).toInstant().toEpochMilli(), next)
    }
}
