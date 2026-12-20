package com.elgansayer.renshuuislands.core.course

import com.elgansayer.renshuuislands.core.content.Island
import com.elgansayer.renshuuislands.core.content.Sentence
import com.elgansayer.renshuuislands.core.content.arr
import com.elgansayer.renshuuislands.core.content.asStringOrNull
import com.elgansayer.renshuuislands.core.content.bool
import com.elgansayer.renshuuislands.core.content.obj
import com.elgansayer.renshuuislands.core.content.objects
import com.elgansayer.renshuuislands.core.content.str
import com.elgansayer.renshuuislands.core.walk.CourseCatalog
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.intOrNull

/** One course check (unit questions, later, context, probe, reverse, start and final items). */
data class CourseQuestion(
    val kind: String,
    val written: String,
    val reading: String,
    val english: String,
    val ask: String,
    val options: List<String>,
    /** Kana for each option when the options are Japanese (reverse grammar checks). */
    val readings: List<String>?,
    val why: String,
) {
    val listening: Boolean get() = kind == "Listening"

    companion object {
        fun from(o: JsonObject) = CourseQuestion(
            kind = o.str("kind") ?: "",
            written = o.str("written") ?: "",
            reading = o.str("reading") ?: "",
            english = o.str("english") ?: "",
            ask = o.str("ask") ?: "",
            options = o.arr("options")?.mapNotNull { it.asStringOrNull() } ?: emptyList(),
            readings = o.arr("readings")?.mapNotNull { it.asStringOrNull() },
            why = o.str("why") ?: "",
        )
    }
}

/** A course unit ("island") with its lesson material and checks (book.json `units`). */
data class CourseUnit(
    val island: Island,
    val story: Boolean,
    /** `focus`: [title, explanation, example index 0..5, variation prompt]. */
    val focusTitle: String,
    val focusExplain: String,
    val focusIndex: Int,
    val focusVary: String,
    val prompt: String,
    val follow: String,
    val followKana: String,
    val followEn: String,
    val questions: List<CourseQuestion>,
    val later: List<CourseQuestion>,
    val context: List<CourseQuestion>?,
    val probe: CourseQuestion?,
    val reverse: CourseQuestion?,
) {
    val id: String get() = island.id
    val level: String get() = island.level
    val name: String get() = island.name
    val number: Int get() = island.number ?: 0
    val description: String get() = island.description
    val topic: String get() = island.topic ?: ""
    val grammar: String get() = island.grammar ?: ""
    val color: String get() = island.color

    companion object {
        fun from(island: Island): CourseUnit {
            val o = island.raw
            val focus = o.arr("focus")
            fun f(i: Int) = focus?.getOrNull(i)?.asStringOrNull() ?: ""
            return CourseUnit(
                island = island,
                story = o.bool("story") == true,
                focusTitle = f(0), focusExplain = f(1),
                focusIndex = (focus?.getOrNull(2) as? JsonPrimitive)?.intOrNull?.coerceIn(0, 14) ?: 0,
                focusVary = f(3),
                prompt = o.str("prompt") ?: "",
                follow = o.str("follow") ?: "",
                followKana = o.str("followKana") ?: "",
                followEn = o.str("followEn") ?: "",
                questions = o["questions"]?.objects()?.map(CourseQuestion::from) ?: emptyList(),
                later = o["later"]?.objects()?.map(CourseQuestion::from) ?: emptyList(),
                context = o["context"]?.objects()?.map(CourseQuestion::from),
                probe = o.obj("probe")?.let(CourseQuestion::from),
                reverse = o.obj("reverse")?.let(CourseQuestion::from),
            )
        }
    }
}

/** One kana pair: hiragana, katakana, romaji, example word (kana), its spoken form and meaning. */
data class KanaPair(val hiragana: String, val katakana: String, val romaji: String, val word: String, val tts: String, val meaning: String)

data class KanaRow(val title: String, val note: String, val pairs: List<KanaPair>)

/** Placement (`start`, three items) and checkpoint (`final`, six items) questions of a level. */
data class LevelChecks(val start: List<CourseQuestion>, val final: List<CourseQuestion>)

/**
 * The guided course (journey.js `RI_BOOK`): levels, units in book order, their 15 lines each,
 * level checks and the kana guide. Built once from the bundled content.
 */
class CourseBook(
    val levels: List<String>,
    val units: List<CourseUnit>,
    private val catalog: CourseCatalog,
    val exams: Map<String, LevelChecks>,
    val syllabary: List<KanaRow>,
) {
    private val byId: Map<String, CourseUnit> = units.associateBy { it.id }
    private val byLevel: Map<String, List<CourseUnit>> = units.groupBy { it.level }
    private val lineCache = HashMap<String, List<Sentence>>()

    /** The 9,300 course line IDs (`coreIds`). */
    val coreIds: Set<String> by lazy { units.flatMapTo(HashSet()) { lines(it).map(Sentence::id) } }

    /** Built-in (legacy) islands that are not course units. */
    val legacyIslands: List<Island> get() = catalog.predefinedIslands

    /** Position of every built-in line in `D.sentences` order (legacy first, then the course). */
    val order: Map<String, Int> by lazy {
        val out = HashMap<String, Int>(10_000)
        for (i in legacyIslands + units.map { it.island }) for (s in catalog.builtinLines(i.id)) out.putIfAbsent(s.id, out.size)
        out
    }

    /** `lesson(id)`. */
    fun unit(id: String?): CourseUnit? = id?.let(byId::get)

    /** `group(level)`. */
    fun group(level: String): List<CourseUnit> = byLevel[level] ?: emptyList()

    /** `lines(u)`: the unit's 15 lines in order. */
    fun lines(u: CourseUnit): List<Sentence> = synchronized(lineCache) { lineCache.getOrPut(u.id) { catalog.builtinLines(u.id) } }

    fun builtinLines(islandId: String): List<Sentence> = unit(islandId)?.let(::lines) ?: catalog.builtinLines(islandId)

    fun sentence(id: String): Sentence? = catalog.builtinSentence(id)

    /** `levelOf(x)`. */
    fun levelOf(x: String?): String = if (x != null && x in levels) x else "N5"

    /** `stops(u)`: first line of each group; story units are paced in pairs first. */
    fun stops(u: CourseUnit): List<Int> = if (u.story) STORY_STOPS else STOPS

    /** `lastPart(u)`: the "Your turn" page. */
    fun lastPart(u: CourseUnit): Int = stops(u).size - 1

    /** `segment(u, p)`. */
    fun segment(u: CourseUnit, p: Int): List<Sentence> {
        val a = stops(u)
        if (p < 0 || p >= a.size - 1) return emptyList()
        return lines(u).subList(a[p].coerceAtMost(lines(u).size), a[p + 1].coerceAtMost(lines(u).size))
    }

    /** `partAt(u, i)`. */
    fun partAt(u: CourseUnit, index: Int): Int = maxOf(0, stops(u).indexOfFirst { it > index } - 1)

    /** `startAt(u, p)`. */
    fun startAt(u: CourseUnit, p: Int): Int = stops(u).getOrNull(p)?.let { if (it == 15) 0 else it } ?: 0

    /** journey.js:32 `targets(type, key)`. */
    fun targets(type: String, key: String): List<CourseQuestion>? = when (type) {
        "later" -> unit(key)?.let { u -> u.probe?.let { u.later + it } }
        "grammar-test" -> unit(key)?.let { u -> if (u.probe != null && u.reverse != null) listOf(u.probe, u.reverse) else null }
        "context" -> unit(key)?.context
        "unit" -> unit(key)?.questions
        "final" -> exams[levelOf(key)]?.final
        "start" -> exams[levelOf(key)]?.start
        else -> null
    }

    companion object {
        val STOPS = listOf(0, 3, 6, 9, 12, 15)
        val STORY_STOPS = listOf(0, 2, 4, 6, 9, 12, 15)
        val UNIT_QUIZZES = setOf("unit", "later", "context", "grammar-test")

        /** journey.js:4 `stage`. */
        val STAGES = listOf("First conversations", "Everyday plans", "Connected stories", "Opinions & inference")

        /** journey.js:5 `goals`. */
        val GOALS = listOf(
            "Catch names, times, prices and places in short exchanges.",
            "Follow reasons, requests and changes of plan in everyday Japanese.",
            "Follow a story, infer relationships and explain what changed.",
            "Read between the lines in reports, notices and competing arguments.",
        )

        /** journey.js:118 `themes`: one topic followed through the four levels. */
        val THEMES: List<Pair<String, List<String>>> = listOf(
            "Travelling by train" to listOf("n5-rail", "n4-rail", "n3-rail", "n2-rail"),
            "On the trail" to listOf("n5-hike", "n4-hike", "n3-hike", "n2-trail"),
            "At work" to listOf("n5-work", "n4-work", "n3-work", "n2-work"),
            "Food and markets" to listOf("n5-fruit", "n4-lunch", "n3-market", "n2-market"),
            "Life in town" to listOf("n5-choice", "n4-rooms", "n3-opinion", "n2-vacancy"),
            "Getting help" to listOf("n5-library", "n4-neighbours", "n3-library", "n2-library"),
            "Making plans" to listOf("n5-plus-invite", "n4-date", "n3-friends", "n2-plus-duty-1"),
            "Exercise and routines" to listOf("n5-clock", "n4-gym", "n3-gym", "n2-plus-reflection-1"),
            "Trips and detours" to listOf("n5-trip", "n4-inn", "n3-wallet", "n2-detour"),
            "Events and tickets" to listOf("n5-plus-hour", "n4-gig", "n3-festival", "n2-plus-entry-1"),
            "Getting to know a place" to listOf("n5-hello", "n4-festival", "n3-garden", "n2-water"),
        )

        /** Builds the book from the content catalogue and the `exams` and `syllabary` documents. */
        fun from(catalog: CourseCatalog, exams: JsonObject, syllabary: JsonArray): CourseBook {
            val checks = catalog.levels.associateWith { l ->
                val o = exams.obj(l)
                LevelChecks(
                    o?.get("start")?.objects()?.map(CourseQuestion::from) ?: emptyList(),
                    o?.get("final")?.objects()?.map(CourseQuestion::from) ?: emptyList(),
                )
            }
            val rows = syllabary.objects().map { r ->
                KanaRow(
                    r.str("title") ?: "", r.str("note") ?: "",
                    (r.arr("pairs") ?: JsonArray(emptyList())).mapNotNull { p ->
                        val a = (p as? JsonArray)?.map { it.asStringOrNull() ?: "" } ?: return@mapNotNull null
                        if (a.size < 6) null else KanaPair(a[0], a[1], a[2], a[3], a[4], a[5])
                    },
                )
            }
            return CourseBook(catalog.levels, catalog.courseIslands.map(CourseUnit::from), catalog, checks, rows)
        }
    }
}
