package com.elgansayer.renshuuislands.core.progress

import com.elgansayer.renshuuislands.core.time.Days
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/** Port of a `RIProgress` record (web/src/progress.js). Field names match the backup format. */
data class ProgressRecord(
    val manualKnown: Boolean = false,
    val legacyKnown: Boolean = false,
    val listenDays: List<String> = emptyList(),
    val difficulty: String = "just-right",
    val parked: Boolean = false,
    val attempts: Long = 0,
    val correct: Long = 0,
    val listens: Long = 0,
    val lastSeen: String? = null,
    val nextReview: String? = null,
    val speakingDays: List<String> = emptyList(),
    /** Native only: milliseconds from the English prompt to the reveal on the last unaided recall. */
    val recallMs: Long? = null,
    /** Native only: days with an unaided Easy recall within [Progress.QUICK_MS]. A miss clears them. */
    val quickDays: List<String> = emptyList(),
) {
    val isDefault: Boolean get() = this == DEFAULT

    /** Compact form: only truthy fields, difficulty only when not just-right (progress.js compact). */
    fun compactJson(): JsonObject = buildJsonObject {
        if (manualKnown) put("manualKnown", true)
        if (legacyKnown) put("legacyKnown", true)
        if (listenDays.isNotEmpty()) put("listenDays", JsonArray(listenDays.map(::JsonPrimitive)))
        if (difficulty != "just-right") put("difficulty", difficulty)
        if (parked) put("parked", true)
        if (attempts > 0) put("attempts", attempts)
        if (correct > 0) put("correct", correct)
        if (listens > 0) put("listens", listens)
        lastSeen?.let { put("lastSeen", it) }
        nextReview?.let { put("nextReview", it) }
        if (speakingDays.isNotEmpty()) put("speakingDays", JsonArray(speakingDays.map(::JsonPrimitive)))
        recallMs?.let { put("recallMs", it) }
        if (quickDays.isNotEmpty()) put("quickDays", JsonArray(quickDays.map(::JsonPrimitive)))
    }

    companion object { val DEFAULT = ProgressRecord() }
}

enum class KnownReason { CHECKED, MARKED, PREVIOUS, LEARNING, NEW }

data class Status(val known: Boolean, val reason: KnownReason, val label: String, val detail: String = "")

data class Overview(
    val today: Int,
    val goal: Int,
    val known: Int,
    val checkedKnown: Int,
    val parked: Int,
    val total: Int,
    val activeDays: Int,
    val last7: List<Pair<String, Int>>,
    val attempts: Long,
    val correct: Long,
    val listens: Long,
    /** Lines said at once (unaided Easy recall within three seconds) on two separate days. */
    val automatic: Int = 0,
    /** Practice time recorded today, in whole minutes. */
    val minutesToday: Int = 0,
)

/** Progress state: records keyed by sentence ID plus preserved web metadata. */
data class ProgressState(
    val records: Map<String, ProgressRecord> = emptyMap(),
    val sessions: JsonArray = JsonArray(emptyList()),
    val lastBackupAt: String? = null,
    val resume: JsonObject? = null,
) {
    fun record(id: String): ProgressRecord = records[id] ?: ProgressRecord.DEFAULT
}

/** Pure grading and scheduling rules ported from progress.js. Every update is copy-on-write. */
object Progress {
    const val MAX_COUNT = 1_000_000_000L
    private const val MAX_DAYS = 3660
    private val ID = Regex("^[-a-zA-Z0-9_]{1,160}$")
    private val FORBIDDEN = setOf("__proto__", "prototype", "constructor")

    fun validId(id: String?): Boolean = id != null && ID.matches(id) && id !in FORBIDDEN

    /** progress.js `status(progress, id)`: label as on the website; the website's reason is [Status.detail]. */
    fun status(r: ProgressRecord): Status = when {
        r.listenDays.size >= 2 -> Status(true, KnownReason.CHECKED, "Known · checked",
            "Understood in listening checks without a kana hint on at least two separate days. This checks comprehension, not speaking or pronunciation.")
        r.manualKnown -> Status(true, KnownReason.MARKED, "Known · you marked",
            if (r.parked) "You marked this as easy and parked it. It stays available for listening, but is not independently checked."
            else "You marked this as understood. This is your own assessment, not an independently checked result.")
        r.legacyKnown -> Status(true, KnownReason.PREVIOUS, "Known · previous progress",
            "Kept from your previous comprehension score. It has not yet met the new listening-check rule.")
        r.attempts > 0 || r.listens > 0 || r.lastSeen != null || r.listenDays.isNotEmpty() || r.speakingDays.isNotEmpty() || r.quickDays.isNotEmpty() || r.difficulty == "hard" ->
            Status(false, KnownReason.LEARNING, "Learning",
                if (r.listenDays.size == 1) "One day of listening success without a kana hint. Check again on another day, or mark it known yourself."
                else "Practice is recorded. Listening, reading, sentence building, and speaking are different kinds of evidence.")
        else -> Status(false, KnownReason.NEW, "New", "No practice is recorded for this sentence yet.")
    }

    private fun addDay(days: List<String>, day: String): List<String> = (days + day).distinct().sorted().takeLast(MAX_DAYS)
    private fun later(a: String?, b: String): String = if (a == null || b > a) b else a

    fun recordCheck(p: ProgressState, id: String, correct: Boolean?, day: String, mode: String?, hinted: Boolean?): ProgressState {
        if (!validId(id) || !Days.isDate(day) || correct == null) return p
        val r = p.record(id)
        val attempts = (r.attempts + 1).coerceAtMost(MAX_COUNT)
        var next = r.copy(
            attempts = attempts,
            correct = if (correct) minOf(attempts, r.correct + 1) else r.correct,
            lastSeen = later(r.lastSeen, day),
        )
        val unaided = hinted == false
        if (mode == "listening" && unaided) {
            next = if (correct) next.copy(listenDays = addDay(next.listenDays, day)) else next.copy(listenDays = emptyList(), legacyKnown = false)
        }
        if (mode == "recall" && unaided) {
            next = next.copy(speakingDays = if (correct) addDay(next.speakingDays, day) else emptyList())
        }
        next = next.copy(nextReview = if (correct) Days.add(day, if (status(next).known) 7 else 1) else day)
        return p.copy(records = p.records + (id to next))
    }

    /** The answer time that counts as saying a line at once, without hesitation. */
    const val QUICK_MS = 3000L
    private const val MAX_RECALL_MS = 600_000L

    /**
     * Native addition: the time an unaided recall took. A miss clears the quick days; an Easy
     * answer within [QUICK_MS] adds today. Hinted answers and unknown times change nothing else.
     */
    fun recordRecallTime(p: ProgressState, id: String, missed: Boolean, easy: Boolean, hinted: Boolean, elapsedMs: Long?, day: String): ProgressState {
        if (!validId(id) || !Days.isDate(day)) return p
        val r = p.record(id)
        val next = when {
            missed -> r.copy(quickDays = emptyList())
            hinted || elapsedMs == null || elapsedMs < 0 -> return p
            else -> {
                val ms = elapsedMs.coerceAtMost(MAX_RECALL_MS)
                r.copy(recallMs = ms, quickDays = if (easy && ms <= QUICK_MS) addDay(r.quickDays, day) else r.quickDays)
            }
        }
        return if (next == r) p else p.copy(records = p.records + (id to next))
    }

    /** Said at once on at least two separate days. */
    fun automatic(r: ProgressRecord): Boolean = r.quickDays.size >= 2

    fun recordListen(p: ProgressState, id: String, day: String): ProgressState {
        if (!validId(id) || !Days.isDate(day)) return p
        val r = p.record(id)
        val next = r.copy(
            listens = (r.listens + 1).coerceAtMost(MAX_COUNT),
            lastSeen = later(r.lastSeen, day),
            nextReview = r.nextReview ?: day,
        )
        return p.copy(records = p.records + (id to next))
    }

    fun mark(p: ProgressState, id: String, action: String, day: String?): ProgressState {
        if (!validId(id)) return p
        val r = p.record(id)
        if (action == "restore") return p.copy(records = p.records + (id to r.copy(parked = false)))
        if (day == null || !Days.isDate(day)) return p
        val seen = r.copy(lastSeen = later(r.lastSeen, day))
        val next = when (action) {
            "known", "easy" -> seen.copy(
                manualKnown = true, legacyKnown = false, nextReview = Days.add(day, 7),
                difficulty = if (action == "easy") "easy" else seen.difficulty,
                parked = if (action == "easy") true else seen.parked,
            )
            "hard", "learning" -> seen.copy(
                manualKnown = false, legacyKnown = false, listenDays = emptyList(),
                difficulty = if (action == "hard") "hard" else "just-right", parked = false, nextReview = day,
            )
            else -> return p
        }
        return p.copy(records = p.records + (id to next))
    }

    fun due(p: ProgressState, id: String, day: String): Boolean {
        if (!validId(id) || !Days.isDate(day)) return false
        val r = p.record(id)
        if (r.parked) return false
        return r.nextReview?.let { it <= day } ?: !status(r).known
    }

    /** Stable priority: unparked, due, hard, unknown, oldest lastSeen, original order. */
    fun rank(p: ProgressState, ids: List<String>, day: String): List<String> = ids.withIndex().sortedWith(
        compareBy<IndexedValue<String>>(
            { if (p.record(it.value).parked) 1 else 0 },
            { if (due(p, it.value, day)) 0 else 1 },
            { if (p.record(it.value).difficulty == "hard") 0 else 1 },
            { if (status(p.record(it.value)).known) 1 else 0 },
            { p.record(it.value).lastSeen ?: "" },
            { it.index },
        ),
    ).map { it.value }

    fun overview(p: ProgressState, activity: Map<String, DayActivity>, validIds: Set<String>, day: String, goal: Int): Overview {
        val ids = validIds
        var known = 0; var checked = 0; var parked = 0; var attempts = 0L; var correct = 0L; var listens = 0L; var automatic = 0
        for (id in ids) {
            val r = p.records[id] ?: continue
            val s = status(r)
            if (s.known) known++
            if (s.reason == KnownReason.CHECKED) checked++
            if (r.parked) parked++
            if (automatic(r)) automatic++
            attempts += r.attempts; correct += r.correct; listens += r.listens
        }
        val today = activity[day]?.ids?.filter { it in ids }?.toSet()?.size ?: 0
        val last7 = if (Days.isDate(day)) (6 downTo 0).map { back ->
            val d = Days.add(day, -back)
            d to (activity[d]?.ids?.filter { it in ids }?.toSet()?.size ?: 0)
        } else emptyList()
        val active = activity.count { (d, a) -> Days.isDate(d) && d <= day && (a.total() > 0 || a.seconds > 0) }
        val minutes = ((activity[day]?.seconds ?: 0.0) / 60).toInt()
        return Overview(today, goal.coerceIn(1, 100), known, checked, parked, ids.size, active, last7, attempts, correct, listens, automatic, minutes)
    }
}

/** One day of activity (`S.activity[day]`). Counts are kept as numbers like the web app. */
data class DayActivity(
    val shadow: Double = 0.0,
    val recall: Double = 0.0,
    val practice: Double = 0.0,
    val input: Double = 0.0,
    val ids: List<String> = emptyList(),
    /** Native only: seconds of practice (player, study screens, logged outside listening). */
    val seconds: Double = 0.0,
) {
    fun total(): Double = shadow + recall + practice + input

    /** Adds practice time, capped at one day. */
    fun addSeconds(n: Double): DayActivity = if (n <= 0 || n.isNaN()) this else copy(seconds = minOf(MAX_SECONDS, seconds + n))
    fun touch(kind: String, id: String): DayActivity {
        val next = when (kind) {
            "shadow" -> copy(shadow = shadow + 1)
            "recall" -> copy(recall = recall + 1)
            "practice" -> copy(practice = practice + 1)
            else -> copy(input = input + 1)
        }
        return if (id in ids) next else next.copy(ids = ids + id)
    }

    companion object { const val MAX_SECONDS = 86_400.0 }
}
