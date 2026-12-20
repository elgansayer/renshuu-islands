package com.elgansayer.renshuuislands.core.content

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject

/**
 * Validates the bundled reference data before it is packaged or swapped in. Counts describe the
 * reference data (not unique vocabulary or official exam coverage).
 */
object ContentValidator {
    data class Report(val errors: List<String>, val summary: Map<String, Int>)

    fun validate(
        book: JsonObject,
        legacy: JsonObject,
        words: JsonArray,
        characters: JsonObject,
        extraWords: JsonArray,
        papers: JsonObject,
    ): Report {
        val e = ArrayList<String>()
        val x = ContentSchema.Expected
        val units = book.arr("units")?.objects() ?: emptyList<JsonObject>().also { e += "book.units missing" }
        val sentences = book.arr("sentences")?.objects() ?: emptyList<JsonObject>().also { e += "book.sentences missing" }
        val levels = book.arr("levels")?.mapNotNull { it.asStringOrNull() } ?: emptyList()
        if (levels != listOf("N5", "N4", "N3", "N2")) e += "levels are $levels"
        if (units.size != x.ISLANDS) e += "expected ${x.ISLANDS} islands, found ${units.size}"
        if (sentences.size != x.LINES) e += "expected ${x.LINES} lines, found ${sentences.size}"
        val unitIds = units.mapNotNull { it.str("id") }
        if (unitIds.toSet().size != units.size) e += "duplicate or missing island IDs"
        val sentenceIds = sentences.mapNotNull { it.str("id") }
        if (sentenceIds.toSet().size != sentences.size) e += "duplicate or missing line IDs"
        for ((level, n) in x.ISLANDS_PER_LEVEL) {
            val got = units.count { it.str("level") == level }
            if (got != n) e += "level $level expected $n islands, found $got"
        }
        val byIsland = sentences.groupBy { it.str("islandId") }
        val unitSet = unitIds.toSet()
        byIsland.keys.filter { it !in unitSet }.forEach { e += "line island $it is not a course island" }
        units.forEach { u ->
            val n = byIsland[u.str("id")]?.size ?: 0
            if (n != x.LINES_PER_ISLAND) e += "island ${u.str("id")} has $n lines"
        }
        sentences.forEach { s ->
            if (s.str("ttsText").isNullOrBlank()) e += "line ${s.str("id")} has no ttsText"
            if (s.str("english").isNullOrBlank()) e += "line ${s.str("id")} has no English"
            if ((s.arr("tokens")?.size ?: 0) == 0) e += "line ${s.str("id")} has no tokens"
        }
        val questions = units.sumOf { it.arr("questions")?.size ?: 0 }
        val later = units.sumOf { it.arr("later")?.size ?: 0 }
        val context = units.sumOf { it.arr("context")?.size ?: 0 }
        if (questions != x.QUESTIONS) e += "expected ${x.QUESTIONS} questions, found $questions"
        if (later != x.LATER) e += "expected ${x.LATER} later prompts, found $later"
        if (context != x.CONTEXT) e += "expected ${x.CONTEXT} context items, found $context"

        val legacyIslands = legacy.arr("islands")?.objects() ?: emptyList()
        val legacyLines = legacy.arr("sentences")?.objects() ?: emptyList()
        val legacyIslandIds = legacyIslands.mapNotNull { it.str("id") }.toSet()
        legacyIslandIds.filter { it in unitSet }.forEach { e += "legacy island $it duplicates a course island" }
        val allSentenceIds = sentenceIds.toHashSet()
        legacyLines.forEach { s ->
            val id = s.str("id")
            if (id == null || !allSentenceIds.add(id)) e += "legacy line $id is missing or duplicated"
            if (s.str("islandId") !in legacyIslandIds) e += "legacy line $id has unknown island ${s.str("islandId")}"
        }

        if (words.size != x.WORDS) e += "expected ${x.WORDS} word entries, found ${words.size}"
        if (characters.size != x.CHARACTERS) e += "expected ${x.CHARACTERS} character keys, found ${characters.size}"
        if (extraWords.size != x.EXTRA_WORDS) e += "expected ${x.EXTRA_WORDS} extra word entries, found ${extraWords.size}"
        (words + extraWords).forEachIndexed { i, w ->
            val a = w as? JsonArray
            if (a == null || a.size < 4) e += "word entry $i is not [level, written, reading, meaning]"
        }
        val paperLists = papers.values.map { it as? JsonArray ?: JsonArray(emptyList()) }
        val paperCount = paperLists.sumOf { it.size }
        val itemCount = paperLists.sumOf { list -> list.sumOf { (it as? JsonArray)?.size ?: 0 } }
        if (paperCount != x.PAPERS) e += "expected ${x.PAPERS} papers, found $paperCount"
        if (itemCount != x.PAPER_ITEMS) e += "expected ${x.PAPER_ITEMS} paper items, found $itemCount"
        paperLists.flatten().flatMap { (it as? JsonArray)?.objects() ?: emptyList() }.forEachIndexed { i, item ->
            if ((item.arr("options")?.size ?: 0) < 2) e += "paper item $i has fewer than two options"
        }
        return Report(
            e,
            linkedMapOf(
                "islands" to units.size, "lines" to sentences.size, "questions" to questions, "later" to later,
                "context" to context, "legacyIslands" to legacyIslands.size, "legacyLines" to legacyLines.size,
                "papers" to paperCount, "items" to itemCount, "words" to words.size, "characters" to characters.size,
                "extraWords" to extraWords.size,
            ),
        )
    }
}
