package com.elgansayer.renshuuislands.core.course

import com.elgansayer.renshuuislands.core.backup.UserState
import com.elgansayer.renshuuislands.core.content.Island
import com.elgansayer.renshuuislands.core.content.Sentence
import com.elgansayer.renshuuislands.core.content.str
import com.elgansayer.renshuuislands.core.progress.Progress
import com.elgansayer.renshuuislands.core.session.WalkActions
import com.elgansayer.renshuuislands.core.time.Days
import com.elgansayer.renshuuislands.core.walk.WalkMode
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/** A course button: label, journey.js action name (without `course-`) and its id. */
data class Act(val label: String, val name: String, val id: String = "", val primary: Boolean = false)

/** Screen-only state some actions depend on (journey.js `ui`). */
data class CourseUi(
    /** The quiz question's audio played to the end (`ui.courseHeard`). */
    val heard: Boolean = false,
    /** Retell screen open for this unit (`view === 'retell'`). */
    val retell: String? = null,
    /** Retell examples shown (`ui.model`). */
    val model: Boolean = false,
    val showAsk: Boolean = false,
    val heardAsk: Boolean = false,
)

/** Where an action leaves the app for another screen. */
sealed interface CourseGo {
    data class Study(val mode: String, val islandId: String, val lineId: String?) : CourseGo
    data class Review(val ids: List<String>) : CourseGo
    data class Build(val seed: String, val parent: String) : CourseGo
}

/**
 * The result of [Journey.handle]: the new state, a toast, a navigation, whether the quiz screen
 * state resets (`clearQuizUI`) and which retell screen is open afterwards.
 */
data class Step(
    val state: UserState,
    val toast: String? = null,
    val go: CourseGo? = null,
    val clearQuiz: Boolean = false,
    val retell: String? = null,
    val scrollTop: Boolean = false,
    val changed: Boolean = true,
)

data class Daily(val unit: CourseUnit, val dueCount: Int, val needs: Boolean) {
    val kicker: String get() = (if (dueCount > 0) "$dueCount" + (if (dueCount == 1) " island review due" else " island reviews due") else "Spoken recall") + " · " + unit.level
    val text: String get() = if (dueCount == 0) "Can you still say it without the script?" else if (needs) "Go back to the example, then try again." else "Check the same idea in a different situation."
    val action: Act get() = Act("Continue learning", if (dueCount == 0) "retell" else if (needs) "open" else "later", unit.id, primary = true)
}

data class Results(
    val level: String,
    val score: Int,
    val total: Int,
    val aided: Boolean,
    val title: String,
    val copy: String,
    val detail: String,
    val actions: List<Act>,
    val questions: List<CourseQuestion>,
)

/** One line of "First attempts by skill" for a level. */
data class FirstScores(val level: String, val active: Int, val retained: Int, val needs: Int, val kinds: List<Triple<String, Int, Int>>)

/**
 * Pure port of journey.js: course rules (ordering, unlocking, scoring, spaced reviews, spoken
 * self-assessment) on the learner state. The screen keeps transient `ui` state and audio.
 */
class Journey(val book: CourseBook) {

    fun course(s: UserState): Course = Course.from(s.course)
    private fun UserState.with(c: Course): UserState = copy(course = c.toJson())

    // ---- queries (journey.js:11-31) -------------------------------------------------------

    fun retired(c: Course, id: String) = id in c.retiredSet
    fun covered(c: Course, u: CourseUnit) = c.passed[u.id] != null || retired(c, u.id)
    fun known(s: UserState, id: String) = Progress.status(s.progress.record(id)).known
    fun seen(s: UserState, c: Course, line: Sentence) = line.id in c.seenSet || known(s, line.id)
    fun reached(s: UserState, c: Course, u: CourseUnit) = book.lines(u).count { seen(s, c, it) }
    fun heard(s: UserState, u: CourseUnit) = book.lines(u).count { (s.progress.records[it.id]?.listens ?: 0) > 0 }
    fun parked(s: UserState, id: String) = s.progress.records[id]?.parked == true
    fun reviewDue(c: Course, u: CourseUnit, day: String) = !retired(c, u.id) && c.memory[u.id]?.due?.let { it <= day } == true

    /** journey.js:83 `next(l)`: the open unit, else the first unit not yet covered. */
    fun next(c: Course, level: String = c.level): CourseUnit? {
        val list = book.group(level)
        return list.firstOrNull { it.id == c.unit && !covered(c, it) } ?: list.firstOrNull { !covered(c, it) }
    }

    /** journey.js:89 `reviews()`: due lines on islands still in rotation, oldest first. */
    fun reviews(s: UserState, c: Course, day: String): List<String> {
        val customIsland = HashMap<String, String>()
        val customOrder = HashMap<String, Int>()
        s.customSentences.forEachIndexed { i, o ->
            val id = o.str("id") ?: return@forEachIndexed
            customIsland[id] = o.str("islandId") ?: ""
            customOrder[id] = book.order.size + i
        }
        return s.progress.records.asSequence().filter { (id, r) ->
            if (r.parked || r.nextReview == null || r.nextReview > day) return@filter false
            val island = book.sentence(id)?.islandId ?: customIsland[id] ?: return@filter false
            !retired(c, island)
        }.map { it.key }.sortedWith(compareBy({ s.progress.records[it]!!.nextReview }, { book.order[it] ?: customOrder[it] ?: Int.MAX_VALUE })).toList()
    }

    fun finished(q: Quiz?): Boolean = q != null && !q.feedback && q.answers.size == (book.targets(q.type, q.key)?.size ?: -1)

    /** The question shown now: `answers.length - (feedback ? 1 : 0)`. */
    fun position(q: Quiz): Int = q.answers.size - if (q.feedback) 1 else 0

    /** journey.js:224 `daily(l)`: the island review due first, else a spoken recall to repeat. */
    fun daily(c: Course, day: String): Daily? {
        val due = book.units.filter { reviewDue(c, it, day) }.sortedBy { c.memory[it.id]!!.due }
        val personal = book.units.firstOrNull { x ->
            val m = c.memory[x.id]
            !retired(c, x.id) && m?.spoken == true && m.retold != null && m.retold < day && (!m.active || (m.retells ?: 0) < 2)
        }
        val x = due.firstOrNull() ?: personal ?: return null
        return Daily(x, due.size, c.memory[x.id]?.needs == true)
    }

    /** atlas.js:21 `evidence(u)`. */
    fun evidence(s: UserState, c: Course, u: CourseUnit): String {
        val d = c.memory[u.id]
        return when {
            retired(c, u.id) -> "Already known"
            d?.needs == true -> "Needs practice"
            d != null && d.kept && d.active && d.responded && (d.retells ?: 0) >= 2 -> "Mastered"
            d?.active == true -> "Active"
            d?.kept == true -> "Retained"
            c.passed[u.id]?.audio == true -> "Understood"
            c.passed[u.id] != null || reached(s, c, u) > 0 || d?.spoken == true || book.lines(u).any { s.progress.records[it.id]?.lastSeen != null } -> "Familiar"
            else -> "New"
        }
    }

    /**
     * app.js:159 `firstFor(u)`: the bookmarked line when it is in the open group, else the first
     * line of the open group (or island) that is not set aside.
     */
    fun firstFor(s: UserState, c: Course, islandId: String, lines: List<Sentence>): String? {
        val u = book.unit(islandId)
        val pos = if (u != null && u.id == c.unit) book.startAt(u, c.part) else 0
        val cursor = lines.indexOfFirst { it.id == c.line }
        if (cursor >= 0 && u != null && u.id == c.unit && book.partAt(u, cursor) == c.part && !parked(s, lines[cursor].id)) return lines[cursor].id
        return lines.drop(pos).firstOrNull { !parked(s, it.id) }?.id ?: lines.firstOrNull { !parked(s, it.id) }?.id ?: lines.firstOrNull()?.id
    }

    /** journey.js:420: lines a lesson audio button plays (`whole`, `pair` or one line ID). */
    fun playlist(s: UserState, c: Course, id: String): List<Sentence> {
        val u = book.unit(c.unit) ?: return emptyList()
        val list = book.lines(u)
        val chosen = when (id) { "whole" -> list; "pair" -> book.segment(u, c.part); else -> list.filter { it.id == id } }
        return chosen.filter { it.id == id || !parked(s, it.id) }
    }

    /** English for `english-pair` / `english-whole`: unparked lines only. */
    fun englishPlaylist(s: UserState, c: Course, id: String): List<Sentence> {
        val u = book.unit(c.unit) ?: return emptyList()
        return (if (id == "english-whole") book.lines(u) else book.segment(u, c.part)).filter { !parked(s, it.id) }
    }

    /** listenCourse (app.js:83) credit for one completed Japanese course line. */
    fun creditListen(s: UserState, lineId: String, day: String): UserState = WalkActions.credit(s, lineId, WalkMode.LISTEN, day)

    /** journey.js:426: a single completed line becomes the lesson bookmark. */
    fun afterLineAudio(s: UserState, unitKey: String?, id: String, completed: Boolean): UserState {
        val c = course(s)
        if (unitKey != c.unit || c.view != "lesson") return s
        return if (completed && id in book.coreIds) s.with(c.copy(line = id)) else s
    }

    /** journey.js:159 `firstKey`. */
    fun firstKey(type: String, key: String, n: Int) = if (type == "unit") "$key-check-$n" else "$key-$type-$n"

    /** journey.js:147 "First attempts by skill". */
    fun firstScores(c: Course): List<FirstScores> = book.levels.map { l ->
        val rows = c.first.filter { (id, _) -> id.startsWith(l.lowercase() + "-") || id.startsWith("$l-") }.values
        val band = book.group(l)
        FirstScores(
            l, band.count { c.memory[it.id]?.active == true }, band.count { c.memory[it.id]?.kept == true },
            band.count { c.memory[it.id]?.needs == true && !retired(c, it.id) },
            listOf("Language", "Reading", "Listening", "With text").mapNotNull { k ->
                val items = rows.filter { it.kind == k }
                if (items.isEmpty()) null else Triple(k, items.count { it.correct }, items.size)
            },
        )
    }

    fun quizTitle(q: Quiz): String = when {
        q.type == "grammar-test" -> "Grammar practice"
        q.type == "later" -> "Island review"
        q.type in CourseBook.UNIT_QUIZZES -> book.unit(q.key)?.name ?: ""
        q.type == "start" -> "Find my level · ${q.key}"
        else -> "${q.key} checkpoint"
    }

    fun pendingLabel(q: Quiz): String = when {
        q.type in CourseBook.UNIT_QUIZZES -> book.unit(q.key)?.name ?: ""
        q.type == "start" -> "Find my level"
        else -> "${q.key} checkpoint"
    }

    /** journey.js:117 `skipButton(u)`. */
    fun skipAct(c: Course, id: String, name: String, compact: Boolean = false) =
        Act(if (retired(c, id)) "Bring back" else if (compact) "I know this" else "I know this island", "skip", id) to
            (if (retired(c, id)) "Bring back" else "I know this island") + " · " + name

    /** journey.js:305 `results(q)`, computed after the last answer was saved. */
    fun results(c: Course, q: Quiz): Results {
        val score = q.answers.count { it.choice == 0 }
        val total = q.answers.size
        val good = score == total
        val aided = q.answers.any { it.aided }
        val unitQuiz = q.type in CourseBook.UNIT_QUIZZES
        val lesson = book.unit(q.key)
        val l = if (unitQuiz) lesson?.level ?: "N5" else q.key
        val i = book.levels.indexOf(l)
        val nextL = book.levels.getOrNull(i + 1)
        val u = next(c, l)
        val title: String
        var copy: String
        val actions = ArrayList<Act>()
        when {
            q.type == "start" -> {
                val go = score >= 2 && nextL != null
                title = if (go) "$l looks comfortable" else "Try $l"
                copy = if (go) "Ready for three questions at $nextL? You can also start learning here." else "This short sample suggests a starting point. Choose any island and adjust from there."
                if (go) actions += Act("Try $nextL", "start", nextL!!, primary = true)
                actions += Act("Start $l", "level", l, primary = !go)
            }
            q.type == "grammar-test" -> {
                title = if (good) "Grammar check complete" else "Try the pattern again"
                copy = if (good) "You distinguished the forms and recognised the meaning. A later review will test this in context." else "Go back to the formation notes, then try another example."
                actions += Act("Open island", "open", q.key, primary = true)
                actions += Act("Grammar guide", "grammar")
                actions += Act("Retry", "grammar-test", q.key)
            }
            unitQuiz -> {
                title = if (good) when (q.type) { "later" -> "Review complete"; "context" -> "Story complete"; else -> "Island passed" } else "Another pass will help"
                copy = if (good) (if (u != null) "Your next island is ${u.name}." else "You’ve covered every island at $l.") else "Go through the explanation below, then try the questions again."
                if (good) actions += if (u != null) Act("Next island", "open", u.id, primary = true) else Act("Try $l checkpoint", "final", l, primary = true)
                else { actions += Act("Try again", q.type, q.key, primary = true); actions += Act("Revisit the lesson", "open", q.key) }
                if (good) { actions += Act("Retell from memory", "retell", q.key); actions += Act("Check the grammar", "grammar-test", q.key) }
                if (lesson?.context != null && q.type != "context") actions += Act("Try the story challenge", "context", q.key)
                val trail = CourseBook.THEMES.map { it.second }.firstOrNull { q.key in it }
                val related = trail?.let { t -> book.unit(t.getOrNull(t.indexOf(q.key) + 1)) }
                if (good && related != null && !covered(c, related)) actions += Act("Same topic · ${related.level}", "open", related.id)
                if (good && aided) actions += Act("Try without text", q.type, q.key)
                val m = c.memory[q.key]
                if (q.type == "later" && good) copy = if (m?.kept == true) "You understood this on separate days. Next review · ${m.due}." else "Try an independent check on another day to record retention."
                if (q.type == "context" && good) copy = "You followed the story in a new situation. Your island score stays separate."
            }
            else -> {
                title = if (score >= 5) "Checkpoint reached" else "Keep practising $l"
                copy = if (score >= 5) (if (nextL != null) "Try a new island at $nextL." else "Try a longer article or recording and explain both sides of the argument.") else "Review the missed questions below and try the material again later."
                if (score >= 5 && nextL != null) actions += Act("Explore $nextL", "level", nextL, primary = true)
                actions += Act("Revisit $l", "level", l)
                actions += Act("Retry checkpoint", "final", l)
            }
        }
        val detail = "$score of $total correct · " + when { q.type == "grammar-test" -> "Grammar and meaning"; aided -> "Used text for listening"; else -> "Listening without text" }
        return Results(l, score, total, aided, title, copy, detail, actions, book.targets(q.type, q.key) ?: emptyList())
    }

    // ---- actions (journey.js:433 `handle`) -----------------------------------------------

    private fun later(day: String, d: Int) = Days.add(day, d)

    private fun MutableMap<String, Memory>.edit(id: String, f: (Memory) -> Memory) { this[id] = f(this[id] ?: Memory()) }

    private fun <T> List<T>.toggle(x: T): List<T> = if (x in this) this - x else this + x

    /** `reset(id)` (app.js:73): the island the study tabs show. */
    private fun UserState.focus(id: String) = if (activeIslandId == id) this else copy(activeIslandId = id)

    private fun UserState.setting(key: String, v: JsonPrimitive) = if (settings[key] == v) this else copy(settings = JsonObject(settings + (key to v)))

    private fun allIslandIds(s: UserState): List<String> =
        s.customIslands.mapNotNull { it.str("id") } + book.legacyIslands.map(Island::id) + book.units.map { it.id }

    private fun fallbackIsland(s: UserState, c: Course): String =
        next(c)?.id ?: allIslandIds(s).firstOrNull { !retired(c, it) } ?: "saved"

    /**
     * Runs one `course-<name>` action. Returns null when the web ignores it (invalid id, a gate
     * not met). `audio` is handled by the screen ([playlist], [creditListen]).
     */
    fun handle(s0: UserState, name: String, id: String, day: String, ui: CourseUi = CourseUi()): Step? {
        var s = s0
        val r = course(s)
        val q = r.quiz
        val u = book.unit(r.unit)
        fun done(c: Course, state: UserState = s, toast: String? = null, move: Boolean = true, clear: Boolean = false, retell: String? = null) =
            Step(state.with(c), toast, null, clear, retell, move)

        when (name) {
            "grammar", "words" -> return done(r.copy(view = name), s.copy(tab = "course"))
            "kana" -> return done(r.copy(view = "kana"))
            "row" -> {
                val n = id.toIntOrNull()?.takeIf { it in book.syllabary.indices } ?: return done(r)
                return done(r.copy(kanaRow = n))
            }
            "kana-known" -> return done(r.copy(kanaRows = r.kanaRows.toggle(r.kanaRow)), move = false)
            "kanji" -> return done(r.copy(kanji = !r.kanji), move = false)
            "grammar-known" -> return done(if (book.unit(id) != null) r.copy(grammar = r.grammar.toggle(id)) else r, move = false)

            "level", "map" -> {
                var c = if (name == "level") r.copy(level = book.levelOf(id)) else r
                if (finished(q)) c = c.copy(quiz = null)
                return done(c.copy(view = "map"), s.copy(tab = "course"))
            }

            "open" -> {
                val target = book.unit(id) ?: return null
                var c = r.copy(level = target.level)
                if (r.unit != id || retired(r, id)) {
                    c = c.copy(line = null)
                    if (retired(r, id)) c = c.copy(retired = c.retired.toggle(id))
                    val first = book.lines(target).indexOfFirst { !seen(s, c, it) }
                    c = c.copy(part = if (first == -1) 0 else book.stops(target).indexOfFirst { it > first } - 1)
                }
                if (finished(q)) c = c.copy(quiz = null)
                c = c.copy(unit = id, view = "lesson")
                s = s.copy(tab = "course").focus(id)
                val filter = s.settingString("levelFilter")
                if (filter != "all" && filter != target.level) s = s.setting("levelFilter", JsonPrimitive("all"))
                s = s.setting("deckFocus", JsonPrimitive("learning")).setting("listeningStage", JsonPrimitive(1))
                return done(c, s)
            }

            "follow" -> {
                if (u == null || r.part >= book.lastPart(u)) return null
                val seen = r.seen.toMutableList()
                val seenSet = r.seenSet.toHashSet()
                var p = s.progress
                for (line in book.segment(u, r.part)) {
                    val rec = p.record(line.id)
                    if (rec.parked) continue
                    if (seenSet.add(line.id)) seen += line.id
                    p = p.copy(records = p.records + (line.id to rec.copy(lastSeen = day, nextReview = rec.nextReview ?: later(day, 1))))
                    s = WalkActions.touch(s.copy(progress = p), "input", line.id, day)
                }
                return done(r.copy(seen = seen, line = null, part = r.part + 1), s.copy(progress = p))
            }

            "part" -> {
                val n = id.toIntOrNull()
                val c = r.copy(line = null)
                return done(if (u != null && n != null && n in book.stops(u).indices) c.copy(part = n) else c)
            }

            "speak" -> {
                if (u == null) return done(r)
                val spoken = r.spoken.toggle(u.id)
                val memory = r.memory.toMutableMap()
                memory.edit(u.id) { d -> if ((d.retells ?: 0) == 0) d.copy(spoken = u.id in spoken, retold = day) else d }
                return done(r.copy(spoken = spoken, memory = memory), move = false)
            }

            "park" -> {
                if (id !in book.coreIds) return null
                val restore = parked(s, id)
                val p = Progress.mark(s.progress, id, if (restore) "restore" else "easy", day)
                val comp = if (restore) s.comprehension else s.comprehension + (id to maxOf(2, s.comprehension[id] ?: 0))
                return done(r, s.copy(progress = p, comprehension = comp), move = false)
            }

            "skip" -> {
                if (id == "saved" || id !in allIslandIds(s)) return null
                var c = r.copy(retired = r.retired.toggle(id))
                if (q != null && q.type in CourseBook.UNIT_QUIZZES && q.key == id) c = c.copy(quiz = null)
                val move = r.view == "lesson"
                if (r.view != "grammar") c = c.copy(view = "map")
                val nowRetired = id in c.retiredSet
                if (s.activeIslandId == id && nowRetired) s = s.copy(activeIslandId = fallbackIsland(s, c))
                return done(c, s, if (nowRetired) "Island skipped. Find it under Skipped islands." else "Island brought back with your progress.", move)
            }

            "retell" -> {
                val target = book.unit(id) ?: return null
                var c = r.copy(unit = id, level = target.level)
                if (c.part > book.lastPart(target)) c = c.copy(part = 0)
                // The web shows `view: 'retell'` and reloads it as the map; only the screen keeps it.
                c = c.copy(view = "map")
                return done(c, s.focus(id).copy(tab = "course"), retell = id)
            }

            "rating" -> {
                val unit = book.unit(ui.retell) ?: return null
                if (id !in setOf("both", "help", "said") || (id != "help" && ui.model) || (id == "both" && !ui.showAsk && !ui.heardAsk)) return null
                val memory = r.memory.toMutableMap()
                var spoken = r.spoken
                var d = (memory[unit.id] ?: Memory()).copy(spoken = true)
                if (id != "help") {
                    if (d.retold != day) {
                        if (d.retold != null && (d.retells ?: 0) > 0) d = d.copy(active = true)
                        d = d.copy(retells = (d.retells ?: 0) + 1)
                    }
                    if (id == "both") d = d.copy(responded = true)
                    if (unit.id !in spoken) spoken = spoken + unit.id
                } else d = d.copy(active = false, responded = false, retells = 0)
                memory[unit.id] = d.copy(retold = day)
                return done(r.copy(memory = memory, spoken = spoken, view = "map"), toast = if (id == "help") "Try the retelling again tomorrow." else "Speaking saved as a self-assessment.")
            }

            "start", "final", "unit", "later", "context", "grammar-test" -> {
                val ok = if (name in CourseBook.UNIT_QUIZZES) book.unit(id) != null && book.targets(name, id) != null else id in book.levels
                if (!ok) return null
                return done(r.copy(quiz = Quiz(name, id), view = "quiz"), s.copy(tab = "course"), clear = true)
            }
            "resume" -> return if (q != null) done(r.copy(view = "quiz"), clear = true) else done(r)
            "hint" -> return done(if (q != null) r.copy(quiz = q.copy(hint = true)) else r, move = false)

            "answer" -> {
                val choice = id.toIntOrNull()
                if (q == null || q.feedback || choice == null || choice !in 0..2) return null
                val qs = book.targets(q.type, q.key) ?: return null
                val item = qs.getOrNull(q.answers.size) ?: return null
                if (item.listening && !q.hint && !ui.heard) return null
                val key = firstKey(q.type, q.key, q.answers.size)
                val first = if (key in r.first) r.first else r.first + (key to FirstAnswer(choice == 0, if (item.listening && q.hint) "With text" else item.kind, day))
                val nq = q.copy(answers = q.answers + Answer(choice, item.listening && q.hint), feedback = true)
                var c = r.copy(first = first, quiz = nq)
                if (nq.answers.size == qs.size) { val (c2, s2) = complete(s, c, nq, day); c = c2; s = s2 }
                return done(c, s, move = false)
            }

            "advance" -> {
                if (q == null || !q.feedback) return null
                return done(r.copy(quiz = q.copy(hint = false, feedback = false)), clear = true)
            }

            "review" -> return Step(s, go = CourseGo.Review(reviews(s, r, day).take(5)), changed = false)
            "study" -> {
                if (u == null || id !in setOf("shadow", "recall", "practice")) return null
                return Step(s, go = CourseGo.Study(id, u.id, firstFor(s, r, u.id, book.lines(u))), changed = false)
            }
            "build" -> {
                val target = book.unit(id)
                val seed = target?.let { t -> book.lines(t).take(3).joinToString("\n") { it.english + " | " + it.kana } } ?: ""
                return Step(s, go = CourseGo.Build(seed, id), changed = false)
            }
        }
        return null
    }

    /** journey.js:359 `complete(q)`: island pass, spaced review dates and checkpoint scores. */
    private fun complete(s0: UserState, c0: Course, q: Quiz, day: String): Pair<Course, UserState> {
        var s = s0
        var c = c0
        val qs = book.targets(q.type, q.key) ?: return c to s
        val score = q.answers.count { it.choice == 0 }
        val independent = q.answers.none { it.aided }
        val perfect = score == qs.size
        val memory = c.memory.toMutableMap()
        if (q.type == "grammar-test") {
            memory.edit(q.key) { d ->
                if (!perfect) d.copy(needs = true, due = day, kept = false, streak = 0)
                else d.copy(grammarDate = day, due = d.due ?: later(day, 1))
            }
        }
        if (q.type == "unit" || q.type == "later") {
            var d = memory[q.key] ?: Memory()
            val delayed = q.type == "later" && c.passed[q.key]?.audio == true && d.date != null && day > d.date!!
            if (perfect && independent) {
                if (delayed && d.last != day) d = d.copy(kept = true, streak = minOf((d.streak ?: 0) + 1, 5))
                d = d.copy(date = d.date ?: day, last = day, needs = false)
                if (q.type == "later") d = d.copy(grammarDate = day)
                d = d.copy(due = later(day, INTERVALS[d.streak ?: 0]))
            } else {
                d = d.copy(streak = 0, kept = false, needs = true, due = if (perfect) later(day, 1) else day, date = null)
                val unit = book.unit(q.key)
                val example = unit?.let { book.lines(it).getOrNull(it.focusIndex) }
                if (example != null) {
                    val rec = s.progress.record(example.id)
                    if (!rec.parked) s = s.copy(progress = s.progress.copy(records = s.progress.records + (example.id to rec.copy(nextReview = d.due))))
                }
            }
            memory[q.key] = d
        }
        c = c.copy(memory = memory)
        if ((q.type == "unit" || q.type == "later") && perfect) {
            c = c.copy(passed = c.passed + (q.key to Passed(day, independent || c.passed[q.key]?.audio == true)))
        }
        if (q.type == "final") c = c.copy(scores = c.scores + (q.key to LevelScore(day, score, independent)))
        return c to s
    }

    /**
     * journey.js:454 `multi-skip` / `multi-restore` / `undo-batch`: sets aside or restores course
     * islands in one step. Returns the step and the ids that changed (for "Undo last group").
     */
    fun bulk(s0: UserState, ids: Collection<String>, skip: Boolean): Pair<Step, List<String>> {
        var s = s0
        val r = course(s)
        val changed = ids.filter { book.unit(it) != null && retired(r, it) != skip }.distinct()
        val set = LinkedHashSet(r.retired)
        for (k in changed) if (skip) set.add(k) else set.remove(k)
        var c = r.copy(retired = set.toList())
        if (r.quiz != null && r.quiz.key in set) c = c.copy(quiz = null)
        if (s.activeIslandId in set) s = s.copy(activeIslandId = fallbackIsland(s, c))
        val toast = "${changed.size}" + if (skip) " islands set aside." else " islands restored."
        return Step(s.with(c), toast, scrollTop = false) to (if (skip) changed else emptyList())
    }

    companion object {
        /** Review spacing after an unaided pass, by streak (journey.js:374). */
        val INTERVALS = listOf(1, 3, 7, 14, 30, 60)
    }
}
