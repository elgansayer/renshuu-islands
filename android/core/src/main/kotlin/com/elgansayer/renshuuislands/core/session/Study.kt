package com.elgansayer.renshuuislands.core.session

import com.elgansayer.renshuuislands.core.backup.UserState
import com.elgansayer.renshuuislands.core.content.Sentence
import com.elgansayer.renshuuislands.core.progress.Progress
import kotlin.random.Random

/** Ports of the study tabs' scoring rules (app.js `gradeRecall`, `answerPractice`, `prepareQuestion`). */
object Study {

    enum class Mode(val web: String, val label: String) {
        BLANK("blank", "Fill the blank"), BUILDER("builder", "Builder"), MEANING("meaning", "Meaning"), LISTENING("listening", "Listening")
    }

    data class Question(val sentence: Sentence, val options: List<String>, val correct: String, val tokenOrder: List<Int>)

    /**
     * Options for a question. Blank: the blank kana and distractors (unique, first four, shuffled).
     * Meaning and listening: the English plus three other English lines (same island, then level, then any).
     */
    fun question(s: Sentence, mode: Mode, pool: List<Sentence>, rng: Random): Question {
        val tokenOrder = s.tokens.indices.shuffled(rng)
        return when (mode) {
            Mode.BLANK -> {
                val right = s.tokens.getOrNull(s.blankIndex ?: -1)?.kana ?: s.kana
                val opts = (listOf(right) + s.distractors).distinct().shuffled(rng).take(4).let { if (right in it) it else (it.dropLast(1) + right).shuffled(rng) }
                Question(s, opts, right, tokenOrder)
            }
            Mode.BUILDER -> Question(s, emptyList(), s.tokens.joinToString(" ") { it.kana }, tokenOrder)
            Mode.MEANING, Mode.LISTENING -> {
                val others = meaningOptions(s, pool, rng)
                Question(s, (listOf(s.english) + others).shuffled(rng), s.english, tokenOrder)
            }
        }
    }

    private fun meaningOptions(s: Sentence, pool: List<Sentence>, rng: Random): List<String> {
        val out = LinkedHashSet<String>()
        for (group in listOf(pool.filter { it.islandId == s.islandId }, pool.filter { it.level == s.level }, pool)) {
            for (c in group.shuffled(rng)) {
                if (out.size >= 3) break
                if (c.id != s.id && c.english != s.english && c.english.isNotBlank()) out += c.english
            }
            if (out.size >= 3) break
        }
        return out.toList()
    }

    /** `answerPractice`: comprehension ±1 (0..3), a progress check and a practice touch. */
    fun answer(st: UserState, id: String, correct: Boolean, mode: Mode, hinted: Boolean, day: String): UserState {
        val c = st.comprehension[id] ?: 0
        val next = if (correct) minOf(3, c + 1) else maxOf(0, c - 1)
        val p = Progress.recordCheck(st.progress, id, correct, day, mode.web, hinted)
        return WalkActions.touch(st.copy(comprehension = st.comprehension + (id to next), progress = p), "practice", id, day)
    }

    enum class Grade { MISSED, HARD, EASY }

    /**
     * `gradeRecall`: self-rated speaking (0..3) and a recall touch. Never a listening credit.
     * Native addition: [elapsedMs], the time from the prompt to the reveal, is kept on the progress
     * record ([Progress.recordRecallTime]).
     */
    fun gradeRecall(st: UserState, id: String, grade: Grade, hinted: Boolean, day: String, elapsedMs: Long? = null): UserState {
        val cur = st.speaking[id] ?: 0
        val next = when (grade) {
            Grade.MISSED -> 0
            Grade.HARD -> maxOf(1, cur - 1)
            Grade.EASY -> if (hinted) cur else minOf(3, cur + 1)
        }
        val progress = Progress.recordRecallTime(st.progress, id, grade == Grade.MISSED, grade == Grade.EASY, hinted, elapsedMs, day)
        return WalkActions.touch(st.copy(speaking = st.speaking + (id to next), progress = progress), "recall", id, day)
    }

    /** Builder check: the placed kana sequence equals the sentence's token sequence. */
    fun builderCorrect(s: Sentence, placed: List<Int>): Boolean = placed.map { s.tokens[it].kana } == s.tokens.map { it.kana }
}
