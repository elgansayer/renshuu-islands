package com.elgansayer.renshuuislands.core.time

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeParseException

/**
 * Local calendar days as `YYYY-MM-DD`, matching the web app's `day()` and progress.js date maths.
 * The zone is read at each event so a walk across midnight or a timezone change uses the new date.
 */
object Days {
    private val SHAPE = Regex("^\\d{4}-\\d\\d-\\d\\d$")

    fun isDate(s: String?): Boolean {
        if (s == null || !SHAPE.matches(s)) return false
        return try { LocalDate.parse(s).toString() == s } catch (_: DateTimeParseException) { false }
    }

    fun add(day: String, days: Int): String = LocalDate.parse(day).plusDays(days.toLong()).toString()

    fun of(epochMs: Long, zone: ZoneId = ZoneId.systemDefault()): String =
        Instant.ofEpochMilli(epochMs).atZone(zone).toLocalDate().toString()

    /** Valid ISO timestamp (`stamp` in progress.js): a date, or YYYY-MM-DDTHH:MM:SS(.fff)?Z. */
    fun stamp(s: String?): String? {
        if (s == null) return null
        if (isDate(s)) return s
        if (!Regex("^\\d{4}-\\d\\d-\\d\\dT\\d\\d:\\d\\d:\\d\\d(\\.\\d{1,3})?Z$").matches(s)) return null
        return try { Instant.parse(s).toString().let { normaliseIso(it) } } catch (_: Exception) { null }
    }

    /** JavaScript toISOString always prints milliseconds. */
    fun normaliseIso(instant: String): String {
        val i = Instant.parse(instant)
        return java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'").withZone(java.time.ZoneOffset.UTC).format(i)
    }

    fun isoNow(epochMs: Long): String = normaliseIso(Instant.ofEpochMilli(epochMs).toString())
}
