package com.elgansayer.renshuuislands.core.session

import com.elgansayer.renshuuislands.core.content.Sentence
import com.elgansayer.renshuuislands.core.progress.Progress

/**
 * Native additions to the Recall tab: answering questions from an island, rounds that repeat
 * until every line comes out cleanly, and the answer timer.
 */
object RecallRounds {

    /** A question line and the line that answers it, next to each other in one island. */
    data class QuestionPair(val question: Sentence, val answer: Sentence)

    /** One graded card. */
    data class Result(val id: String, val clean: Boolean)

    fun isQuestion(s: Sentence): Boolean {
        val en = s.english.trimEnd()
        val ja = s.ttsText.trimEnd()
        return en.endsWith("?") || ja.endsWith("？") || ja.endsWith("?")
    }

    /**
     * Question-and-answer pairs in authored order: a question followed directly by a line of the
     * same island that is not itself a question. A line belongs to at most one pair.
     */
    fun pairs(lines: List<Sentence>): List<QuestionPair> {
        val out = ArrayList<QuestionPair>()
        var i = 0
        while (i < lines.size - 1) {
            val q = lines[i]
            val a = lines[i + 1]
            if (q.islandId == a.islandId && isQuestion(q) && !isQuestion(a)) {
                out += QuestionPair(q, a)
                i += 2
            } else i++
        }
        return out
    }

    /** A clean answer: Easy without the first-word hint. */
    fun clean(grade: Study.Grade, hinted: Boolean): Boolean = grade == Study.Grade.EASY && !hinted

    /**
     * The next round when repeating until clean: every line whose last result in this round was not
     * clean, in the order first met. Empty when the whole round was clean.
     */
    fun nextRound(results: List<Result>): List<String> {
        val last = LinkedHashMap<String, Boolean>()
        for (r in results) {
            last.remove(r.id)
            last[r.id] = r.clean
        }
        val order = results.map { it.id }.distinct()
        return order.filter { last[it] == false }
    }

    /** "2.4 s": one decimal below ten seconds, whole seconds above. */
    fun seconds(ms: Long): String = if (ms < 10_000) "%.1f s".format(java.util.Locale.ROOT, ms / 1000.0) else "${ms / 1000} s"

    /** Advice shown with the answer time. */
    fun timeNote(ms: Long): String =
        if (ms <= Progress.QUICK_MS) "You said it at once."
        else "Aim to say it within ${Progress.QUICK_MS / 1000} seconds. Rate it Hard if you had to search for words."
}
