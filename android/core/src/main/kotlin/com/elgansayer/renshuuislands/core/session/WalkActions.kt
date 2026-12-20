package com.elgansayer.renshuuislands.core.session

import com.elgansayer.renshuuislands.core.backup.UserState
import com.elgansayer.renshuuislands.core.content.Island
import com.elgansayer.renshuuislands.core.content.Sentence
import com.elgansayer.renshuuislands.core.content.bool
import com.elgansayer.renshuuislands.core.progress.DayActivity
import com.elgansayer.renshuuislands.core.progress.Progress
import com.elgansayer.renshuuislands.core.time.Days
import com.elgansayer.renshuuislands.core.walk.Clip
import com.elgansayer.renshuuislands.core.walk.Lang
import com.elgansayer.renshuuislands.core.walk.Phase
import com.elgansayer.renshuuislands.core.walk.Route
import com.elgansayer.renshuuislands.core.walk.WalkMode
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/** Learner-state changes made by the island player. Ports of app.js `walkPoint`, `walkCredit`, `touch`. */
object WalkActions {

    /** Part stops of a course unit (journey.js `stops`). */
    fun stops(story: Boolean): List<Int> = if (story) listOf(0, 2, 4, 6, 9, 12, 15) else listOf(0, 3, 6, 9, 12, 15)

    /** journey.js `partAt(u, i)`: `max(0, stops.findIndex(n => n > i) - 1)`. */
    fun partAt(story: Boolean, index: Int): Int = maxOf(0, stops(story).indexOfFirst { it > index } - 1)

    fun isStory(island: Island): Boolean = island.raw.bool("story") == true

    /**
     * `walkPoint(at)`: moves the bookmark to [lineId], makes its island active and, for course
     * units, syncs `course.level/unit/line/part/view`. [done] marks the end of the route.
     */
    fun point(s: UserState, route: Route, lineId: String, done: Boolean): UserState {
        val index = route.indexOf(lineId)
        val line = route.lines.getOrNull(index) ?: return s.copy(walk = s.walk.copy(id = lineId, done = done))
        val section = route.sectionFor(line)
        val island = section?.island
        var next = s.copy(walk = s.walk.copy(id = line.id, done = done))
        if (island != null) {
            next = next.copy(activeIslandId = island.id)
            if (island.isCourse && !island.custom) {
                val at = section.lines.indexOfFirst { it.id == line.id }
                val course = LinkedHashMap(next.course)
                course["level"] = JsonPrimitive(island.level)
                course["unit"] = JsonPrimitive(island.id)
                course["line"] = JsonPrimitive(line.id)
                course["part"] = JsonPrimitive(partAt(isStory(island), at))
                course["view"] = JsonPrimitive("lesson")
                next = next.copy(course = JsonObject(course))
            }
        }
        return next
    }

    /**
     * `walkCredit(s, final, kind)` without the bookmark move (the engine moves it separately):
     * passes + 1, a listen on the record, a first listen schedules tomorrow, and a daily-activity touch.
     * Listening never marks a line as known.
     */
    fun credit(s: UserState, lineId: String, mode: WalkMode, day: String): UserState {
        if (!Days.isDate(day)) return s
        val first = s.progress.records[lineId]?.nextReview == null
        var progress = Progress.recordListen(s.progress, lineId, day)
        if (first) progress.records[lineId]?.let { r -> progress = progress.copy(records = progress.records + (lineId to r.copy(nextReview = Days.add(day, 1)))) }
        val passes = s.passes + (lineId to ((s.passes[lineId] ?: 0) + 1))
        val kind = if (mode == WalkMode.SHADOW || mode == WalkMode.REPEAT) "shadow" else "input"
        return touch(s.copy(progress = progress, passes = passes), kind, lineId, day)
    }

    /** app.js `touch(kind, id)`. */
    fun touch(s: UserState, kind: String, id: String, day: String): UserState {
        val row = (s.activity[day] ?: DayActivity()).touch(kind, id)
        return s.copy(activity = s.activity + (day to row))
    }

    /**
     * Native improvement (off by default): extra speaking time after a learner turn for long
     * sentences. Adds 120 ms per Japanese character beyond 12, at most 6 s, to gaps where the
     * learner speaks (Guided answer window, Repeat/Shadow turns, Recall answer). Never shortens.
     */
    fun withSpeakingTime(clips: List<Clip>, line: Sentence): List<Clip> {
        val chars = line.ttsText.count { !it.isWhitespace() }
        val extra = ((chars - 12).coerceAtLeast(0) * 120).coerceAtMost(6_000)
        if (extra == 0) return clips
        return clips.map { c ->
            val learnerTurn = c.gapMs > 0 && (
                (c.phase == Phase.PROMPT && c.label == "Say it in Japanese") || (c.lang == Lang.JA && c.label == "Your turn")
            )
            if (learnerTurn) c.copy(gapMs = c.gapMs + extra) else c
        }
    }
}
