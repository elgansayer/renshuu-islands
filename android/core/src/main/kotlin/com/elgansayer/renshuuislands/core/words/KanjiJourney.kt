package com.elgansayer.renshuuislands.core.words

import kotlinx.serialization.json.JsonObject
import kotlin.random.Random

/** The "Collection" filter of the character list. */
enum class KanjiSource(val key: String, val label: String) {
    PATH("path", "All characters"), STARTER("starter", "Start here"), MISSED("missed", "Exam mistakes"),
    DUE("due", "Review due"), NEW("new", "New"), KNOWN("known", "Unlocked"), SET("set", "This selection");
}

/** Screen state of the kanji journey (`ui.kanjiPage`). Only [KanjiBank] is saved. */
data class KanjiPage(
    val source: KanjiSource = KanjiSource.PATH,
    val level: String = "all",
    val query: String = "",
    val page: Int = 0,
    val set: List<String> = emptyList(),
    val title: String = "",
    /** Character being studied, or null for the list. */
    val current: String? = null,
    /** Index of the practice word in the character's words. */
    val word: Int = 0,
    val linePage: Int = 0,
    val wordPage: Int = 0,
    val q: KanjiQuestion? = null,
    /** Characters of a finished set (completion screen), or null. */
    val complete: List<String>? = null,
) {
    /** A narrowed view: an explicit selection or exam mistakes. */
    val focus: Boolean get() = source == KanjiSource.SET || source == KanjiSource.MISSED
}

data class KanjiMove(val page: KanjiPage, val bank: KanjiBank, val toast: String? = null)

/** The hub's feature card: the suggested character and why. */
data class KanjiNext(val key: String?, val kicker: String)

/** kanji.js page actions as pure transitions over the screen state and the saved bank. */
class KanjiJourney(val index: KanjiIndex) {
    /** Folded `[char, cue, ...each word's jp, kana, meaning]` for the search box. */
    private val searchText: Map<String, String> = index.cues.keys.associateWith { k ->
        JapaneseText.fold((listOf(k, index.cue(k)) + (index.info(k)?.words ?: emptyList()).flatMap { listOf(it.jp, it.k, it.meaning) }).joinToString(" "))
    }

    /** The characters of the current collection, level and search (`pool()`). */
    fun pool(page: KanjiPage, bank: KanjiBank, today: String, exams: JsonObject): List<String> {
        val query = JapaneseText.fold(page.query)
        val base = when (page.source) {
            KanjiSource.SET -> page.set
            KanjiSource.MISSED -> index.missed(exams, page.level)
            KanjiSource.STARTER -> index.start
            else -> index.sorted
        }
        return base.filter { k ->
            val i = index.info(k) ?: return@filter false
            if (page.source != KanjiSource.MISSED && page.level != "all" && i.level != page.level) return@filter false
            if (query.isNotEmpty() && searchText[k]?.contains(query) != true) return@filter false
            when (page.source) {
                KanjiSource.DUE -> bank.due(k, today)
                KanjiSource.NEW -> bank.records[k] == null
                KanjiSource.KNOWN -> bank.known(k)
                else -> true
            }
        }
    }

    /** Page clamped to the pool size (`library()`). */
    fun clampPage(page: Int, count: Int): Int = maxOf(0, minOf(page, (count + PER_PAGE - 1) / PER_PAGE - 1))

    /** Empty-list wording of `library()`. */
    fun emptyText(page: KanjiPage): String = when {
        page.source == KanjiSource.DUE && page.query.isEmpty() && page.level == "all" -> "You’re up to date."
        page.source == KanjiSource.MISSED && page.query.isEmpty() -> "No recent mistakes with kanji at this level."
        else -> "No matches here. Change the level or filter."
    }

    fun next(bank: KanjiBank, today: String, exams: JsonObject): KanjiNext {
        val qs = bank.session
        val missed = index.missed(exams, "all")
        val key = qs?.keys?.getOrNull(qs.at)
            ?: index.sorted.firstOrNull { bank.due(it, today) }
            ?: missed.firstOrNull { !bank.known(it) }
            ?: index.sorted.firstOrNull { !bank.known(it) }
        val kicker = when {
            qs != null -> "Your current set"
            key == null -> "All characters unlocked"
            bank.due(key, today) -> "Review due"
            key in missed -> "From a missed question"
            else -> "Up next"
        }
        return KanjiNext(key, kicker)
    }

    /** Opens a character (`choose`). [wordIndex] picks the practice word. */
    fun choose(page: KanjiPage, bank: KanjiBank, k: String, wordIndex: Int? = null): KanjiMove {
        val data = index.info(k) ?: return KanjiMove(page, bank)
        var word = if (wordIndex != null && wordIndex in data.words.indices) wordIndex else 0
        if (wordIndex == null && page.set.size > 1 && page.source == KanjiSource.SET) {
            val i = data.words.indexOfFirst { it.jp == page.set.joinToString("") }
            if (i >= 0) word = i
        }
        return KanjiMove(
            page.copy(current = k, word = word, linePage = 0, wordPage = 0, q = null, complete = null),
            bank.copy(last = k),
        )
    }

    /** A focused list (`listFrom`): a word's, line's or question's characters. One character opens directly. */
    fun listFrom(bank: KanjiBank, selected: List<String>, title: String): KanjiMove {
        val page = KanjiPage(set = selected, title = title, source = KanjiSource.SET)
        return if (selected.size == 1) choose(page, bank, selected[0]) else KanjiMove(page, bank)
    }

    /** Exam entry (`missed`): characters from recent mistakes at [level]. */
    fun fromMistakes(level: String): KanjiPage =
        KanjiPage(level = level.takeIf { it in index.levels } ?: "all", source = KanjiSource.MISSED, title = "From exam mistakes")

    /** "Review n" / "From mistakes" on the hub (`filter`). */
    fun filter(page: KanjiPage, source: KanjiSource): KanjiPage = page.copy(source = source, level = "all", title = "", page = 0, query = "")

    fun begin(page: KanjiPage, bank: KanjiBank, keys: List<String>): KanjiMove {
        val five = keys.take(5)
        if (five.isEmpty()) return KanjiMove(page, bank, "Choose a collection with characters first.")
        return choose(page, bank.copy(session = KanjiSession(five, 0)), five[0])
    }

    /** "Learn up to 5": due characters, then unknown ones from exam mistakes, then the learning order. */
    fun start(page: KanjiPage, bank: KanjiBank, today: String, exams: JsonObject): KanjiMove {
        val order = LinkedHashSet<String>().apply {
            addAll(index.sorted.filter { bank.due(it, today) })
            addAll(index.missed(exams, "all").filter { !bank.known(it) })
            addAll(index.sorted.filter { !bank.known(it) })
        }
        return begin(page, bank, order.toList())
    }

    /** "Study up to 5" from the current list: due or locked characters first. */
    fun batch(page: KanjiPage, bank: KanjiBank, today: String, exams: JsonObject): KanjiMove {
        val use = pool(page, bank, today, exams)
        val next = use.filter { bank.due(it, today) || !bank.known(it) }
        return begin(page, bank, next.ifEmpty { use })
    }

    fun continueSet(page: KanjiPage, bank: KanjiBank): KanjiMove {
        val s = bank.session ?: return KanjiMove(page, bank)
        return choose(page, bank, s.keys[s.at])
    }

    /** "Retry missed" on the completion screen. */
    fun again(page: KanjiPage, bank: KanjiBank): KanjiMove = begin(page, bank, (page.complete ?: emptyList()).filter { !bank.known(it) })

    /** The session, if the character on screen is its current one. */
    fun sessionPart(page: KanjiPage, bank: KanjiBank): KanjiSession? = bank.session?.takeIf { it.keys.getOrNull(it.at) == page.current }

    /** Next character in the set, or the completion screen after the last one. */
    fun advance(page: KanjiPage, bank: KanjiBank): KanjiMove {
        val r = bank.session
        if (r == null || r.keys.getOrNull(r.at) != page.current) return KanjiMove(page.copy(q = null), bank)
        val at = r.at + 1
        if (at < r.keys.size) return choose(page, bank.copy(session = r.copy(at = at)), r.keys[at])
        return KanjiMove(page.copy(current = null, q = null, complete = r.keys), bank.copy(session = null))
    }

    fun markKnown(page: KanjiPage, bank: KanjiBank, today: String): KanjiMove {
        val k = page.current ?: return KanjiMove(page, bank)
        return KanjiMove(page, bank.grade(k, correct = true, manual = true, today = today), "Marked known. You can relearn this character at any time.")
    }

    /** "Learn again": locks the character until both checks pass. */
    fun reset(page: KanjiPage, bank: KanjiBank, today: String): KanjiMove {
        val k = page.current ?: return KanjiMove(page, bank)
        return KanjiMove(page, bank.grade(k, correct = false, manual = false, today = today))
    }

    /** "Check reading & spelling". */
    fun check(page: KanjiPage, random: Random): KanjiPage {
        val k = page.current ?: return page
        return page.copy(q = index.question(k, page.word, KanjiStep.READ, random) ?: return page)
    }

    /** "Check spelling" after a correct reading. */
    fun spell(page: KanjiPage, random: Random): KanjiPage {
        val q = page.q ?: return page
        val k = page.current ?: return page
        if (q.step != KanjiStep.READ || !q.correct) return page
        return page.copy(q = index.question(k, page.word, KanjiStep.SPELL, random) ?: return page)
    }

    /** A wrong answer at either step locks the character; a right spelling grades a pass. */
    fun answer(page: KanjiPage, bank: KanjiBank, choice: Int, today: String): KanjiMove {
        val q = page.q ?: return KanjiMove(page, bank)
        val k = page.current ?: return KanjiMove(page, bank)
        if (q.choice != null || choice !in q.options.indices) return KanjiMove(page, bank)
        val next = page.copy(q = q.copy(choice = choice))
        return when {
            q.options[choice] != q.answer -> KanjiMove(next, bank.grade(k, correct = false, manual = false, today = today))
            q.step == KanjiStep.SPELL -> KanjiMove(next, bank.grade(k, correct = true, manual = false, today = today))
            else -> KanjiMove(next, bank)
        }
    }

    /** "Kanji list": back to the hub with the same filters. */
    fun list(page: KanjiPage): KanjiPage = page.copy(current = null, complete = null, q = null)

    companion object {
        const val PER_PAGE = 12
        const val WORDS_PER_PAGE = 4
        const val LINES_PER_PAGE = 3
    }
}
