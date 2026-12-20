package com.elgansayer.renshuuislands.core.time

import java.time.Instant
import java.time.ZoneId

/** Native: when the daily practice reminder fires next. Times are minutes after local midnight. */
object ReminderTime {
    /** Offered times: morning, lunch, after work and before bed. */
    val CHOICES = listOf(7 * 60, 8 * 60, 12 * 60 + 30, 18 * 60, 20 * 60, 21 * 60, 22 * 60)
    const val DEFAULT = 21 * 60

    fun valid(minuteOfDay: Int): Boolean = minuteOfDay in 0 until 24 * 60

    /** "21:00". */
    fun label(minuteOfDay: Int): String = "%02d:%02d".format(java.util.Locale.ROOT, minuteOfDay / 60, minuteOfDay % 60)

    /**
     * The next moment strictly after [nowMs] at [minuteOfDay] local time in [zone]. A time that a
     * daylight-saving change skips moves forward by the gap, as `ZonedDateTime` resolves it.
     */
    fun next(nowMs: Long, zone: ZoneId, minuteOfDay: Int): Long {
        require(valid(minuteOfDay))
        val now = Instant.ofEpochMilli(nowMs).atZone(zone)
        val today = now.toLocalDate()
        fun at(days: Long) = today.plusDays(days).atTime(minuteOfDay / 60, minuteOfDay % 60).atZone(zone)
        val candidate = at(0)
        return (if (candidate.isAfter(now)) candidate else at(1)).toInstant().toEpochMilli()
    }
}
