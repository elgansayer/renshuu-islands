package com.elgansayer.renshuuislands.core.words

import com.elgansayer.renshuuislands.core.content.Sentence
import com.elgansayer.renshuuislands.core.content.objects
import com.elgansayer.renshuuislands.core.support.TestData
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/** The reference word, character, line and paper data, built once for all word tests. */
object WordsFixture {
    val levels = listOf("N5", "N4", "N3", "N2")

    private fun rows(name: String) = TestData.json(name).jsonArray.map { row ->
        val a = row.jsonArray.map { it.jsonPrimitive.content }
        VocabWord(a[0], a[1], a[2], a[3])
    }

    val words: List<VocabWord> by lazy { rows("words") }
    val extra: List<VocabWord> by lazy { rows("extra_words") }
    val sentences: List<Sentence> by lazy { TestData.json("book").jsonObject["sentences"]!!.objects().map { Sentence.from(it) } }

    /** `kana(s)` with spacing on: tokens joined by spaces, then the ending. */
    fun kana(s: Sentence): String = s.tokens.joinToString(" ") { it.kana } + (s.end ?: Regex("[？！!?]$").find(s.ttsText)?.value ?: "。")

    val lines: List<LineRef> by lazy { sentences.map { LineRef(it.id, it.islandId, it.level, it.ttsText, kana(it), it.english) } }
    val cues: Map<String, String> by lazy { TestData.json("characters").jsonObject.mapValues { it.value.jsonPrimitive.content } }
    val papers: Map<String, List<List<kotlinx.serialization.json.JsonObject>>> by lazy {
        TestData.json("papers").jsonObject.mapValues { (_, v) -> v.jsonArray.map { p -> p.jsonArray.map { it.jsonObject } } }
    }
    val vocab: Vocabulary by lazy { Vocabulary(words, lines) }
    val kanji: KanjiIndex by lazy { KanjiIndex(cues, words + extra, lines, papers, levels) }
    val journey: KanjiJourney by lazy { KanjiJourney(kanji) }
    val writing: KanjiWriting by lazy { KanjiWriting(words + extra) }
}
