package com.elgansayer.renshuuislands.core.backup

import com.elgansayer.renshuuislands.core.content.Island
import com.elgansayer.renshuuislands.core.content.Sentence
import com.elgansayer.renshuuislands.core.content.arr
import com.elgansayer.renshuuislands.core.content.asStringOrNull
import com.elgansayer.renshuuislands.core.content.bool
import com.elgansayer.renshuuislands.core.content.objects
import com.elgansayer.renshuuislands.core.content.str
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject

object ContentIdsBuilder {
    /** dictionary.js: level + '.' + code points of `jp.kana` in base 36 joined with '-'. */
    fun wordId(level: String, jp: String, kana: String): String =
        level + "." + "$jp.$kana".codePoints().toArray().joinToString("-") { Integer.toString(it, 36) }

    fun build(
        courseUnits: List<Island>,
        legacyIslands: List<Island>,
        sentences: Collection<Sentence>,
        coreSentenceIds: Set<String>,
        monologues: JsonArray,
        characters: Set<String>,
        words: JsonArray,
        papers: JsonObject,
    ): ContentIds = ContentIds(
        builtinIslandIds = (courseUnits.map { it.id } + legacyIslands.map { it.id }).toSet(),
        courseUnits = courseUnits.associate { it.id to (it.level to (it.raw.bool("story") == true)) },
        builtinSentenceIds = sentences.map { it.id }.toSet(),
        coreSentenceIds = coreSentenceIds,
        stories = monologues.objects().associate { (it.str("id") ?: "") to (it.arr("lines")?.size ?: 0) },
        kanjiChars = characters,
        wordIds = words.mapNotNull { w ->
            val a = w as? JsonArray ?: return@mapNotNull null
            wordId(a[0].asStringOrNull() ?: return@mapNotNull null, a[1].asStringOrNull() ?: "", a[2].asStringOrNull() ?: "")
        }.toSet(),
        papers = papers.mapValues { (_, v) -> (v as? JsonArray)?.map { (it as? JsonArray)?.size ?: 0 } ?: emptyList() },
    )
}
