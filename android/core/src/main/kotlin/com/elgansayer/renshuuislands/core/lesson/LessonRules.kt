package com.elgansayer.renshuuislands.core.lesson

import com.elgansayer.renshuuislands.core.backup.UserState
import com.elgansayer.renshuuislands.core.backup.WebNormaliser
import com.elgansayer.renshuuislands.core.content.Sentence
import com.elgansayer.renshuuislands.core.progress.Progress
import com.elgansayer.renshuuislands.core.session.WalkActions
import com.elgansayer.renshuuislands.core.time.Days
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.doubleOrNull

/** Listening stage of the island Study tab (app.js:467 `stagePicker`, `settings.listeningStage`). */
enum class Stage(val value: Int, val label: String) {
    STUDY(1, "Study"), LISTEN(2, "Listen"), KNOWN(3, "Known only");

    companion object {
        fun of(value: Int): Stage = entries.firstOrNull { it.value == value } ?: STUDY
    }
}

/**
 * Pure ports of the island page rules in web/src/app.js: which lines a tab drills (`studyDeck`,
 * `currentDeck`), the three deck settings (`deckFocus`, `sessionSize`, `spacing`), the Study-tab
 * actions (`stage`, `next`, `prev`, `jump`, `understood`, `difficulty`) and the `shadowLoop`
 * advance rule. No Android types; the UI applies the returned state with `AppModel.update`.
 */
object LessonRules {
    val DECK_FOCUS = listOf("learning" to "Keep learning", "review" to "Due for review", "all" to "All, including parked")
    val SESSION_SIZE = listOf("2" to "2 sentences", "5" to "Up to 5", "all" to "Whole island")
    val LEVELS = listOf("all" to "All levels", "N5" to "N5", "N4" to "N4", "N3" to "N3", "N2" to "N2")

    // ---- Settings (app.js:10 defaults, normalised by WebNormaliser) ----

    fun deckFocus(s: UserState): String = s.settingString("deckFocus").takeIf { v -> DECK_FOCUS.any { it.first == v } } ?: "learning"
    fun sessionSize(s: UserState): String = s.settingString("sessionSize").takeIf { v -> SESSION_SIZE.any { it.first == v } } ?: "2"
    fun levelFilter(s: UserState): String = s.settingString("levelFilter").ifEmpty { "all" }

    /** Default true (app.js:10); `UserState.settingBool` would default a missing value to false. */
    fun spacing(s: UserState): Boolean = s.setting("spacing")?.takeIf { !it.isString }?.booleanOrNull ?: true

    fun listeningStage(s: UserState): Int = (s.setting("listeningStage")?.takeIf { !it.isString }?.doubleOrNull ?: 1.0).toInt().coerceIn(1, 3)

    /** `Number(sessionSize)`, or null for `'all'`. */
    fun sessionLimit(s: UserState): Int? = sessionSize(s).toIntOrNull()

    /** Writes one setting in the web's JSON shape (booleans, integers, strings). */
    fun withSetting(s: UserState, key: String, value: Any): UserState {
        val v = when (value) {
            is Boolean -> JsonPrimitive(value)
            is Int -> JsonPrimitive(value)
            is Number -> WebNormaliser.num(value.toDouble())
            else -> JsonPrimitive(value.toString())
        }
        return s.copy(settings = JsonObject(s.settings + (key to v)))
    }

    /**
     * Changing `deckFocus`, `levelFilter` or `sessionSize` (app.js:823-828). The web also stops
     * playback and resets the Study index, the recall queue and the practice round; the UI does that.
     */
    fun withDeckSetting(s: UserState, key: String, value: String): UserState {
        require(key in setOf("deckFocus", "levelFilter", "sessionSize")) { "not a deck setting: $key" }
        return withSetting(s, key, value)
    }

    // ---- Decks ----

    fun known(s: UserState, id: String): Boolean = Progress.status(s.progress.record(id)).known

    /**
     * app.js:41 `studyDeck`: retired islands and parked lines are left out unless the sentence set
     * is "all"; the level filter applies; "review" keeps only lines due today.
     */
    fun studyDeck(s: UserState, deck: List<Sentence>, day: String): List<Sentence> {
        val focus = deckFocus(s)
        val level = levelFilter(s)
        val retired = s.retired
        return deck.filter { l ->
            (focus == "all" || l.islandId !in retired) &&
                (level == "all" || l.level == level) &&
                (focus == "all" || s.progress.records[l.id]?.parked != true) &&
                (focus != "review" || Progress.due(s.progress, l.id, day))
        }
    }

    /** app.js:42 `currentDeck` on the Study tab: Known only lists every known line of the island. */
    fun currentDeck(s: UserState, deck: List<Sentence>, stage: Int, day: String): List<Sentence> =
        if (stage == Stage.KNOWN.value) deck.filter { known(s, it.id) } else studyDeck(s, deck, day)

    /** app.js:43 `current()`: the index clamped into the deck. */
    fun clamp(index: Int, size: Int): Int = minOf(index, maxOf(0, size - 1)).coerceAtLeast(0)

    /** app.js:461 `nav(delta)`: wraps around the deck. */
    fun nav(index: Int, delta: Int, size: Int): Int = Math.floorMod(index + delta + size, maxOf(1, size))

    /** app.js:537 `recallDeck`: shuffled study deck, cut to the session size. */
    fun recallQueue(studyDeck: List<Sentence>, s: UserState, random: kotlin.random.Random): List<String> {
        val ids = studyDeck.map { it.id }.shuffled(random)
        return sessionLimit(s)?.let { ids.take(it) } ?: ids
    }

    // ---- Study-tab actions ----

    /** app.js:723 `stage`: the chosen stage is saved as `settings.listeningStage`. */
    fun setStage(s: UserState, stage: Int): UserState = withSetting(s, "listeningStage", stage.coerceIn(1, 3))

    /** app.js:729 `understood`: comprehension at least 2 and a manual known mark. */
    fun understood(s: UserState, id: String, day: String): UserState =
        s.copy(
            comprehension = s.comprehension + (id to maxOf(2, s.comprehension[id] ?: 0)),
            progress = Progress.mark(s.progress, id, "known", day),
        )

    const val UNDERSTOOD_TOAST = "Saved as known · you marked. It is available in Known only."

    data class Difficulty(val state: UserState, val toast: String, val needsSupport: Boolean)

    /**
     * app.js:700-707 `difficulty`: mark the record, adjust comprehension (easy/known: at least 2;
     * hard/learning: at most 1). "hard" also returns the learner to the Study stage with English
     * shown ([needsSupport]); the stage is saved. Unknown values change nothing.
     */
    fun difficulty(s: UserState, id: String, value: String, day: String): Difficulty? {
        if (value !in setOf("easy", "known", "hard", "learning", "restore")) return null
        var next = s.copy(progress = Progress.mark(s.progress, id, value, day))
        val c = next.comprehension[id] ?: 0
        if (value == "easy" || value == "known") next = next.copy(comprehension = next.comprehension + (id to maxOf(2, c)))
        if (value == "hard" || value == "learning") next = next.copy(comprehension = next.comprehension + (id to minOf(1, c)))
        if (value == "hard") next = setStage(next, Stage.STUDY.value)
        val toast = when (value) {
            "easy" -> "Parked as known · you marked. It stays in All and Known only."
            "hard" -> "Marked for support. English and word help are ready."
            "learning" -> "Marked as learning. Your listens and practice history are kept."
            else -> "Back in your learning sessions."
        }
        return Difficulty(next, toast, value == "hard")
    }

    data class Jump(val state: UserState, val stage: Int, val index: Int)

    /**
     * app.js:726 `jump`: show every line (sentence set and level become "all"), then open [id] in
     * the Study tab. Coming from another tab, or when the line is not in the current deck, the
     * stage returns to Study (not saved, as in the web).
     */
    fun jump(s: UserState, deck: List<Sentence>, id: String, fromStudyTab: Boolean, stage: Int, day: String): Jump {
        val next = withSetting(withSetting(s, "deckFocus", "all"), "levelFilter", "all")
        var st = stage
        var at = currentDeck(next, deck, st, day).indexOfFirst { it.id == id }
        if (!fromStudyTab) { st = Stage.STUDY.value; at = deck.indexOfFirst { it.id == id } }
        if (at < 0) { st = Stage.STUDY.value; at = deck.indexOfFirst { it.id == id } }
        return Jump(next, st, maxOf(0, at))
    }

    /** app.js:72 `setIsland`: a level filter that matches no line of the island becomes "all". */
    fun levelFilterOnOpen(s: UserState, lines: List<Sentence>): UserState {
        val level = levelFilter(s)
        return if (lines.none { it.level == level }) withSetting(s, "levelFilter", "all") else s
    }

    /** app.js:722 `choose-island` from the islands hub: Study tab, "Keep learning", stage 1. */
    fun chooseIsland(s: UserState, islandId: String, lines: List<Sentence>): UserState {
        val next = setStage(withSetting(s.copy(tab = "shadow", activeIslandId = islandId), "deckFocus", "learning"), Stage.STUDY.value)
        return levelFilterOnOpen(next, lines)
    }

    // ---- Shadow loop (app.js:536 `shadowLoop`) ----

    fun reps(s: UserState): Int = if (s.settingBool("inputOnly")) 1 else s.settingNumber("shadowReps").toInt().coerceAtLeast(1)
    fun gapMs(s: UserState): Int = if (s.settingBool("inputOnly")) 700 else s.settingNumber("shadowGap").toInt().coerceAtLeast(0)
    fun gapLabel(s: UserState): String = if (s.settingBool("inputOnly")) "Next listen" else "Your turn"
    fun repLabel(s: UserState, n: Int): String = if (s.settingBool("inputOnly")) "Follow the meaning" else "Listen ${n + 1} of ${reps(s)}"

    /** `touch` kind for a completed listen in the Study loop. */
    fun touchKind(s: UserState): String = if (s.settingBool("inputOnly")) "input" else "shadow"

    /** Transport label (app.js `updateTransport`). */
    fun playLabel(s: UserState, running: Boolean): String = when {
        running -> "Pause practice"
        s.settingBool("inputOnly") -> "Start listening"
        s.settingNumber("shadowGap") == 0.0 -> "Shadow with the voice"
        else -> "Listen & repeat"
    }

    /** Sentence overline per stage (app.js:535). */
    fun overline(s: UserState, stage: Int): String = when (stage) {
        Stage.STUDY.value -> if (s.settingBool("inputOnly")) "Follow the meaning · speaking is optional" else "Listen, then say it with me"
        Stage.LISTEN.value -> "Let the Japanese come first"
        else -> "Familiar words, natural rhythm"
    }

    /** English is shown in Study, or after "Reveal English" in the other stages (app.js:535). */
    fun showEnglish(stage: Int, peek: Boolean): Boolean = stage == Stage.STUDY.value || peek

    /**
     * A completed Japanese listen (app.js:536): passes + 1, a listen on the record (never a known
     * mark) and a daily-activity touch of [kind]. English or interrupted audio must not call this.
     */
    fun heard(s: UserState, id: String, kind: String, day: String): UserState {
        if (!Days.isDate(day)) return s
        val p = Progress.recordListen(s.progress, id, day)
        return WalkActions.touch(s.copy(progress = p, passes = s.passes + (id to ((s.passes[id] ?: 0) + 1))), kind, id, day)
    }

    /**
     * app.js:88-95 `listenCourse` (a course lesson's "Japanese" button): like [heard] with an input
     * touch, but a line's first listen schedules its review for tomorrow.
     */
    fun heardCourse(s: UserState, id: String, day: String): UserState {
        if (!Days.isDate(day)) return s
        val first = s.progress.records[id]?.nextReview == null
        val next = heard(s, id, "input", day)
        if (!first) return next
        val r = next.progress.records[id] ?: return next
        return next.copy(progress = next.progress.copy(records = next.progress.records + (id to r.copy(nextReview = Days.add(day, 1)))))
    }

    data class Advance(val index: Int, val stop: Boolean, val toast: String?)

    /**
     * After every repeat of the line at [index] completed (app.js:536): stop after the session
     * size (moving on one line), stop at the island end unless Known only loops, else next line.
     */
    fun afterSentence(index: Int, size: Int, completed: Int, sessionSize: String, stage: Int): Advance {
        val limit = sessionSize.toIntOrNull()
        if (limit != null && completed >= limit) {
            return Advance(if (size > 0) (index + 1) % size else 0, true, "$completed sentences listened to. Your progress is saved.")
        }
        if (index >= size - 1) {
            return if (stage != Stage.KNOWN.value) Advance(index, true, "Island complete. A little more natural each time.") else Advance(0, false, null)
        }
        return Advance(index + 1, false, null)
    }

    // ---- Display ----

    /** app.js:44 `kana(s)` with the learner's word spacing. */
    fun kana(line: Sentence, spacing: Boolean): String = line.kana(spacing)

    /** app.js:45 `kanaMarkup`: spaced text keeps single spaces between words, else none. */
    fun kanaText(text: String, spacing: Boolean): String =
        if (spacing) text.trim().split(Regex("\\s+")).joinToString(" ") else text.replace(Regex("\\s+"), "")

    /** Web `progress.js` reasons shown under "Does this sentence fit?". */
    fun statusReason(s: UserState, id: String): String =
        com.elgansayer.renshuuislands.core.progress.Progress.status(s.progress.record(id)).detail
}
