package com.elgansayer.renshuuislands.core.progress

import com.elgansayer.renshuuislands.core.backup.UserState
import com.elgansayer.renshuuislands.core.session.WalkActions
import com.elgansayer.renshuuislands.core.time.Days
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.put
import kotlin.math.floor

/**
 * One timed session of listening to real Japanese made for native speakers, outside the app.
 * [understood] is the learner's own rating, 0 to 4 (see [ListeningLog.LEVELS]).
 */
data class ListeningSession(val day: String, val minutes: Int, val understood: Int, val note: String = "")

/** Average rating of the latest sessions and of the ones before them. */
data class ListeningTrend(val sessionsThisWeek: Int, val minutesThisWeek: Int, val recent: Double?, val earlier: Double?)

/**
 * Native addition (backup field `listening`): the outside-listening log. The learner sets a timer,
 * listens to a native video or podcast, then rates how much they understood, so the change over
 * weeks is visible. Ratings are self-assessments, not a measured comprehension score.
 */
object ListeningLog {
    val LEVELS = listOf("Almost nothing", "A few words", "Some sentences", "Most of it", "Nearly everything")
    val MINUTE_CHOICES = listOf(5, 10, 15, 20, 30)
    const val MAX_SESSIONS = 1000
    const val MAX_MINUTES = 600
    const val NOTE_MAX = 200
    /** Sessions compared in [trend]. */
    const val WINDOW = 5
    private val UNSAFE = Regex("[<>\\u0000-\\u001f\\u007f\\u202a-\\u202e\\u2066-\\u2069]")

    fun cleanNote(note: String): String = note.replace(UNSAFE, " ").trim().take(NOTE_MAX)

    private fun int(e: JsonElement?): Int? =
        (e as? JsonPrimitive)?.takeIf { !it.isString }?.doubleOrNull?.takeIf { it.isFinite() && it == floor(it) }?.toInt()

    /** Validates a stored or imported log: date-shaped days, bounded numbers, safe notes, newest kept. */
    fun normalise(raw: JsonArray?): List<ListeningSession> =
        (raw ?: JsonArray(emptyList())).mapNotNull { e ->
            val o = e as? JsonObject ?: return@mapNotNull null
            val day = (o["day"] as? JsonPrimitive)?.takeIf { it.isString }?.content?.takeIf { Days.isDate(it) } ?: return@mapNotNull null
            val minutes = int(o["minutes"])?.takeIf { it in 1..MAX_MINUTES } ?: return@mapNotNull null
            val understood = int(o["understood"])?.takeIf { it in LEVELS.indices } ?: return@mapNotNull null
            val note = (o["note"] as? JsonPrimitive)?.takeIf { it.isString }?.content?.let(::cleanNote) ?: ""
            ListeningSession(day, minutes, understood, note)
        }.takeLast(MAX_SESSIONS)

    fun json(list: List<ListeningSession>): JsonArray = buildJsonArray {
        list.forEach { s ->
            add(buildJsonObject {
                put("day", s.day); put("minutes", s.minutes); put("understood", s.understood)
                if (s.note.isNotEmpty()) put("note", s.note)
            })
        }
    }

    /** Logs a session and adds its minutes to the day's practice time. */
    fun add(state: UserState, session: ListeningSession): UserState {
        if (!Days.isDate(session.day) || session.minutes !in 1..MAX_MINUTES || session.understood !in LEVELS.indices) return state
        val clean = session.copy(note = cleanNote(session.note))
        val next = state.copy(listening = (state.listening + clean).takeLast(MAX_SESSIONS))
        return WalkActions.addStudyTime(next, session.day, session.minutes * 60.0)
    }

    fun trend(list: List<ListeningSession>, today: String): ListeningTrend {
        val weekStart = if (Days.isDate(today)) Days.add(today, -6) else today
        val week = list.filter { it.day in weekStart..today }
        fun avg(xs: List<ListeningSession>) = xs.takeIf { it.isNotEmpty() }?.map { it.understood }?.average()
        val recent = list.takeLast(WINDOW)
        val earlier = list.dropLast(WINDOW).takeLast(WINDOW)
        return ListeningTrend(week.size, week.sumOf { it.minutes }, avg(recent), avg(earlier))
    }

    /** The nearest rating label for an average. */
    fun label(avg: Double): String = LEVELS[Math.round(avg).toInt().coerceIn(0, LEVELS.lastIndex)]
}
