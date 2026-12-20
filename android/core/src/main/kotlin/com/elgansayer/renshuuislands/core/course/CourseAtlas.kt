package com.elgansayer.renshuuislands.core.course

import com.elgansayer.renshuuislands.core.backup.UserState
import com.elgansayer.renshuuislands.core.content.Sentence
import com.elgansayer.renshuuislands.core.words.JapaneseText
import java.text.Normalizer

/** The island browser's filters (atlas.js `filter()`), minus the bulk selection. */
data class AtlasFilter(val query: String = "", val level: String = "all", val topic: String = "all", val status: String = "active", val page: Int = 0)

/**
 * Port of atlas.js: the course index shared by the map, the grammar guide and the sentence
 * search, island evidence totals, and `suggest` for exam results.
 */
class CourseAtlas(val journey: Journey) {
    private val book get() = journey.book
    private val unitSearch = HashMap<String, String>()
    private val textSearch = HashMap<String, String>()

    /** Topics in sorted order (the Topic select). */
    val topics: List<String> by lazy { book.units.map { it.topic }.distinct().sorted() }

    private fun search(u: CourseUnit): String = synchronized(unitSearch) {
        unitSearch.getOrPut(u.id) { fold(listOf(u.topic, u.level, u.name, u.island.kana, u.focusExplain, u.grammar, u.prompt, ReadingGuide.apply(u.grammar)).joinToString(" ")) }
    }

    private fun searchable(s: Sentence): String = synchronized(textSearch) {
        textSearch.getOrPut(s.id) { fold(listOf(s.english, s.ttsText, s.kana, s.romaji).joinToString(" ")) }
    }

    /**
     * atlas.js:53 `filtered()`. [view] is the course view (`map`, `grammar`) or `library`. On the
     * map without a query only the current level is listed.
     */
    fun filtered(s: UserState, c: Course, view: String, f: AtlasFilter, day: String): List<CourseUnit> {
        val query = fold(f.query)
        val base = if (view == "map" && query.isEmpty()) book.group(c.level) else if (f.level == "all") book.units else book.group(f.level)
        return base.filter { u ->
            if (f.topic != "all" && u.topic != f.topic) return@filter false
            if (f.status == "active" && (journey.retired(c, u.id) || (view == "grammar" && u.id in c.grammar))) return@filter false
            if (f.status == "grammar" && u.id !in c.grammar) return@filter false
            if (f.status == "due" && !journey.reviewDue(c, u, day)) return@filter false
            if (f.status in TAGS && f.status != journey.evidence(s, c, u)) return@filter false
            query.isEmpty() || search(u).contains(query) || book.lines(u).any { searchable(it).contains(query) }
        }
    }

    /** atlas.js:33 `totals(list)`: count of units per evidence tag. */
    fun totals(s: UserState, c: Course, list: List<CourseUnit> = book.units): List<Pair<String, Int>> {
        val data = list.map { journey.evidence(s, c, it) }
        return TAGS.map { t -> t to data.count { it == t } }
    }

    /** atlas.js:37 `skillSummary()` sentence. */
    fun skillLine(c: Course): String {
        val m = c.memory.values
        return "${m.count { it.kept }} retained after a delay · ${m.count { it.active }} spoken from memory · ${m.count { it.grammarDate != null }} grammar checks passed · ${c.grammar.size} grammar focuses set aside"
    }

    /** atlas.js:124 `words()` pool: course lines of a level (or all) on islands in rotation. */
    fun lines(c: Course, level: String, query: String): List<Sentence> {
        val q = fold(query)
        return book.units.asSequence()
            .filter { (level == "all" || level == it.level) && !journey.retired(c, it.id) }
            .flatMap { book.lines(it).asSequence() }
            .filter { q.isEmpty() || searchable(it).contains(q) }
            .toList()
    }

    /** Distinct Han characters across [lines] ("different kanji in context"). */
    fun kanjiCount(lines: List<Sentence>): Int {
        val set = HashSet<Int>()
        for (s in lines) s.ttsText.codePoints().forEach { if (JapaneseText.isHan(it)) set += it }
        return set.size
    }

    /**
     * atlas.js:146 `suggest(l, source, weak)`: up to three islands at [level] (not set aside) that
     * share grammar or kanji with [source], favouring reviews due, unpassed islands and, for a weak
     * Reading skill, story islands. Ties keep book order.
     */
    fun suggest(s: UserState, level: String, source: String, weak: String?, day: String): List<CourseUnit> {
        val c = journey.course(s)
        val sample = fold(source)
        val symbols = han(sample)
        fun score(u: CourseUnit): Int {
            val grammar = fold(u.grammar).split(GRAMMAR_SPLIT).filter { it.length >= 2 }
            val kanji = han(book.lines(u).joinToString("") { it.ttsText })
            return (if (grammar.any { sample.contains(it) }) 12 else 0) + (if (journey.reviewDue(c, u, day)) 3 else 0) +
                (if (u.story && weak == "Reading") 1 else 0) + (if (c.passed[u.id] == null) 1 else 0) +
                kanji.count { it in symbols }
        }
        return book.group(level).filter { !journey.retired(c, it.id) }
            .map { it to score(it) }
            .sortedByDescending { it.second }
            .take(3).map { it.first }
    }

    companion object {
        /** Evidence tags, lowest to highest, then the two set-aside states (atlas.js:32). */
        val TAGS = listOf("New", "Familiar", "Understood", "Retained", "Active", "Mastered", "Needs practice", "Already known")

        /** atlas.js:15 `fold`: NFKC, lower case, no spaces or 〜～~・, katakana as hiragana. */
        fun fold(x: String): String {
            val n = Normalizer.normalize(x, Normalizer.Form.NFKC).lowercase()
            val out = StringBuilder(n.length)
            for (ch in n) {
                if (JapaneseText.isSpace(ch) || ch == '〜' || ch == '～' || ch == '~' || ch == '・') continue
                out.append(if (ch in 'ァ'..'ヶ') ch - 0x60 else ch)
            }
            return out.toString()
        }

        /** `/[^ぁ-ん一-龯]+/` */
        private val GRAMMAR_SPLIT = Regex("[^ぁ-ん一-龯]+")

        private fun han(text: String): Set<String> = JapaneseText.codePoints(text).filterTo(LinkedHashSet()) { JapaneseText.isHan(it.codePointAt(0)) }
    }
}
