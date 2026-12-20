package com.elgansayer.renshuuislands.core.content

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/** Shared, lenient JSON configuration. Unknown keys are kept in [raw] fields, never dropped. */
val RiJson: Json = Json {
    ignoreUnknownKeys = true
    isLenient = false
    explicitNulls = false
    encodeDefaults = true
}

fun JsonObject.str(key: String): String? = (this[key] as? JsonPrimitive)?.takeIf { it.isString }?.content
fun JsonObject.int(key: String): Int? = (this[key] as? JsonPrimitive)?.takeIf { !it.isString }?.intOrNull
fun JsonObject.bool(key: String): Boolean? = (this[key] as? JsonPrimitive)?.takeIf { !it.isString }?.booleanOrNull
fun JsonObject.obj(key: String): JsonObject? = this[key] as? JsonObject
fun JsonObject.arr(key: String): JsonArray? = this[key] as? JsonArray
fun JsonElement?.asStringOrNull(): String? = (this as? JsonPrimitive)?.contentOrNull

/** One word of a sentence. `tts` is the authored spoken form; never derive it from `kana`. */
data class Token(
    val kana: String,
    val meaning: String,
    val romaji: String,
    val tts: String,
    val pos: String,
) {
    companion object {
        fun from(o: JsonObject) = Token(
            kana = o.str("kana") ?: "",
            meaning = o.str("meaning") ?: "",
            romaji = o.str("romaji") ?: "",
            tts = o.str("tts") ?: (o.str("kana") ?: ""),
            pos = o.str("pos") ?: "",
        )
    }
}

/**
 * A lesson line. [ttsText] is the authored Japanese speech string (kanji and kana as written by
 * the course compiler). Display kana comes from [tokens]. Optional legacy fields stay in [raw].
 */
data class Sentence(
    val id: String,
    val islandId: String,
    val level: String,
    val ttsText: String,
    val english: String,
    val tokens: List<Token>,
    val blankIndex: Int?,
    val distractors: List<String>,
    val patternNote: String?,
    val end: String?,
    val custom: Boolean = false,
    val raw: JsonObject = JsonObject(emptyMap()),
    /** Precomputed display kana and romaji when tokens are loaded lazily. */
    val kanaText: String? = null,
    val romajiText: String? = null,
) {
    /**
     * Spaced kana as the web app shows it: app.js `kana(s)` joins token kana with spaces and adds
     * the line's ending, else the ？/！ that ends ttsText, else 。.
     */
    val kana: String get() = kanaText ?: kana(spacing = true)

    /** Kana with or without the spaces between words (web `settings.spacing`). */
    fun kana(spacing: Boolean): String {
        if (kanaText != null) return if (spacing) kanaText else kanaText.replace(" ", "")
        return tokens.joinToString(if (spacing) " " else "") { it.kana } + ending
    }

    /** Sentence-final mark used after the kana (web: `s.end || ttsText ending ？！!? || '。'`). */
    val ending: String get() = end?.takeIf { it.isNotEmpty() } ?: Regex("[？！!?]$").find(ttsText)?.value ?: "。"
    val romaji: String get() = romajiText ?: tokens.joinToString(" ") { it.romaji }

    companion object {
        fun from(o: JsonObject, custom: Boolean = false) = Sentence(
            id = o.str("id") ?: error("sentence without id"),
            islandId = o.str("islandId") ?: error("sentence without islandId: ${o.str("id")}"),
            level = o.str("level") ?: "",
            ttsText = o.str("ttsText") ?: "",
            english = o.str("english") ?: "",
            tokens = o.arr("tokens")?.mapNotNull { (it as? JsonObject)?.let(Token::from) } ?: emptyList(),
            blankIndex = o.int("blankIndex"),
            distractors = o.arr("distractors")?.mapNotNull { it.asStringOrNull() } ?: emptyList(),
            patternNote = o.str("patternNote"),
            end = o.str("end"),
            custom = custom,
            raw = o,
        )
    }
}

/** A course unit ("island"). Course islands have track "course"; legacy ones "personal" or "jlpt". */
data class Island(
    val id: String,
    val name: String,
    val kana: String,
    val description: String,
    val level: String,
    val track: String,
    val number: Int?,
    val color: String,
    val icon: String,
    val topic: String?,
    val grammar: String?,
    val custom: Boolean = false,
    val raw: JsonObject = JsonObject(emptyMap()),
) {
    val isCourse: Boolean get() = track == "course"

    companion object {
        fun from(o: JsonObject, custom: Boolean = false) = Island(
            id = o.str("id") ?: error("island without id"),
            name = o.str("name") ?: "",
            kana = o.str("kana") ?: "",
            description = o.str("description") ?: "",
            level = o.str("level") ?: "",
            track = o.str("track") ?: if (custom) "personal" else "course",
            number = o.int("number"),
            color = o.str("color") ?: "#adc788",
            icon = o.str("icon") ?: "sun",
            topic = o.str("topic"),
            grammar = o.str("grammar"),
            custom = custom,
            raw = o,
        )
    }
}

/** A comprehension question (questions, later, context, probe, reverse and exam items share it). */
data class Question(
    val kind: String,
    val written: String,
    val reading: String,
    val english: String,
    val ask: String,
    val options: List<String>,
    val why: String,
    val raw: JsonObject,
) {
    /** In the reference data the first option is the correct one; display order is shuffled. */
    val answer: String get() = options.firstOrNull() ?: ""

    companion object {
        fun from(o: JsonObject) = Question(
            kind = o.str("kind") ?: "",
            written = o.str("written") ?: "",
            reading = o.str("reading") ?: "",
            english = o.str("english") ?: "",
            ask = o.str("ask") ?: "",
            options = o.arr("options")?.mapNotNull { it.asStringOrNull() } ?: emptyList(),
            why = o.str("why") ?: "",
            raw = o,
        )
    }
}

fun JsonElement.objects(): List<JsonObject> = (this as? JsonArray)?.mapNotNull { it as? JsonObject } ?: emptyList()
fun JsonObject.questions(key: String): List<Question> = this[key]?.objects()?.map(Question::from) ?: emptyList()
fun JsonObject.question(key: String): Question? = obj(key)?.let(Question::from)
fun parseObject(text: String): JsonObject = RiJson.parseToJsonElement(text).jsonObject
fun parseArray(text: String): JsonArray = RiJson.parseToJsonElement(text).jsonArray
fun JsonElement.primitiveString(): String = jsonPrimitive.content
