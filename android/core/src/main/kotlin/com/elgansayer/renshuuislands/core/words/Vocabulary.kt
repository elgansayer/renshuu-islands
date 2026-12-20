package com.elgansayer.renshuuislands.core.words

import com.elgansayer.renshuuislands.core.backup.ContentIdsBuilder
import com.elgansayer.renshuuislands.core.time.Days
import com.elgansayer.renshuuislands.core.words.JapaneseText.fold
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.put
import kotlin.random.Random

/** One row of words.json (or extra_words.json): `[level, jp, kana, meaning]`. */
data class VocabWord(val level: String, val jp: String, val k: String, val meaning: String) {
    val id: String = ContentIdsBuilder.wordId(level, jp, k)
}

/** A course line as the word and kanji screens use it. [kana] is the shown reading (`kana(s)`). */
data class LineRef(val id: String, val islandId: String, val level: String, val ttsText: String, val kana: String, val english: String)

/** The three separately scheduled skills (`terms`), in web order. */
enum class Skill(val key: String, val title: String) {
    MEANING("meaning", "Meaning"), READING("reading", "Kanji reading"), LISTENING("listening", "Listening");
}

/** The "Show" filter of the word list. */
enum class WordFilter(val key: String, val label: String) {
    ACTIVE("active", "In rotation"), DUE("due", "Due"), NEW("new", "New"), KNOWN("known", "Set aside"), ALL("all", "All words");
}

/** `[due, step, last]` for one skill of one word. */
data class Review(val due: String, val step: Int, val last: String)

/** [misses] is native only: wrong answers in word drills, across skills, never reset. */
data class WordRecord(val parked: Boolean = false, val reviews: Map<Skill, Review> = emptyMap(), val misses: Int = 0)

/** Read view of `S.dictionary` (`{wordId: {parked?, meaning?, reading?, listening?}}`). */
class WordBank(val rows: Map<String, WordRecord>) {
    operator fun get(id: String): WordRecord? = rows[id]
    fun parked(id: String): Boolean = rows[id]?.parked == true
    fun review(id: String, skill: Skill): Review? = rows[id]?.reviews?.get(skill)
    fun due(id: String, skill: Skill, today: String): Boolean = review(id, skill)?.let { it.due <= today } == true
    fun anyDue(id: String, today: String): Boolean = Skill.entries.any { due(id, it, today) }
    /** Correct on at least two separate days (`step >= 2`). */
    fun checked(id: String, skill: Skill): Boolean = (review(id, skill)?.step ?: -1) >= 2
    fun misses(id: String): Int = rows[id]?.misses ?: 0
    /** A word that keeps slipping: missed at least [STICKY_MISSES] times. */
    fun sticky(id: String): Boolean = misses(id) >= STICKY_MISSES

    companion object {
        /** Review intervals in days by step. */
        val STEPS = listOf(0, 1, 3, 7, 14, 30, 60)
        /** Misses after which a memory hook is suggested. */
        const val STICKY_MISSES = 3
        const val MAX_MISSES = 9999

        fun from(json: JsonObject): WordBank = WordBank(json.mapNotNull { (id, v) -> (v as? JsonObject)?.let { id to parse(it) } }.toMap())

        private fun parse(o: JsonObject): WordRecord = WordRecord(
            parked = (o["parked"] as? JsonPrimitive)?.takeIf { !it.isString }?.booleanOrNull == true,
            reviews = Skill.entries.mapNotNull { s ->
                val t = o[s.key] as? JsonArray ?: return@mapNotNull null
                val due = (t.getOrNull(0) as? JsonPrimitive)?.contentOrNull ?: return@mapNotNull null
                val step = (t.getOrNull(1) as? JsonPrimitive)?.intOrNull ?: return@mapNotNull null
                val last = (t.getOrNull(2) as? JsonPrimitive)?.contentOrNull ?: return@mapNotNull null
                s to Review(due, step, last)
            }.toMap(),
            misses = (o["misses"] as? JsonPrimitive)?.takeIf { !it.isString }?.intOrNull?.coerceIn(0, MAX_MISSES) ?: 0,
        )

        /** The web entry shape; `parked` only when true. Empty rows are omitted by the caller. */
        fun entryJson(r: WordRecord): JsonObject = buildJsonObject {
            if (r.parked) put("parked", true)
            for (s in Skill.entries) r.reviews[s]?.let { v -> put(s.key, buildJsonArray { add(JsonPrimitive(v.due)); add(JsonPrimitive(v.step)); add(JsonPrimitive(v.last)) }) }
            if (r.misses > 0) put("misses", r.misses)
        }

        /**
         * dictionary.js `answer`: a miss resets to step 0 (due today); a hit advances one step,
         * except that a second hit on the same day keeps the step it already earned.
         */
        fun nextReview(prev: Review?, right: Boolean, today: String): Review {
            val step = when {
                !right -> 0
                prev != null && prev.last == today && prev.step > 0 -> prev.step
                else -> minOf((prev?.step ?: 0) + 1, 6)
            }
            return Review(Days.add(today, STEPS[step]), step, today)
        }

        private fun edit(dict: JsonObject, id: String, change: (WordRecord) -> WordRecord): JsonObject {
            val before = (dict[id] as? JsonObject)?.let(::parse) ?: WordRecord()
            val after = change(before)
            val out = LinkedHashMap(dict)
            if (!after.parked && after.reviews.isEmpty() && after.misses == 0) out.remove(id) else out[id] = entryJson(after)
            return JsonObject(out)
        }

        /** Records an answer for [skill] in `S.dictionary`, returning the new object. */
        fun answer(dict: JsonObject, id: String, skill: Skill, right: Boolean, today: String): JsonObject =
            edit(dict, id) { r ->
                r.copy(
                    reviews = r.reviews + (skill to nextReview(r.reviews[skill], right, today)),
                    misses = if (right) r.misses else minOf(MAX_MISSES, r.misses + 1),
                )
            }

        /** "I know this" / "Bring back". */
        fun togglePark(dict: JsonObject, id: String): JsonObject = edit(dict, id) { it.copy(parked = !it.parked) }
    }
}

data class VocabSummary(val entries: Int, val setAside: Int, val checked: Map<Skill, Int>)

/** Example lines for a word: exact matches, or lines that share the stem of a verb or adjective. */
data class WordExamples(val exact: Boolean, val lines: List<LineRef>)

/** A word drill (`ui.wordDrill`): up to ten words in one skill. */
data class WordDrill(
    val skill: Skill,
    val words: List<VocabWord>,
    val at: Int = 0,
    val misses: List<VocabWord> = emptyList(),
    /** Island the drill came from ("Return to island"), or null. */
    val unit: String? = null,
    val options: List<String> = emptyList(),
    val answer: String = "",
    val choice: Int? = null,
    /** Listening: the word has been played to the end at least once. */
    val heard: Boolean = false,
    /** The schedule written by the last answer ("Next review …"). */
    val review: Review? = null,
) {
    val word: VocabWord? get() = words.getOrNull(at)
    val finished: Boolean get() = at >= words.size
    val answered: Boolean get() = choice != null
    val correct: Boolean get() = choice != null && options.getOrNull(choice) == answer
    val canAnswer: Boolean get() = !finished && choice == null && (skill != Skill.LISTENING || heard)
}

/** Word list, drill and example rules of dictionary.js over words.json and the course lines. */
class Vocabulary(val entries: List<VocabWord>, val lines: List<LineRef>) {
    val byId: Map<String, VocabWord> = entries.associateBy { it.id }
    private val spellings: Map<String, Int> = entries.groupingBy { it.jp }.eachCount()
    private val sounds: Map<String, Int> = entries.groupingBy { fold(it.k) }.eachCount()
    private val haystack: Map<String, String> = entries.associate { it.id to fold(it.jp + " " + it.k + " " + it.meaning) }
    private val foldedKana: Map<String, String> = lines.associate { it.id to fold(it.kana) }
    private val relatedIndex = HashMap<String, List<VocabWord>>()

    /** Reading needs a unique spelling with kanji; listening needs a unique reading. */
    fun eligible(w: VocabWord, skill: Skill): Boolean = when (skill) {
        Skill.READING -> spellings[w.jp] == 1 && JapaneseText.hasHan(w.jp)
        Skill.LISTENING -> sounds[fold(w.k)] == 1
        Skill.MEANING -> true
    }

    /** The meaning prompt shows `jp　k` when the spelling or the sound is shared. */
    fun ambiguous(w: VocabWord): Boolean = (sounds[fold(w.k)] ?: 0) > 1 || (spellings[w.jp] ?: 0) > 1

    fun answerOf(w: VocabWord, skill: Skill): String = if (skill == Skill.READING) w.k else w.meaning

    /** `matches()`: substring search over folded spelling, reading and meaning, then level and filter. */
    fun matches(bank: WordBank, query: String, level: String, filter: WordFilter, today: String): List<VocabWord> {
        val input = fold(query)
        return entries.filter { w ->
            if (level != "all" && w.level != level) return@filter false
            val r = bank[w.id]
            if (input.isNotEmpty() && !haystack.getValue(w.id).contains(input)) return@filter false
            when (filter) {
                WordFilter.ALL -> true
                WordFilter.KNOWN -> r?.parked == true
                else -> when {
                    r?.parked == true -> false
                    filter == WordFilter.DUE -> bank.anyDue(w.id, today)
                    filter == WordFilter.NEW -> r == null || r.reviews.isEmpty()
                    else -> true
                }
            }
        }
    }

    /** Skills offered as drill buttons for the current matches. */
    fun skillsFor(words: List<VocabWord>, bank: WordBank): List<Skill> =
        Skill.entries.filter { m -> words.any { !bank.parked(it.id) && eligible(it, m) } }

    /** Words due for review in [level] (map indicator "n vocabulary reviews due"). */
    fun dueCount(bank: WordBank, level: String, today: String): Int =
        entries.count { it.level == level && !bank.parked(it.id) && bank.anyDue(it.id, today) }

    /**
     * Native addition: words that keep slipping (see [WordBank.sticky]) and have no memory hook in
     * [mnemonics] (keyed by kana), most missed first, at most [limit].
     */
    fun sticky(bank: WordBank, mnemonics: Map<String, String>, limit: Int = 20): List<VocabWord> =
        bank.rows.asSequence()
            .filter { (_, r) -> r.misses >= WordBank.STICKY_MISSES && !r.parked }
            .mapNotNull { (id, r) -> byId[id]?.let { it to r.misses } }
            .filter { (w, _) -> mnemonics[w.k].isNullOrBlank() }
            .sortedWith(compareByDescending<Pair<VocabWord, Int>> { it.second }.thenBy { it.first.id })
            .take(limit).map { it.first }.toList()

    fun summary(bank: WordBank): VocabSummary = VocabSummary(
        entries.size, bank.rows.values.count { it.parked },
        Skill.entries.associateWith { s -> bank.rows.values.count { (it.reviews[s]?.step ?: -1) >= 2 } },
    )

    /** "Words in this island": up to ten words whose spelling and reading occur in the same line. */
    fun related(islandId: String, bank: WordBank): List<VocabWord> {
        val pool = synchronized(relatedIndex) {
            relatedIndex.getOrPut(islandId) {
                val own = lines.filter { it.islandId == islandId }.map { it.ttsText to foldedKana.getValue(it.id) }
                entries.filter { w ->
                    w.k.length >= 2 && !NUMERALS.matches(w.jp) && own.any { (written, reading) -> written.contains(w.jp) && reading.contains(fold(w.k)) }
                }.sortedByDescending { it.jp.length }
            }
        }
        return pool.filter { !bank.parked(it.id) }.take(10)
    }

    /** `examples(w)`: up to three lines; falls back to the stem of a verb or adjective. */
    fun examples(w: VocabWord): WordExamples {
        val exact = lines.filter { it.ttsText.contains(w.jp) && foldedKana.getValue(it.id).contains(fold(w.k)) }
        if (exact.isNotEmpty()) return WordExamples(true, exact.take(3))
        if (!INFLECTING.containsMatchIn(w.jp)) return WordExamples(false, emptyList())
        val jp = w.jp.dropLast(1)
        val k = fold(w.k.dropLast(1))
        return WordExamples(false, lines.filter { it.ttsText.contains(jp) && foldedKana.getValue(it.id).contains(k) }.take(3))
    }

    private fun priority(w: VocabWord, skill: Skill, bank: WordBank, today: String): Int =
        if (bank.due(w.id, skill, today)) 0 else if (bank.review(w.id, skill) != null) 2 else 1

    /** "Meaning" / "Kanji reading" / "Listening": up to ten words, due first, then new, then the rest. */
    fun startDrill(skill: Skill, matches: List<VocabWord>, bank: WordBank, filter: WordFilter, today: String, random: Random): WordDrill? {
        val list = matches.filter { !bank.parked(it.id) && eligible(it, skill) && (filter != WordFilter.DUE || bank.due(it.id, skill, today)) }.shuffled(random)
        val words = list.sortedBy { priority(it, skill, bank, today) }.take(10)
        if (words.isEmpty()) return null
        return assemble(WordDrill(skill, words), random)
    }

    /** "Retry missed": the missed words in the same skill, in the order they were missed. */
    fun retry(d: WordDrill, bank: WordBank, today: String, random: Random): WordDrill? {
        val words = d.misses.sortedBy { priority(it, d.skill, bank, today) }.take(10)
        if (words.isEmpty()) return null
        return assemble(WordDrill(d.skill, words, unit = d.unit), random)
    }

    /** "Practise these words" on an island: a meaning drill of its related words. */
    fun relatedDrill(islandId: String, bank: WordBank, random: Random): WordDrill? {
        val words = related(islandId, bank).shuffled(random)
        if (words.isEmpty()) return null
        return assemble(WordDrill(Skill.MEANING, words, unit = islandId), random)
    }

    /** Four shuffled options: the answer and three from the same level with another spelling and reading. */
    fun assemble(d: WordDrill, random: Random): WordDrill {
        val w = d.word ?: return d
        val answer = answerOf(w, d.skill)
        val choices = LinkedHashSet<String>().apply { add(answer) }
        for (x in entries.filter { it.level == w.level && it.jp != w.jp && it.k != w.k && eligible(it, d.skill) }.shuffled(random)) {
            if (choices.size == 4) break
            choices.add(answerOf(x, d.skill))
        }
        return d.copy(options = choices.toList().shuffled(random), answer = answer, choice = null, heard = false, review = null)
    }

    /**
     * Picks option [index]. Returns null when answering is not allowed (already answered, finished,
     * or a listening word not yet heard). The caller persists [WordBank.answer] with the same inputs.
     */
    fun answer(d: WordDrill, index: Int, bank: WordBank, today: String): WordDrill? {
        val w = d.word ?: return null
        if (!d.canAnswer || index !in d.options.indices) return null
        val right = d.options[index] == d.answer
        return d.copy(
            choice = index,
            misses = if (right) d.misses else d.misses + w,
            review = WordBank.nextReview(bank.review(w.id, d.skill), right, today),
        )
    }

    /** "Next word" / "Finish". */
    fun next(d: WordDrill, random: Random): WordDrill = if (!d.answered) d else assemble(d.copy(at = d.at + 1, choice = null), random)

    companion object {
        private val NUMERALS = Regex("^[一二三四五六七八九十百千]+$")
        private val INFLECTING = Regex("[一-龯][うくぐすつぬぶむるい]$")
        const val PER_PAGE = 12
        const val NONE_DUE = "No words due in this skill. Try another skill or choose In rotation."
    }
}
