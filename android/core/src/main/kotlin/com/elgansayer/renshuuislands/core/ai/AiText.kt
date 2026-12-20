package com.elgansayer.renshuuislands.core.ai

import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.doubleOrNull
import java.text.Normalizer

/**
 * A failure the learner can read. The message is always one of this package's fixed sentences:
 * it never contains an API key, a URL or query, or any part of a provider's response body.
 */
class AiFailure(message: String, val kind: Kind = Kind.RESPONSE, val retryable: Boolean = false) : Exception(message) {
    enum class Kind {
        /** No current consent or no key: nothing was sent. */
        NOT_ALLOWED,
        /** The learner's own input was empty, too long or not kana. Nothing was sent. */
        INPUT,
        /** No connection, timeout, or the provider refused or failed. */
        PROVIDER,
        /** The reply could not be used as study data. */
        RESPONSE,
    }
}

/**
 * Text rules of engine.js 6-7 and 460-475, 510-515 (`visible`, `kanaText`, `hidden`, `userText`):
 * visible text never contains kanji or markup; only hidden speech text may use kanji.
 */
object AiText {
    /** ECMAScript `\s` (WhiteSpace and LineTerminator), so trimming and matching follow the web. */
    const val JS_SPACE = "\\t\\n\\u000B\\f\\r \\u00A0\\u1680\\u2000-\\u200A\\u2028\\u2029\\u202F\\u205F\\u3000\\uFEFF"

    /** engine.js 5 and app.js 7 `HAN`. */
    val HAN = Regex("\\p{sc=Han}")

    /** engine.js 6 `kana`: the characters a kana-only AI field may contain. */
    val ENGINE_KANA = Regex("^[\\p{sc=Hiragana}\\p{sc=Katakana}$JS_SPACE\u30FC\u301C\u3002\u3001\uFF01\uFF1F\u30FB\u300C\u300D\u300E\u300F\uFF08\uFF09\u2026!?.,\\-]+$")

    /**
     * app.js 8 `KANA`, with the backup normaliser's whitespace (WebNormaliser `KANA`), so anything
     * this accepts also survives `WebNormaliser.normalise`.
     */
    val APP_KANA = Regex("^[\\p{sc=Hiragana}\\p{sc=Katakana}\u30FC\u30FB\u3002\u3001\uFF01\uFF1F?!\u2026\\s]+$")

    private val HAS_KANA = Regex("[\\p{sc=Hiragana}\\p{sc=Katakana}]")
    private val TRIM = Regex("^[$JS_SPACE]+|[$JS_SPACE]+$")
    private val MARKUP = Regex("[<>{}]")

    const val FORMAT = "The AI response did not meet the kana-only format. Please try again."
    const val OUTSIDE_KANA = "The AI returned Japanese text outside kana. Please try again."
    const val BAD_AUDIO_TEXT = "The AI response has invalid audio text. Please try again."

    /** JavaScript `String.prototype.trim`. */
    fun jsTrim(value: String): String = value.replace(TRIM, "")

    /** A JSON string value, or null for anything else (numbers, objects, null, missing). */
    fun string(value: JsonElement?): String? = (value as? JsonPrimitive)?.takeIf { it.isString }?.content

    /** JavaScript truthiness of a JSON value. */
    fun truthy(value: JsonElement?): Boolean = when (value) {
        null, JsonNull -> false
        is JsonPrimitive -> when {
            value.isString -> value.content.isNotEmpty()
            value.booleanOrNull != null -> value.booleanOrNull!!
            else -> value.doubleOrNull?.let { it != 0.0 && !it.isNaN() } ?: true
        }
        else -> true
    }

    /** engine.js 460 `visible`: plain English or kana, no kanji, no markup, at most [max] characters. */
    fun visible(value: JsonElement?, max: Int = 1000): String = visible(string(value), max)

    fun visible(value: String?, max: Int = 1000): String {
        if (value == null || jsTrim(value).isEmpty() || value.length > max || HAN.containsMatchIn(value) || MARKUP.containsMatchIn(value)) throw AiFailure(FORMAT)
        return Normalizer.normalize(jsTrim(value), Normalizer.Form.NFC)
    }

    /** engine.js 465 `kanaText`: visible text written only in kana (and punctuation). */
    fun kanaText(value: JsonElement?, max: Int): String {
        val result = visible(value, max)
        if (!ENGINE_KANA.matches(result) || !HAS_KANA.containsMatchIn(result)) throw AiFailure(OUTSIDE_KANA)
        return result
    }

    /** engine.js 471 `hidden`: speech text (kanji allowed), never shown, at most 1200 characters. */
    fun hidden(value: JsonElement?): String {
        val s = string(value)
        if (s == null || jsTrim(s).isEmpty() || s.length > 1200 || s.contains('<') || s.contains('>')) throw AiFailure(BAD_AUDIO_TEXT)
        return jsTrim(s)
    }

    /** engine.js 510 `userText`: the learner's own text, checked before anything is sent. */
    fun userText(value: String?, limit: Int): String {
        if (value == null || jsTrim(value).isEmpty()) throw AiFailure("Enter some text first.", AiFailure.Kind.INPUT)
        if (value.length > limit) throw AiFailure("Please use a shorter excerpt (up to $limit characters).", AiFailure.Kind.INPUT)
        return jsTrim(value)
    }
}
