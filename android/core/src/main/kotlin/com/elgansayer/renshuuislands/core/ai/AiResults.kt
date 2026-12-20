package com.elgansayer.renshuuislands.core.ai

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.doubleOrNull
import kotlin.math.floor

/** A coach line (engine.js 515 `line`): kana to show, hidden speech text, English and a note. */
data class CoachLine(val kana: String, val ttsText: String, val english: String, val note: String)

data class GeneratedToken(val kana: String, val romaji: String, val pos: String, val meaning: String, val tts: String)

data class GeneratedSentence(
    val english: String,
    val level: String,
    val ttsText: String,
    val blankIndex: Int,
    val distractors: List<String>,
    val patternNote: String,
    val tokens: List<GeneratedToken>,
)

data class GeneratedIsland(val name: String, val kana: String, val description: String, val sentences: List<GeneratedSentence>)

/** Validation of AI replies, ported from engine.js 476-488, 515, 531, 536 and 543. */
object AiResults {
    private fun field(o: JsonElement?, key: String): JsonElement? = (o as? JsonObject)?.get(key)

    /** engine.js 515 `line`. */
    fun line(value: JsonElement?): CoachLine = CoachLine(
        kana = AiText.kanaText(field(value, "kana"), 1000),
        ttsText = AiText.hidden(field(value, "ttsText")),
        english = AiText.visible(field(value, "english"), 1000),
        note = if (AiText.truthy(field(value, "note"))) AiText.visible(field(value, "note"), 700) else "",
    )

    /** engine.js 531: the mnemonic text. */
    fun mnemonic(data: JsonElement): String = AiText.visible(field(data, "mnemonic"), 900)

    /** engine.js 536: up to ten corrections. */
    fun coach(data: JsonElement): List<CoachLine> {
        val list = field(data, "corrections") as? JsonArray
        if (list == null || list.size > 10) throw AiFailure("The AI returned invalid coaching feedback. Please try again.")
        return list.map(::line)
    }

    /** Native: questions about a topic, 1 to 20, as lines without notes. */
    fun questions(data: JsonElement): List<CoachLine> {
        val list = field(data, "questions") as? JsonArray
        if (list == null || list.isEmpty() || list.size > 20) throw AiFailure("The AI returned no usable questions. Please try again.")
        return list.map { q ->
            CoachLine(
                kana = AiText.kanaText(field(q, "kana"), 400),
                ttsText = AiText.hidden(field(q, "ttsText")),
                english = AiText.visible(field(q, "english"), 400),
                note = "",
            )
        }
    }

    /**
     * Native: one translated batch of the learner's list. The reply must hold one sentence per
     * line; a question keeps a question mark so "Answer the questions" can pair it.
     */
    fun translatedBatch(data: JsonElement?, lines: List<AiPrompts.ListLine>): GeneratedIsland {
        val island = island(data)
        if (island.sentences.size != lines.size) throw AiFailure("The AI returned a different number of sentences. Please try again.")
        val sentences = island.sentences.mapIndexed { i, s ->
            val english = s.english.removePrefix("[question]").trim().ifEmpty { lines[i].text }
            s.copy(english = if (lines[i].question && !english.endsWith("?")) "$english?" else english)
        }
        return island.copy(sentences = sentences)
    }

    /** engine.js 543: one reply turn. */
    fun chat(data: JsonElement): CoachLine = line(data)

    private fun integer(value: JsonElement?): Int? {
        val p = value as? JsonPrimitive ?: return null
        if (p.isString) return null
        val d = p.doubleOrNull ?: return null
        return if (d.isFinite() && d == floor(d) && kotlin.math.abs(d) < Int.MAX_VALUE) d.toInt() else null
    }

    /** engine.js 476 `normalizeIsland`. */
    fun island(data: JsonElement?): GeneratedIsland {
        val sentences = field(data, "sentences") as? JsonArray
        if (sentences == null || sentences.size < 1 || sentences.size > 20) throw AiFailure("The AI returned an incomplete island. Please try again.")
        val name = AiText.visible(field(data, "name"), 80)
        val kana = AiText.kanaText(field(data, "kana"), 80)
        val description = AiText.visible(field(data, "description"), 300)
        return GeneratedIsland(name, kana, description, sentences.map(::sentence))
    }

    private fun sentence(s: JsonElement): GeneratedSentence {
        val rawTokens = field(s, "tokens") as? JsonArray
        if (rawTokens == null || rawTokens.size < 1 || rawTokens.size > 30) throw AiFailure("The AI returned an incomplete sentence. Please try again.")
        val tokens = rawTokens.map { t ->
            GeneratedToken(
                kana = AiText.kanaText(field(t, "kana"), 120),
                romaji = AiText.visible(field(t, "romaji"), 160),
                pos = AiText.visible(field(t, "pos"), 40),
                meaning = AiText.visible(field(t, "meaning"), 200),
                tts = AiText.hidden(field(t, "tts")),
            )
        }
        val blank = integer(field(s, "blankIndex"))
        if (blank == null || blank < 0 || blank >= tokens.size) throw AiFailure("The AI returned an invalid drill. Please try again.")
        val rawDistractors = field(s, "distractors") as? JsonArray
        if (rawDistractors == null || rawDistractors.size != 3) throw AiFailure("The AI returned an incomplete drill. Please try again.")
        val distractors = rawDistractors.map { AiText.kanaText(it, 120) }
        if ((distractors + tokens[blank].kana).toSet().size != 4) throw AiFailure("The AI returned duplicate drill answers. Please try again.")
        val level = AiText.string(field(s, "level"))?.takeIf { it in AiPrompts.LEVELS } ?: "N5"
        return GeneratedSentence(
            english = AiText.visible(field(s, "english"), 400),
            level = level,
            ttsText = AiText.hidden(field(s, "ttsText")),
            blankIndex = blank,
            distractors = distractors,
            patternNote = AiText.visible(field(s, "patternNote"), 500),
            tokens = tokens,
        )
    }
}
