package com.elgansayer.shimasanpo.core.builder

import com.elgansayer.shimasanpo.core.backup.BackupException
import com.elgansayer.shimasanpo.core.backup.WebNormaliser
import com.elgansayer.shimasanpo.core.content.Sentence
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.text.Normalizer

/** Kana to romaji, the exact `RIRomanise` the web build embeds (curriculum.mjs `romanise`). */
object Romanise {
    private val table: Map<Char, String> = buildMap {
        for (row in listOf(
            "ぁあぃいぅうぇえぉお a a i i u u e e o o", "かきくけこ ka ki ku ke ko", "がぎぐげご ga gi gu ge go",
            "さしすせそ sa shi su se so", "ざじずぜぞ za ji zu ze zo", "たちつてと ta chi tsu te to",
            "だぢづでど da ji zu de do", "なにぬねの na ni nu ne no", "はひふへほ ha hi fu he ho",
            "ばびぶべぼ ba bi bu be bo", "ぱぴぷぺぽ pa pi pu pe po", "まみむめも ma mi mu me mo",
            "やゆよゃゅょ ya yu yo ya yu yo", "らりるれろ ra ri ru re ro", "わをんゔ wa o n vu", "、。！？ , . ! ?",
        )) {
            val parts = row.split(' ')
            parts[0].forEachIndexed { i, ch -> put(ch, parts[i + 1]) }
        }
    }

    operator fun invoke(str: String): String {
        val hira = buildString { for (c in str) append(if (c in 'ァ'..'ヶ') (c.code - 96).toChar() else c) }
        val seq = ArrayList<String>()
        for (ch in hira) {
            val prev = seq.lastOrNull()
            var syl = table[ch] ?: ch.toString()
            if (ch in "ゃゅょ" && prev != null && prev.endsWith("i")) {
                val p = seq.removeAt(seq.lastIndex)
                syl = p.dropLast(1) + (if (Regex("^(sh|ch|j)i$").matches(prev)) syl.takeLast(1) else syl)
            } else if (ch == 'ー') {
                syl = prev?.takeLast(1) ?: ""
            } else if (ch in "ぁぃぅぇぉ" && prev != null && Regex("[aiueo]$").containsMatchIn(prev)) {
                val p = seq.removeAt(seq.lastIndex)
                syl = p.dropLast(1) + syl
            }
            seq += syl
        }
        return seq.joinToString("").replace(Regex("っ([a-z])"), "$1$1").replace("っ", "")
    }
}

/** Port of `RIBuilder.create` (web/src/builder.js): a personal island from "English | kana | note" lines. */
object IslandBuilder {
    val LEVELS = listOf("N5", "N4", "N3", "N2")
    private val HAN = Regex("\\p{sc=Han}")
    private val KANA = Regex("^[\\p{sc=Hiragana}\\p{sc=Katakana}ー・。、！？?!…\\s]+$")
    private val SYLLABLE = Regex("[\\p{sc=Hiragana}\\p{sc=Katakana}]")
    private val UNSAFE = Regex("[<>\\u0000-\\u001f\\u007f\\u202a-\\u202e\\u2066-\\u2069]")
    private val LATIN_OR_NUMBER = Regex("[\\p{sc=Latin}\\p{N}]")
    const val EXAMPLE = "I take the train. | でんしゃ に のります。\nI get off at Ueno. | うえの で おります。 | で marks the place."

    const val NOTE = "Say this in your own words, then change one detail and try it again."

    data class Result(val island: JsonObject, val sentences: List<JsonObject>)
    /** Kana split into word tiles, the sentence ending and a key for spotting repeats. */
    data class Split(val parts: List<String>, val end: String, val key: String)
    /** The gap of a practice question and its wrong answers. */
    data class Gap(val blankIndex: Int, val distractors: List<String>)
    private data class Row(val english: String, val note: String, val line: Int, val split: Split) {
        val parts get() = split.parts
    }

    private fun cleanName(name: String) = Normalizer.normalize(name, Normalizer.Form.NFKC).trim().replace(Regex("\\s+"), " ").lowercase()
    private fun sentenceKey(kana: String) = Normalizer.normalize(kana, Normalizer.Form.NFKC).replace(Regex("[\\s。、・！？!?…]"), "")
    private fun nfc(s: String) = Normalizer.normalize(s, Normalizer.Form.NFC)

    /** Kana as typed becomes word tiles plus the sentence ending (`splitKana` in builder.js). Shared with island pack import. */
    fun splitKana(reading: String): Split {
        val kana = Normalizer.normalize(reading, Normalizer.Form.NFKC).replace("...", "…").replace(Regex("\\.$"), "。")
        if (!KANA.matches(kana) || !SYLLABLE.containsMatchIn(kana)) throw BackupException("The second column needs Japanese in hiragana or katakana.")
        if (kana.length > 1999) throw BackupException("Shorten the Japanese to fewer than 2,000 characters.")
        val parts = kana.replace(Regex("[。！？!?]+$"), "").trim().replace(Regex("\\s+([。、!?…・])"), "$1").split(Regex("\\s+"))
        if (parts.size > 50 || parts.any { it.length > 250 }) throw BackupException("Use up to 50 words per row, each no longer than 250 characters.")
        if (parts.any { !SYLLABLE.containsMatchIn(it) }) throw BackupException("Join punctuation to the word it belongs to.")
        val end = if (kana.endsWith("?")) "？" else if (kana.endsWith("!")) "！" else "。"
        return Split(parts, end, sentenceKey(kana))
    }

    private fun parseLine(raw: String, line: Int): Row {
        fun fail(message: String): Nothing = throw BackupException("Line $line. $message")
        val cols = raw.split(Regex("[|｜\\t]")).map { nfc(it.trim()) }
        val english = cols.getOrNull(0) ?: ""
        val reading = cols.getOrNull(1) ?: ""
        val note = cols.getOrNull(2) ?: ""
        if (cols.size < 2 || cols.size > 3 || english.isEmpty() || reading.isEmpty()) fail("Use English | kana, followed by an optional third column for a note.")
        if (HAN.containsMatchIn(raw)) fail("Use hiragana or katakana for all Japanese text, including the note.")
        if (cols.any { UNSAFE.containsMatchIn(it) }) fail("Use plain text without angle brackets or control characters.")
        if (!LATIN_OR_NUMBER.containsMatchIn(english)) fail("Put the English meaning first.")
        if (english.length > 500 || note.length > 1000) fail("Keep the English within 500 characters and the note within 1,000.")
        val split = try { splitKana(reading) } catch (e: BackupException) { fail(e.message ?: "") }
        return Row(english, note, line, split)
    }

    /** The last word is the gap. Wrong answers come from the other lines' last words, then common replies. */
    fun practice(lines: List<List<String>>): List<Gap> {
        val endings = lines.map { it.last() }.distinct().take(4)
        return lines.map { parts ->
            val right = parts.last()
            val distractors = endings.filter { it != right }.take(3).toMutableList()
            for (extra in listOf("わかります", "ちがいます", "おねがいします", "すみません")) {
                if (distractors.size < 3 && right != extra && extra !in distractors) distractors += extra
            }
            Gap(parts.lastIndex, distractors)
        }
    }

    /**
     * Word tiles for a pasted sentence (`makeTokens`). A pasted pair gives a sentence translation, not a
     * word-by-word gloss, so each word gets an honest gap cue instead.
     */
    fun tokens(english: String, parts: List<String>): JsonArray {
        val particles = listOf("は", "を", "に", "で", "が", "と", "へ", "も", "の", "から", "まで")
        return JsonArray(parts.mapIndexed { i, kana ->
            val particle = i > 0 && kana in particles
            val tts = if (particle) (mapOf("は" to "わ", "を" to "お", "へ" to "え")[kana] ?: kana) else kana
            val cue = parts.mapIndexed { j, p -> if (j == i) "＿" else p }.joinToString(" ")
            val meaning = if (parts.size == 1) english else if (cue.length <= 500) cue else "Part of your sentence"
            val roman = Romanise(tts)
            buildJsonObject {
                put("kana", kana)
                put("romaji", if (roman.length <= 300) roman else "")
                put("pos", if (particle) "particle" else if (parts.size == 1) "phrase" else "word")
                put("meaning", meaning)
                put("tts", tts)
            }
        })
    }

    /**
     * Creates the island and its sentences, validated with the same rules as backup import.
     * [idSeed] replaces `Date.now().toString(36) + random` so tests are deterministic.
     */
    fun create(
        name: String,
        level: String,
        source: String,
        customIslands: List<JsonObject>,
        customSentences: List<JsonObject>,
        idSeed: String,
    ): Result {
        if (name.isBlank()) throw BackupException("Give your island a name.")
        val cleanedName = nfc(name.trim())
        if (cleanedName.length > 120 || HAN.containsMatchIn(cleanedName) || UNSAFE.containsMatchIn(cleanedName)) throw BackupException("Use up to 120 characters of plain English or kana for the name.")
        if (level !in LEVELS) throw BackupException("Choose a level from N5 to N2.")
        if (customIslands.size >= 300) throw BackupException("You have reached the limit of 300 personal islands.")
        if (customIslands.any { cleanName((it["name"] as? JsonPrimitive)?.content ?: "") == cleanName(cleanedName) }) throw BackupException("You already have an island with this name. Choose a different name.")
        if (source.isBlank()) throw BackupException("Enter at least one English and kana pair.")
        val seen = HashMap<String, Int>()
        val rows = ArrayList<Row>()
        val remaining = 5000 - customSentences.size
        source.split(Regex("\\r\\n?|\\n")).forEachIndexed { index, raw ->
            if (raw.isBlank()) return@forEachIndexed
            if (rows.size >= remaining) throw BackupException("You have room for ${maxOf(0, remaining)} more personal sentences.")
            val row = parseLine(raw, index + 1)
            seen[row.split.key]?.let { throw BackupException("Line ${row.line} repeats the Japanese on line $it. Keep one copy.") }
            seen[row.split.key] = row.line
            rows += row
        }
        val used = (customIslands + customSentences).mapNotNull { (it["id"] as? JsonPrimitive)?.content }.toSet()
        val base = "custom-$idSeed"
        var id = base
        var n = 0
        while (id in used || rows.indices.any { "$id-$it" in used }) id = "$base-${++n}"
        val island = buildJsonObject {
            put("id", id); put("name", cleanedName); put("level", level); put("kana", "わたしの しま")
            put("description", rows[0].english.take(150)); put("icon", "leaf"); put("color", "#9dbb8d"); put("track", "personal")
        }
        val gaps = practice(rows.map { it.parts })
        val ids = setOf(id)
        val sentenceIds = HashSet<String>()
        val sentences = rows.mapIndexed { i, row ->
            val tk = tokens(row.english, row.parts)
            val (blankIndex, distractors) = gaps[i]
            val raw = buildJsonObject {
                put("id", "$id-$i"); put("islandId", id); put("level", level); put("english", row.english)
                put("ttsText", row.parts.joinToString("") + row.split.end); put("tokens", tk); put("blankIndex", blankIndex)
                put("distractors", JsonArray(distractors.map(::JsonPrimitive)))
                put("patternNote", row.note.ifEmpty { NOTE })
            }
            try {
                WebNormaliser.validateSentence(raw, ids, sentenceIds)
            } catch (e: BackupException) {
                throw BackupException("Line ${row.line}. ${e.message ?: "Check the sentence and try again."}")
            }
        }
        return Result(island, sentences)
    }
}
