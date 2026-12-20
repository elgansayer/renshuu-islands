package com.elgansayer.renshuuislands.core.words

import com.elgansayer.renshuuislands.core.words.JapaneseText.fold
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/** A run of the written text and the reading characters it covers (`from` until `to`, code points). */
data class Segment(val part: String, val yomi: String, val from: Int, val to: Int)

/** Displayed text; [ruby] is the reading shown above [text] (furigana), if any. */
data class Piece(val text: String, val ruby: String? = null)

/**
 * The kana-first writing rules of kanji.js (`segments` and `writing`). A kanji run is shown only
 * when every character in it is known (or the mode is "all"); otherwise its reading stays in kana.
 */
class KanjiWriting(words: List<VocabWord>) {
    /** "spelling reading" pairs from the word lists, plus the stem reading of kanji+okurigana words. */
    private val readings: Set<String> = HashSet<String>().apply {
        for (w in words) {
            add(w.jp + " " + w.k)
            OKURIGANA.matchEntire(w.jp)?.let { m ->
                val tail = m.groupValues[2]
                if (w.k.endsWith(tail)) add(m.groupValues[1] + " " + w.k.dropLast(tail.length))
            }
        }
    }
    private val cache = LinkedHashMap<String, List<Segment>?>()

    /** Aligns the written [text] to its [reading]; null when no alignment fits. */
    fun segments(text: String, reading: String): List<Segment>? {
        val key = text + "\n" + reading
        synchronized(cache) { if (cache.containsKey(key)) return cache[key] }
        if (text.isEmpty() || text.length > 240 || reading.length > 420) return null
        val result = align(text, reading)
        synchronized(cache) {
            if (cache.size >= 600) cache.clear()
            cache[key] = result
        }
        return result
    }

    private class Fit(val score: Int, val items: List<Segment>)

    private fun align(text: String, reading: String): List<Segment>? {
        val parts = split(TRAILING.replace(text.filterNot(JapaneseText::isSpace), ""))
        val data = JapaneseText.codePoints(reading)
        val pos = ArrayList<Int>()
        data.forEachIndexed { i, c -> if (!JapaneseText.isSpace(c) && !(i == data.size - 1 && c in ENDINGS)) pos += i }
        val r = pos.map { data[it] }
        val extraPauses = max(0, parts.count { it == "、" } - r.count { it == "、" })
        val memo = HashMap<Int, Fit?>()
        var work = 0
        fun fit(i: Int, p: Int): Fit? {
            if (i == parts.size) return if (p == r.size) Fit(0, emptyList()) else null
            if (p >= r.size || ++work > 8000) return null
            val memoKey = i * 512 + p
            if (memo.containsKey(memoKey)) return memo[memoKey]
            val part = parts[i]
            var result: Fit? = null
            if (JapaneseText.hasHan(part) || LATIN.containsMatchIn(part)) {
                val limit = min(min(r.size - (parts.size - i - 1) + extraPauses, p + max(part.length * 6, 12)), r.size)
                var end = p + 1
                while (end <= limit) {
                    if (r[end - 1] in HIDE) break
                    val next = fit(i + 1, end)
                    if (next != null) {
                        val yomi = r.subList(p, end).joinToString("")
                        val score = next.score + (if (part + " " + yomi in readings) 15 else 0) - abs(yomi.length - 2 * part.length)
                        if (result == null || score > result.score) result = Fit(score, listOf(Segment(part, yomi, pos[p], pos[end - 1] + 1)) + next.items)
                    }
                    end++
                }
            } else if (part == r[p] || fold(part) == fold(r[p])) {
                result = fit(i + 1, p + 1)
            } else if (part == "、") {
                result = fit(i + 1, p)
            }
            memo[memoKey] = result
            return result
        }
        return fit(0, 0)?.items
    }

    /**
     * `writing(written, reading, preview)`. [preview] ("Show all here") shows the original
     * spelling without furigana. [spacing] follows the learner's word-spacing setting for kana.
     */
    fun render(written: String, reading: String, bank: KanjiBank, preview: Boolean = false, spacing: Boolean = true): List<Piece> {
        val full = preview || bank.mode == KanjiBank.ALL
        if (preview || (full && !bank.ruby)) return listOf(Piece(written))
        if (written.isEmpty() || !JapaneseText.hasHan(written) ||
            (!full && (bank.mode == KanjiBank.KANA || JapaneseText.codePoints(written).none(bank::known)))
        ) return listOf(Piece(kana(reading, spacing)))
        val plan = segments(written, reading) ?: return listOf(Piece(if (full) written else kana(reading, spacing)))
        val out = ArrayList<Piece>()
        val data = JapaneseText.codePoints(reading)
        var cursor = 0
        for (s in plan) {
            if (!JapaneseText.hasHan(s.part) || (!full && !JapaneseText.codePoints(s.part).all { it == "々" || bank.known(it) })) continue
            if (s.from > cursor) out += Piece(data.subList(cursor, s.from).joinToString(""))
            out += if (bank.ruby) Piece(s.part, s.yomi) else Piece(s.part)
            cursor = s.to
        }
        if (cursor < data.size) out += Piece(data.subList(cursor, data.size).joinToString(""))
        return out
    }

    companion object {
        private val OKURIGANA = Regex("^(\\p{sc=Han}+)([ぁ-ん]+)$")
        private val TRAILING = Regex("[。！？?!]$")
        private val LATIN = Regex("[a-zA-Z０-９0-9]")
        private val ENDINGS = setOf("。", "！", "？", "?", "!")
        private val HIDE = setOf("「", "」", "。", "、", "！", "？", "…", "・", ",", "?", "!", "\"", "〜")

        private fun isLatin(cp: Int) = cp in 'a'.code..'z'.code || cp in 'A'.code..'Z'.code || cp in '0'.code..'9'.code || cp in '０'.code..'９'.code

        /** `[\p{Script=Han}]+|[a-zA-Z０-９0-9]+|.` */
        fun split(text: String): List<String> {
            val out = ArrayList<String>()
            val cps = text.codePoints().toArray()
            var i = 0
            while (i < cps.size) {
                val c = cps[i]
                val kind = when { JapaneseText.isHan(c) -> 1; isLatin(c) -> 2; else -> 0 }
                var j = i + 1
                if (kind != 0) while (j < cps.size && (if (kind == 1) JapaneseText.isHan(cps[j]) else isLatin(cps[j]))) j++
                out += String(cps, i, j - i)
                i = j
            }
            return out
        }

        /** `kanaMarkup` as text: words separated by single spaces, or no spaces at all. */
        fun kana(reading: String, spacing: Boolean): String =
            if (spacing) reading.split(SPACES).joinToString(" ") else reading.filterNot(JapaneseText::isSpace)

        private val SPACES = Regex("[\\s\\u00a0\\u1680\\u2000-\\u200a\\u2028\\u2029\\u202f\\u205f\\u3000\\ufeff]+")

        /** Plain text of [pieces], with furigana in the web's `<ruby>` markup (tests and accessibility). */
        fun markup(pieces: List<Piece>): String = pieces.joinToString("") { p -> p.ruby?.let { "<ruby>${p.text}<rt>$it</rt></ruby>" } ?: p.text }

        /** What a screen reader should hear: the reading where furigana is shown. */
        fun spoken(pieces: List<Piece>): String = pieces.joinToString("") { it.ruby ?: it.text }
    }
}
