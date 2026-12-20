package com.elgansayer.renshuuislands.core.words

import com.elgansayer.renshuuislands.core.words.JapaneseText.fold
import com.elgansayer.renshuuislands.core.words.JapaneseText.han
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlin.math.abs
import kotlin.random.Random

/** Where a character appears: example words (best first), course lines and mock papers. */
class CharInfo(val key: String, val words: List<VocabWord>, val lines: List<LineRef>, val papers: Set<String>, val level: String)

enum class KanjiStep { READ, SPELL }

/** A reading (step 1) or spelling (step 2) check on one word. */
data class KanjiQuestion(val step: KanjiStep, val options: List<String>, val answer: String, val choice: Int? = null) {
    val answered: Boolean get() = choice != null
    val correct: Boolean get() = choice != null && options.getOrNull(choice) == answer
}

/**
 * The character bank of kanji.js `build()`: every key of characters.json with its words (from
 * words.json then extra_words.json, in that order), course lines and mock papers.
 */
class KanjiIndex(
    /** characters.json in file order (the course-introduction order). */
    val cues: Map<String, String>,
    /** words.json rows followed by extra_words.json rows. */
    val words: List<VocabWord>,
    /** The 9,300 course lines in book order. */
    val lines: List<LineRef>,
    /** papers.json: level to papers, each a list of question objects. */
    private val papers: Map<String, List<List<JsonObject>>>,
    val levels: List<String> = listOf("N5", "N4", "N3", "N2"),
) {
    /** Unique characters of [text] that have a cue, in order (`chars`). */
    fun chars(text: String): List<String> = JapaneseText.codePoints(text).filter { it in cues }.distinct()

    /** The 115 starter characters. */
    val start: List<String> = chars(STARTER)

    private val index: Map<String, CharInfo> = build()

    private fun build(): Map<String, CharInfo> {
        class Acc(var level: String) { val words = ArrayList<VocabWord>(); val lines = ArrayList<LineRef>(); val papers = LinkedHashSet<String>() }
        val acc = LinkedHashMap<String, Acc>()
        for (k in cues.keys) acc[k] = Acc("N2")
        fun add(k: String, l: String): Acc {
            val a = acc.getValue(k)
            if (levels.indexOf(l) < levels.indexOf(a.level)) a.level = l
            return a
        }
        for (w in words) for (ch in chars(w.jp)) add(ch, w.level).words += w
        for (s in lines) for (ch in chars(s.ttsText)) add(ch, s.level).lines += s
        for (l in levels) papers[l]?.forEachIndexed { n, paper ->
            for (q in paper) for (ch in chars(questionText(q))) acc.getValue(ch).papers += "$l · ${n + 1}"
        }
        val priority = start.toSet()
        return acc.mapValues { (ch, a) ->
            if (ch in priority) a.level = "N5"
            fun score(w: VocabWord): Int = when {
                w.jp == PREFERRED[ch] -> -50
                w.jp == ch -> -20
                else -> levels.indexOf(w.level) * 6 + w.jp.length + (if (w.jp.startsWith(ch)) 0 else 1)
            }
            CharInfo(ch, a.words.sortedBy(::score), a.lines, a.papers, a.level)
        }
    }

    fun info(k: String): CharInfo? = index[k]

    fun cue(k: String): String = cues[k] ?: ""

    /** Learning order: starters, then by level, lines (most first) and words (most first). */
    val sorted: List<String> = start + (cues.keys - start.toSet()).sortedWith(
        compareBy<String> { levels.indexOf(index.getValue(it).level) }
            .thenByDescending { index.getValue(it).lines.size }
            .thenByDescending { index.getValue(it).words.size },
    )

    /**
     * `question(step)`: the word's reading (step 1) or spelling (step 2) plus three distractors from
     * the same level whose spelling has kanji, closest in length first. Readings or spellings that
     * the character's own words share with the answer are never offered.
     */
    fun question(k: String, wordIndex: Int, step: KanjiStep, random: Random): KanjiQuestion? {
        val data = info(k) ?: return null
        val s = data.words.getOrNull(wordIndex) ?: return null
        val read = step == KanjiStep.READ
        fun label(w: VocabWord) = if (read) w.k else w.jp
        val first = label(s)
        val ban = HashSet<String>()
        for (w in data.words) if (w.jp == s.jp || fold(w.k) == fold(s.k)) ban += fold(label(w))
        val opts = arrayListOf(first)
        val length = first.codePointCount(0, first.length)
        val pool = words.filter { it.level == s.level && JapaneseText.hasHan(it.jp) }.shuffled(random)
            .sortedBy { abs(label(it).length - length) }
        for (w in pool) {
            val v = label(w)
            if (fold(v) !in ban && w.jp != s.jp && fold(w.k) != fold(s.k) && w.meaning != s.meaning) { opts += v; ban += fold(v) }
            if (opts.size == 4) break
        }
        return KanjiQuestion(step, opts.shuffled(random), first)
    }

    /**
     * exam.js `missedKanji(level)` passed through `chars`: characters from wrong answers in the
     * last five runs per level plus an untimed active run. Tested characters come first.
     */
    fun missed(exams: JsonObject, level: String = "all"): List<String> {
        val history = (exams["history"] as? JsonArray)?.mapNotNull { it as? JsonObject } ?: emptyList()
        val active = exams["active"] as? JsonObject
        val misses = ArrayList<JsonObject>()
        for (l in levels) {
            if (level != "all" && l != level) continue
            val runs = ArrayList(history.filter { it.str("level") == l }.take(5))
            if (active != null && active.str("level") == l && active.str("mode") != "timed") runs.add(0, active)
            val seen = HashSet<String>()
            for (r in runs) {
                val ids = (r["ids"] as? JsonArray)?.map { (it as? JsonPrimitive)?.intOrNull } ?: continue
                val answers = (r["answers"] as? JsonArray)?.map { (it as? JsonPrimitive)?.intOrNull } ?: emptyList()
                val form = (r["form"] as? JsonPrimitive)?.intOrNull
                ids.forEachIndexed { i, id ->
                    val answer = answers.getOrNull(i)
                    val key = "$form.$id"
                    if ((answer != null && answer < 0) || key in seen) return@forEachIndexed
                    seen += key
                    if (answer != null && answer > 0) papers[l]?.getOrNull(form ?: -1)?.getOrNull(id ?: -1)?.let { misses += it }
                }
            }
        }
        val direct = han(misses.joinToString("") { target(it) })
        val others = han(misses.joinToString("") { context(it) }).let { o -> JapaneseText.codePoints(o).filter { !direct.contains(it) }.joinToString("") }
        return chars(direct + others)
    }

    /**
     * exam.js `kanjiReview(r)` and `priority(misses)`: characters from one run's wrong answers, split
     * into those the questions tested directly and the others from their surrounding text.
     */
    fun review(level: String, form: Int, ids: List<Int>, answers: List<Int>): Pair<List<String>, List<String>> {
        val misses = ids.indices.mapNotNull { i -> if ((answers.getOrNull(i) ?: 0) > 0) papers[level]?.getOrNull(form)?.getOrNull(ids[i]) else null }
        val direct = han(misses.joinToString("") { target(it) })
        val others = han(misses.joinToString("") { context(it) }).let { o -> JapaneseText.codePoints(o).filter { !direct.contains(it) }.joinToString("") }
        return chars(direct) to chars(others)
    }

    companion object {
        const val STARTER = "私人日本水火木山川田月金土曜一年二三四五六七八九十百千万円時分半今午前後上下中大小左右外入出東西南北口目耳手足雨天気電車駅行来帰見聞読書食飲話語学校生先友父母子男女名何毎休会白赤青高長新古買店道国空花本早立多少間週父母社好海魚安朝昼夜明"

        /** The word to practise first for these characters. */
        val PREFERRED = mapOf(
            "日" to "日", "初" to "初めて", "学" to "学校", "校" to "学校", "電" to "電車", "車" to "車", "食" to "食べる", "読" to "読む",
            "書" to "書く", "行" to "行く", "来" to "来る", "見" to "見る", "聞" to "聞く", "語" to "日本語", "大" to "大きい", "小" to "小さい",
            "曜" to "月曜日", "前" to "前", "金" to "お金", "先" to "先生", "休" to "休む", "友" to "友達", "帰" to "帰る", "田" to "田んぼ",
            "気" to "天気", "生" to "学生", "飲" to "飲む", "話" to "話す", "名" to "名前", "分" to "一分", "何" to "何", "年" to "年", "々" to "時々",
        )

        private fun JsonObject.str(k: String): String? = (this[k] as? JsonPrimitive)?.takeIf { it.isString }?.contentOrNull
        private fun JsonObject.options(): List<String> = (this["options"] as? JsonArray)?.mapNotNull { (it as? JsonPrimitive)?.contentOrNull } ?: emptyList()

        /** `[q.passage, q.ask, ...q.options].join('')`. */
        fun questionText(q: JsonObject): String = (q.str("passage") ?: "") + (q.str("ask") ?: "") + q.options().joinToString("")

        private val BRACKET = Regex("【([^】]+)】")

        private fun target(q: JsonObject): String {
            val type = q.str("type")
            return when (type) {
                "Kanji reading", "Paraphrase" -> han(BRACKET.find(q.str("passage") ?: "")?.groupValues?.get(1) ?: "")
                "Spelling", "Word formation" -> han(q.options().firstOrNull() ?: "")
                else -> ""
            }
        }

        private fun context(q: JsonObject): String =
            han((q.options().firstOrNull() ?: "") + (q.str("passage") ?: "") + (if (q.str("kind") in setOf("Reading", "Listening")) q.str("ask") ?: "" else ""))
    }
}
