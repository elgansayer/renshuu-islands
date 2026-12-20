package com.elgansayer.shimasanpo.core.ai

import com.elgansayer.shimasanpo.core.backup.BackupException
import com.elgansayer.shimasanpo.core.backup.UserState
import com.elgansayer.shimasanpo.core.backup.WebNormaliser
import com.elgansayer.shimasanpo.core.content.Sentence
import com.elgansayer.shimasanpo.core.content.Token
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray

/**
 * Changes the Coach and Lab make to the learner's saved state, ported from app.js 656
 * (`addGenerated`), 657 (`addManual`), 783-784 (`save-mnemonic`, `ai-mnemonic`) and 585 (`vocab`).
 * Every sentence is passed through the backup normaliser's own validator, so what is saved here
 * survives `WebNormaliser.normalise` unchanged and stays readable by the website.
 */
object AiIslands {
    private const val MAX_ISLANDS = 300
    private const val MAX_SENTENCES = 5000
    private val PARTICLES = listOf("は", "を", "に", "で", "が", "と")
    private const val UNUSABLE = "The generated content could not be used. Please try again."

    data class Added(val state: UserState, val islandId: String, val count: Int)
    data class AddedLine(val state: UserState, val sentenceId: String, val islandId: String)

    /** A web-style ID suffix: base-36 time, a dash and four random base-36 characters. */
    fun idSeed(nowMs: Long, random: kotlin.random.Random = kotlin.random.Random.Default): String =
        java.lang.Long.toString(nowMs, 36) + "-" + (1..4).joinToString("") { java.lang.Long.toString(random.nextLong(36), 36) }

    private fun ids(s: UserState): Set<String> =
        (s.customIslands + s.customSentences).mapNotNull { (it["id"] as? JsonPrimitive)?.content }.toSet()

    /** app.js 656 `addGenerated`: a new personal island, made the active island. */
    fun addGenerated(state: UserState, island: GeneratedIsland, idSeed: String): Added {
        if (state.customIslands.size >= MAX_ISLANDS) throw AiFailure("You have reached the limit of $MAX_ISLANDS personal islands.", AiFailure.Kind.INPUT)
        val room = MAX_SENTENCES - state.customSentences.size
        if (island.sentences.size > room) throw AiFailure("You have room for ${maxOf(0, room)} more personal sentences.", AiFailure.Kind.INPUT)
        val used = ids(state)
        val base = "custom-$idSeed"
        var id = base
        var n = 0
        while (id in used || island.sentences.indices.any { "$id-$it" in used }) id = "$base-${++n}"
        val islandJson = buildJsonObject {
            put("id", id)
            put("name", island.name)
            // The normaliser replaces island kana outside app.js KANA; do it now so a reload changes nothing.
            put("kana", island.kana.replace(Regex("[${AiText.JS_SPACE}]"), " ").takeIf { it.isNotBlank() && AiText.APP_KANA.matches(it) } ?: "わたしの しま")
            put("description", island.description.ifEmpty { "Words for your world." })
            put("icon", "leaf")
            put("color", "#9dbb8d")
            put("track", "personal")
            put("level", island.sentences.firstOrNull()?.level ?: "N5")
        }
        val sentenceIds = HashSet<String>(used)
        val sentences = island.sentences.mapIndexed { i, s ->
            val raw = buildJsonObject {
                put("id", "$id-$i")
                put("islandId", id)
                put("english", s.english)
                put("ttsText", s.ttsText)
                put("blankIndex", s.blankIndex)
                put("distractors", JsonArray(s.distractors.map(::JsonPrimitive)))
                put("patternNote", s.patternNote)
                putJsonArray("tokens") {
                    s.tokens.forEach { t ->
                        addJsonObject { put("kana", t.kana); put("romaji", t.romaji); put("pos", t.pos); put("meaning", t.meaning); put("tts", t.tts) }
                    }
                }
                put("level", s.level)
            }
            validated(raw, id, sentenceIds)
        }
        val settings = JsonObject(
            state.settings + mapOf(
                "levelFilter" to JsonPrimitive("all"),
                "deckFocus" to JsonPrimitive("learning"),
                "listeningStage" to JsonPrimitive(1),
            ),
        )
        val next = state.copy(
            customIslands = state.customIslands + islandJson,
            customSentences = state.customSentences + sentences,
            activeIslandId = id,
            settings = settings,
            tab = "shadow",
        )
        return Added(next, id, sentences.size)
    }

    private fun JsonObject.str(key: String): String? = (this[key] as? JsonPrimitive)?.content

    /** Removes a personal island and its sentences: the island screen's delete, and a reported AI island. */
    fun removeIsland(state: UserState, islandId: String): UserState = state.copy(
        customIslands = state.customIslands.filter { it.str("id") != islandId },
        customSentences = state.customSentences.filter { it.str("islandId") != islandId },
    )

    /** What a report about a personal island carries: its name, then each line's Japanese and English. */
    fun reportText(state: UserState, islandId: String): String? {
        val island = state.customIslands.firstOrNull { it.str("id") == islandId } ?: return null
        val lines = state.customSentences.filter { it.str("islandId") == islandId }
            .map { line -> listOfNotNull(line.str("ttsText"), line.str("english")).joinToString(" | ") }
        return (listOf(island.str("name").orEmpty()) + lines).joinToString("\n")
    }

    /** The web toast after `addGenerated`. */
    fun readyMessage(count: Int): String = "Your island is ready. $count new sentences to make yours."

    /**
     * app.js 657 `addManual`, used by `coach-add`: one sentence added to the active island (or to
     * "My own words" when the active island is Saved). [activeIslandLevel] is the active island's
     * level; anything outside N5-N2 becomes N5.
     */
    fun addManual(
        state: UserState,
        english: String,
        text: String,
        roman: String = "",
        note: String = "",
        tts: String = "",
        activeIslandLevel: String?,
        idSeed: String,
    ): AddedLine {
        val stripped = AiText.jsTrim(text).replace(Regex("[。！？!?]+$"), "")
        val parts = stripped.split(Regex("[${AiText.JS_SPACE}]+")).filter { it.isNotEmpty() }
        // app.js KANA uses JavaScript `\s`, so an ideographic space between words is accepted.
        if (AiText.jsTrim(english).isEmpty() || parts.isEmpty() || !AiText.APP_KANA.matches(stripped.replace(Regex("[${AiText.JS_SPACE}]"), " "))) {
            throw AiFailure("Enter an English meaning and Japanese written only in kana.", AiFailure.Kind.INPUT)
        }
        if (AiText.HAN.containsMatchIn(english + roman + note)) throw AiFailure("Visible Japanese must use kana only.", AiFailure.Kind.INPUT)
        if (state.customSentences.size >= MAX_SENTENCES) throw AiFailure("You have room for 0 more personal sentences.", AiFailure.Kind.INPUT)

        var islands = state.customIslands
        var target = state.activeIslandId
        if (target == "saved") {
            if (islands.none { (it["id"] as? JsonPrimitive)?.content == "my-words" }) {
                if (islands.size >= MAX_ISLANDS) throw AiFailure("You have reached the limit of $MAX_ISLANDS personal islands.", AiFailure.Kind.INPUT)
                islands = islands + buildJsonObject {
                    put("id", "my-words"); put("name", "My own words"); put("kana", "わたしの ことば")
                    put("description", "Sentences for the things you want to say."); put("icon", "leaf"); put("color", "#9dbb8d")
                    put("track", "personal"); put("level", "Mixed")
                }
            }
            target = "my-words"
        }
        val rs = AiText.jsTrim(roman).split(Regex("[${AiText.JS_SPACE}]+"))
        val eng = AiText.jsTrim(english)
        val tokens = parts.mapIndexed { i, k ->
            buildJsonObject {
                put("kana", k)
                put("romaji", if (rs.size == parts.size) rs[i] else "")
                put("pos", "word")
                put("meaning", if (parts.size == 1) eng else "Your phrase")
                put("tts", when (k) { "は" -> "わ"; "を" -> "お"; else -> k })
            }
        }
        var idx = parts.indexOfFirst { it in PARTICLES }
        if (idx < 0) idx = parts.lastIndex
        val alternatives: MutableList<String> = if (parts[idx] in PARTICLES) PARTICLES.filter { it != parts[idx] }.take(3).toMutableList()
        else listOf("わかります", "ちがいます", "おねがいします").filter { it != parts[idx] }.toMutableList()
        while (alternatives.size < 3) alternatives += "すみません"
        val level = activeIslandLevel?.takeIf { it in AiPrompts.LEVELS } ?: "N5"
        val id = "sentence-$idSeed"
        val raw = buildJsonObject {
            put("id", id); put("islandId", target); put("level", level); put("english", eng)
            put("ttsText", tts.ifEmpty { stripped.replace(Regex("[${AiText.JS_SPACE}]"), "") + "。" })
            put("blankIndex", idx)
            put("distractors", JsonArray(alternatives.distinct().map(::JsonPrimitive)))
            put("patternNote", note.ifEmpty { "Your own sentence. Listen, then say it in your own voice." })
            put("tokens", JsonArray(tokens))
        }
        val sentence = validated(raw, target, HashSet(ids(state)))
        val favorites = if (state.activeIslandId == "saved") state.favorites + id else state.favorites
        return AddedLine(state.copy(customIslands = islands, customSentences = state.customSentences + sentence, favorites = favorites), id, target)
    }

    /**
     * Native: every coach suggestion becomes a sentence of one new personal island named [name],
     * which becomes the active island. Lines that cannot be used (kanji, no kana) are skipped.
     */
    fun addLines(state: UserState, name: String, lines: List<CoachLine>, level: String?, idSeed: String): Added {
        if (state.customIslands.size >= MAX_ISLANDS) throw AiFailure("You have reached the limit of $MAX_ISLANDS personal islands.", AiFailure.Kind.INPUT)
        if (lines.size > MAX_SENTENCES - state.customSentences.size) throw AiFailure("You have room for ${maxOf(0, MAX_SENTENCES - state.customSentences.size)} more personal sentences.", AiFailure.Kind.INPUT)
        val used = ids(state)
        // The island and every sentence ID it will hold must be new.
        var seed = idSeed
        var n = 0
        while ("custom-$seed" in used || lines.indices.any { "sentence-$seed-$it" in used }) seed = "$idSeed-${++n}"
        val id = "custom-$seed"
        val lvl = level?.takeIf { it in AiPrompts.LEVELS } ?: "N5"
        val island = buildJsonObject {
            put("id", id); put("name", name.take(120)); put("kana", "かいわ の しま")
            put("description", "Corrected sentences from your conversation."); put("icon", "leaf"); put("color", "#9dbb8d")
            put("track", "personal"); put("level", lvl)
        }
        var next = state.copy(customIslands = state.customIslands + island, activeIslandId = id, tab = "shadow")
        var added = 0
        lines.forEachIndexed { i, l ->
            val r = runCatching { addManual(next, l.english, l.kana, "", l.note, l.ttsText, lvl, "$seed-$i") }.getOrNull() ?: return@forEachIndexed
            next = r.state
            added++
        }
        if (added == 0) throw AiFailure(UNUSABLE)
        return Added(next, id, added)
    }

    private fun validated(raw: JsonObject, islandId: String, sentenceIds: MutableSet<String>): JsonObject = try {
        WebNormaliser.validateSentence(raw, setOf(islandId), sentenceIds)
    } catch (_: BackupException) {
        throw AiFailure(UNUSABLE)
    }

    /**
     * app.js 783 `save-mnemonic` (and 784 for AI text): the note for [kana], cut to 2999 characters.
     * Kanji is refused here because the backup normaliser would silently drop the note.
     */
    fun saveMnemonic(state: UserState, kana: String, text: String): UserState {
        if (!AiText.APP_KANA.matches(kana)) throw AiFailure("A note cannot be saved for this word.", AiFailure.Kind.INPUT)
        val note = text.take(2999)
        if (AiText.HAN.containsMatchIn(note)) throw AiFailure("Write your note in English or kana. Kanji cannot be saved here.", AiFailure.Kind.INPUT)
        return state.copy(mnemonics = state.mnemonics + (kana to note))
    }

    /**
     * app.js 585 `vocab()`: the island's words (not particles or punctuation), first occurrence of
     * each kana, words due again (missed on or before [today]) first.
     */
    fun vocab(lines: List<Sentence>, vocabMissed: Map<String, String>, today: String): List<Token> {
        val out = LinkedHashMap<String, Token>()
        lines.forEach { s -> s.tokens.forEach { t -> if (t.pos != "particle" && t.pos != "punct" && t.kana !in out) out[t.kana] = t } }
        fun due(t: Token) = vocabMissed[t.kana]?.let { it <= today } ?: false
        return out.values.sortedByDescending { due(it) }
    }
}
