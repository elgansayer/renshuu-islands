package com.elgansayer.shimasanpo.core.exams

import com.elgansayer.shimasanpo.core.time.Days
import com.elgansayer.shimasanpo.core.walk.Lang
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlin.random.Random

/**
 * Port of web/src/exam.js (state rules only; rendering lives in the app). Every transition is pure:
 * it takes an [ExamsState] and returns the next one, or the SAME instance when the web app would
 * ignore the action, so callers can skip a save. Time is wall-clock epoch ms passed in by the caller.
 */
class ExamCentre(val bank: PaperBank) {

    data class Score(val yes: Int, val n: Int) {
        /** exam.js: null when the run has no item of that kind. */
        val ratio: Double? get() = if (n > 0) yes.toDouble() / n else null
    }

    // ---- Reading stored state (exam.js `sanitise`) ----------------------------------------

    /**
     * Rebuilds the state from stored JSON (already shaped by WebNormaliser). Invalid runs are
     * dropped, a missing or broken option order is rebuilt deterministically from the stored run
     * (so a resume always shows the same order), and a running section's deadline is capped at a
     * full section from [nowMs] (exam.js uses `now` when the deadline is missing).
     */
    fun load(json: JsonObject?, nowMs: Long, today: String): ExamsState {
        val level = J.str(json?.get("level"))?.takeIf { it in LEVELS } ?: "N5"
        val active = (json?.get("active") as? JsonObject)?.let { run(it, false, nowMs, today) }
        val history = ((json?.get("history") as? JsonArray) ?: JsonArray(emptyList())).take(MAX_HISTORY)
            .mapNotNull { (it as? JsonObject)?.let { o -> run(o, true, nowMs, today) } }
        return ExamsState(level, history, active)
    }

    private fun run(s: JsonObject, done: Boolean, nowMs: Long, today: String): ExamRun? {
        val level = J.str(s["level"])?.takeIf { it in LEVELS } ?: return null
        val form = J.int(s["form"], 5) ?: return null
        val mode = J.str(s["mode"])?.takeIf { it in MODES } ?: return null
        val items = bank.paper(level, form)
        val ids = J.clean(s["ids"], items.size)
        if (ids.isEmpty()) return null
        val at = J.int(s["at"], ids.size) ?: return null
        val rawAnswers = s["answers"] as? JsonArray ?: return null
        if (mode == TIMED && (ids.size != items.size || ids.withIndex().any { (i, x) -> x != i })) return null
        val date = J.str(s["date"])?.takeIf { Days.isDate(it) } ?: today
        val answers = ids.indices.map { i -> J.int(rawAnswers.getOrNull(i), items[ids[i]].options.size) ?: -1 }
        val storedOrder = s["order"] as? JsonArray
        val order = if (done) null else ids.indices.map { i ->
            val len = items[ids[i]].options.size
            J.clean(storedOrder?.getOrNull(i), len).takeIf { it.size == len } ?: seededOrder(len, level, form, mode, date, ids, i)
        }
        var r = ExamRun(
            mode = mode, form = form, level = level, ids = ids, at = at,
            flag = J.clean(s["flag"], ids.size), date = date,
            played = J.clean(s["played"], ids.size), revealed = J.clean(s["revealed"], ids.size),
            pause = J.bool(s["pause"]), answers = answers, order = order,
        )
        if (!done && r.timed && !r.pause) {
            val max = nowMs + minutes(r.level, currentSection(r)) * MINUTE
            r = r.copy(until = J.num(s["until"])?.let { minOf(max, it.toLong()) } ?: nowMs)
        }
        if (!done && !r.timed) r = r.copy(pause = false)
        return r
    }

    // ---- Queries ---------------------------------------------------------------------------

    fun paper(run: ExamRun) = bank.paper(run.level, run.form)
    fun item(run: ExamRun, i: Int = run.at): ExamItem = paper(run)[run.ids[i]]

    /** exam.js `section`: untimed runs are one section; N2 has two, other levels three. */
    fun section(run: ExamRun, kind: String): Int = when {
        !run.timed -> 0
        kind == "Listening" -> times(run.level).size - 1
        run.level == "N2" || kind == "Vocabulary" -> 0
        else -> 1
    }

    fun currentSection(run: ExamRun): Int = section(run, item(run).kind)

    /** Positions of the questions in the current section. */
    fun bounds(run: ExamRun): List<Int> {
        val cur = currentSection(run)
        return run.ids.indices.filter { section(run, item(run, it).kind) == cur }
    }

    fun score(run: ExamRun, kind: String? = null): Score {
        val idx = run.ids.indices.filter { kind == null || item(run, it).kind == kind }
        return Score(idx.count { run.answers[it] == 0 }, idx.size)
    }

    /** The lowest-scoring skill that appears in the run (ties keep skill order, as JS sort is stable). */
    fun weakest(run: ExamRun): String? = SKILLS.filter { score(run, it).n > 0 }.sortedBy { score(run, it).ratio }.firstOrNull()

    /** Seconds shown on the clock: ceil of what is left, never negative. */
    fun remainingSeconds(run: ExamRun, nowMs: Long): Long {
        val ms = (run.until ?: nowMs) - nowMs
        return if (ms <= 0) 0 else (ms + 999) / 1000
    }

    fun isExpired(run: ExamRun?, nowMs: Long): Boolean =
        run != null && run.timed && !run.pause && (run.until == null || run.until <= nowMs)

    /** Whether the Listen button may start a play: never on a break, once per item in a timed mock. */
    fun canListen(run: ExamRun): Boolean = !run.pause && item(run).listening && !(run.timed && run.at in run.played)

    /** Answer buttons are open: untimed answers are final; listening waits for a completed play or the script. */
    fun canAnswer(run: ExamRun): Boolean {
        val i = run.at
        if (run.pause) return false
        if (!run.timed && run.answers[i] >= 0) return false
        return !item(run).listening || i in run.played || i in run.revealed
    }

    /** The diagnostic's suggestion (exam.js `results`). Practice bands only: never a pass prediction. */
    fun diagnosticAdvice(run: ExamRun): String? {
        if (run.mode != DIAGNOSTIC) return null
        val s = score(run)
        val n = LEVELS.indexOf(run.level)
        val ratio = s.yes.toDouble() / s.n
        val text = when {
            ratio >= .84 && SKILLS.all { (score(run, it).ratio ?: -1.0) >= .5 } -> "Your answers suggest trying ${LEVELS.getOrNull(n + 1) ?: "a full N2 mock"}."
            ratio < .5 -> "Start with ${LEVELS.getOrNull(n - 1) ?: "N5"} foundations, then try this level again."
            else -> "Stay with ${run.level} and practise your weakest skill first."
        }
        return "$text This short sample only suggests a starting point."
    }

    // ---- Transitions -----------------------------------------------------------------------

    /** exam.js `elapsed`: closes a running section whose deadline has passed. */
    fun expire(state: ExamsState, nowMs: Long, today: String): ExamsState =
        if (isExpired(state.active, nowMs)) advanceSection(state, today) else state

    fun setLevel(state: ExamsState, level: String) = if (level in LEVELS && level != state.level) state.copy(level = level) else state

    fun discard(state: ExamsState) = if (state.active == null) state else state.copy(active = null)

    fun practice(state: ExamsState, form: Int, nowMs: Long, today: String, random: Random) =
        if (state.active != null || form !in 0 until 5) state else pick(state, state.level, form, PRACTICE, null, nowMs, today, random)

    fun timed(state: ExamsState, form: Int, nowMs: Long, today: String, random: Random) =
        if (state.active != null || form !in 0 until 5) state else pick(state, state.level, form, TIMED, null, nowMs, today, random)

    /** "Practise one skill": that skill's questions from Paper 1, untimed. */
    fun drill(state: ExamsState, skill: String, nowMs: Long, today: String, random: Random) =
        if (state.active != null || skill !in SKILLS) state else pick(state, state.level, 0, PRACTICE, listOf(skill), nowMs, today, random)

    /** Quick diagnostic: rotates through the five forms. */
    fun diagnostic(state: ExamsState, nowMs: Long, today: String, random: Random): ExamsState {
        if (state.active != null) return state
        val form = state.history.count { it.level == state.level && it.mode == DIAGNOSTIC } % 5
        return pick(state, state.level, form, DIAGNOSTIC, null, nowMs, today, random)
    }

    /** "Retry N missed": a review run of the questions not answered correctly. */
    fun retry(state: ExamsState, historyIndex: Int, nowMs: Long, today: String, random: Random): ExamsState {
        val h = state.history.getOrNull(historyIndex) ?: return state
        if (state.active != null) return state
        val missed = h.ids.filterIndexed { i, _ -> h.answers[i] != 0 }
        return pick(state, h.level, h.form, REVIEW, missed, nowMs, today, random)
    }

    /** exam.js `pick`. [filter] is a skill list for drills or the question ids for a review. */
    @Suppress("UNCHECKED_CAST")
    private fun pick(state: ExamsState, level: String, form: Int, mode: String, filter: List<Any>?, nowMs: Long, today: String, random: Random): ExamsState {
        val items = bank.paper(level, form)
        var ids = items.indices.toList()
        when {
            mode == DIAGNOSTIC -> {
                // Sample every domain. Rotate away from seen material and weight the weakest skill.
                val old = state.history.filter { it.level == level && it.mode == DIAGNOSTIC }
                val weak = old.firstOrNull()?.let(::weakest)
                val seen = old.filter { it.form == form }.flatMap { it.ids }.toSet()
                ids = SKILLS.flatMap { k ->
                    val take = if (k == weak) 5 else if (weak != null) (if (k == "Grammar") 3 else 2) else 3
                    ids.filter { items[it].kind == k }.shuffled(random).sortedBy { if (it in seen) 1 else 0 }.take(take)
                }
            }
            mode == REVIEW -> ids = (filter as List<Int>?).orEmpty()
            filter != null -> ids = ids.filter { items[it].kind in filter }
        }
        if (ids.isEmpty()) return state
        val run = ExamRun(
            mode = mode, form = form, level = level, ids = ids, at = 0, flag = emptyList(), date = today,
            played = emptyList(), revealed = emptyList(), pause = false, answers = ids.map { -1 },
            order = ids.map { shuffledOrder(items[it].options.size, random) },
            until = if (mode == TIMED) nowMs + minutes(level, 0) * MINUTE else null,
        )
        return state.copy(active = run)
    }

    private inline fun current(state: ExamsState, f: (ExamRun) -> ExamRun?): ExamsState {
        val r = state.active ?: return state
        if (r.pause) return state
        val next = f(r) ?: return state
        return if (next == r) state else state.copy(active = next)
    }

    /** Move within the current section only. */
    fun go(state: ExamsState, i: Int) = current(state) { r -> if (i in bounds(r)) r.copy(at = i) else null }

    /** [option] is the ORIGINAL option index (0 is correct), as in the web app. */
    fun answer(state: ExamsState, option: Int) = current(state) { r ->
        val q = item(r)
        if (option !in q.options.indices || !canAnswer(r)) null
        else r.copy(answers = r.answers.toMutableList().also { it[r.at] = option })
    }

    fun flag(state: ExamsState) = current(state) { r -> r.copy(flag = if (r.at in r.flag) r.flag - r.at else r.flag + r.at) }

    /** "Show script" for an untimed listening item; counts as help. */
    fun reveal(state: ExamsState) = current(state) { r ->
        if (r.timed || !item(r).listening) null else if (r.at in r.revealed) null else r.copy(revealed = r.revealed + r.at)
    }

    /** A listening play for question [i] finished. Only a completed play while still on it counts. */
    fun markPlayed(state: ExamsState, i: Int) = current(state) { r ->
        if (r.at != i || i in r.played || !item(r).listening) null else r.copy(played = r.played + i)
    }

    /** Untimed "Read aloud" / "Hear options" finished before answering: the answer counts as with help. */
    fun markHelped(state: ExamsState, i: Int) = current(state) { r ->
        val q = item(r)
        if (r.timed || r.at != i || r.answers[i] != -1 || i in r.revealed || q.listening || q.testsKanji) null else r.copy(revealed = r.revealed + i)
    }

    /** "Submit section" / "Finish paper" once confirmed. */
    fun submitSection(state: ExamsState, today: String): ExamsState {
        val r = state.active ?: return state
        if (r.pause) return state
        return advanceSection(state, today)
    }

    /** Ends a break and starts the next section's clock. */
    fun continueSection(state: ExamsState, nowMs: Long): ExamsState {
        val r = state.active ?: return state
        if (!r.pause) return state
        return state.copy(active = r.copy(pause = false, until = nowMs + minutes(r.level, currentSection(r)) * MINUTE))
    }

    private fun advanceSection(state: ExamsState, today: String): ExamsState {
        val r = state.active ?: return state
        val last = bounds(r).last()
        if (last == r.ids.size - 1) return finish(state, r, today)
        return state.copy(active = r.copy(at = last + 1, pause = true, until = null))
    }

    private fun finish(state: ExamsState, r: ExamRun, today: String): ExamsState {
        val entry = r.copy(order = null, until = null, date = today)
        return state.copy(history = (listOf(entry) + state.history).take(MAX_HISTORY), active = null)
    }

    companion object {
        const val PRACTICE = "practice"
        const val TIMED = "timed"
        const val DIAGNOSTIC = "diagnostic"
        const val REVIEW = "review"
        const val MAX_HISTORY = 80
        const val MINUTE = 60_000L
        val LEVELS = listOf("N5", "N4", "N3", "N2")
        val SKILLS = listOf("Vocabulary", "Grammar", "Reading", "Listening")
        val MODES = listOf(PRACTICE, TIMED, DIAGNOSTIC, REVIEW)
        val LABELS = mapOf(PRACTICE to "Practice", TIMED to "Timed mock", DIAGNOSTIC to "Diagnostic", REVIEW to "Mistake review")
        /** Section minutes (published JLPT section timings). */
        val TIMES = mapOf("N5" to listOf(20, 40, 30), "N4" to listOf(25, 55, 35), "N3" to listOf(30, 70, 40), "N2" to listOf(105, 50))
        val SUBTITLES = listOf("Names, times and everyday requests", "Plans, reasons and short messages", "Connected arguments and changing plans", "Inference, register and complex reports")

        fun times(level: String): List<Int> = TIMES[level] ?: TIMES.getValue("N5")
        fun minutes(level: String, section: Int): Long = times(level).getOrElse(section) { times(level).last() }.toLong()
        fun sectionTitle(level: String, n: Int): String =
            (if (level == "N2") listOf("Language & reading", "Listening") else listOf("Vocabulary", "Grammar & reading", "Listening")).getOrElse(n) { "" }
        fun label(run: ExamRun) = "${run.level} · ${LABELS[run.mode]} · Paper ${run.form + 1}"

        /** A uniformly random display order (Fisher-Yates). */
        fun shuffledOrder(n: Int, random: Random): List<Int> = (0 until n).toMutableList().also { it.shuffle(random) }

        /**
         * The order used when a stored run has none: seeded only from what the run stores, so every
         * load of the same run shows the same order. Spread across positions like a random order.
         */
        fun seededOrder(n: Int, level: String, form: Int, mode: String, date: String, ids: List<Int>, i: Int): List<Int> {
            var h = -0x340d631b7bdddcdbL // FNV-1a 64
            for (ch in "$level|$form|$mode|$date|${ids.joinToString(",")}|$i") { h = (h xor ch.code.toLong()) * 0x100000001b3L }
            return shuffledOrder(n, Random(h))
        }

        private val GLOSS = Regex("[\\p{sc=Han}ぁ-んァ-ヶー]+（([ぁ-んァ-ヶー]+)）")
        private val JA_RUN = Regex("[\\p{sc=Han}ぁ-んァ-ヶー、。？！「」々・〜（）　]+")
        private val SPEAKABLE = Regex("[\\p{L}\\p{N}]")
        private val JA_CHAR = Regex("[\\p{sc=Han}ぁ-んァ-ヶ]")

        /** exam.js `explanation`: the explanation split into Japanese (glossed reading) and English parts. */
        fun explanation(item: ExamItem): List<Pair<String, Lang>> {
            val source = GLOSS.replace(item.why) { it.groupValues[1] }
            val chunks = ArrayList<String>()
            var from = 0
            for (m in JA_RUN.findAll(source)) {
                chunks += source.substring(from, m.range.first); chunks += m.value; from = m.range.last + 1
            }
            chunks += source.substring(from)
            return chunks.map { it.trim() }.filter { SPEAKABLE.containsMatchIn(it) }.map { it to if (JA_CHAR.containsMatchIn(it)) Lang.JA else Lang.EN }
        }

        /** Untimed "Read aloud": the passage and question; a blank is read as かっこ. */
        fun readAloud(item: ExamItem): List<String> = listOf(item.passage, item.ask).filter { it.isNotEmpty() }.map(::blank)

        /**
         * Untimed "Hear options" in display order: each number ("1番。") and then its option. The
         * web speaks them as one utterance; here they are separate clips so that every clip can be
         * downloaded ahead (see [optionNumber]), because the order is shuffled per sitting.
         */
        fun optionsAloud(item: ExamItem, order: List<Int>): List<String> =
            order.flatMapIndexed { j, k -> listOf(optionNumber(j), blank(item.options[k])) }

        /** The spoken number before the option at display position [j] (from 0). */
        fun optionNumber(j: Int): String = "${j + 1}番。"

        /** Every option as "Hear options" speaks it, in any order. */
        fun optionTexts(item: ExamItem): List<String> = item.options.map(::blank)

        private fun blank(t: String) = t.replace("（　）", "、かっこ、")

        const val AUDIO_CHECK = "音が聞こえますか。これから試験を始めます。"
    }
}
