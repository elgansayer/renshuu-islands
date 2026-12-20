package com.elgansayer.shimasanpo.core.backup

import com.elgansayer.shimasanpo.core.progress.DayActivity
import com.elgansayer.shimasanpo.core.progress.ListeningLog
import com.elgansayer.shimasanpo.core.progress.Progress
import com.elgansayer.shimasanpo.core.progress.ProgressRecord
import com.elgansayer.shimasanpo.core.progress.ProgressState
import com.elgansayer.shimasanpo.core.time.Days
import com.elgansayer.shimasanpo.core.interop.IslandPack
import com.elgansayer.shimasanpo.core.walk.WalkMode
import com.elgansayer.shimasanpo.core.walk.WalkSettings
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put
import java.net.URI
import kotlin.math.floor

/** Thrown with the web app's user-facing wording when a backup cannot be accepted. */
class BackupException(message: String) : Exception(message)

/** Exact-intent port of `normaliseBackup` (app.js:666-679) plus the module sanitisers it calls. */
object WebNormaliser {
    const val NOT_SUPPORTED = "This is not a supported Shima Sanpo or Shima Sanpo backup."
    const val INVALID_TEXT = "The backup contains invalid visible text. Only kana and plain English are allowed."
    private val HAN = Regex("\\p{sc=Han}")
    private val KANA = Regex("^[\\p{sc=Hiragana}\\p{sc=Katakana}ー・。、！？?!…\\s]+$")
    private val ISLAND_ID = Regex("^[-a-zA-Z0-9_]{1,90}$")
    private val SENTENCE_ID = Regex("^[-a-zA-Z0-9_]{1,100}$")
    private val DAY_SHAPE = Regex("^\\d{4}-\\d\\d-\\d\\d$")
    private val COLOR = Regex("^#[0-9a-fA-F]{6}$")
    val LEVELS = listOf("N5", "N4", "N3", "N2")
    val TABS = setOf("kanji", "course", "walk", "exams", "shadow", "recall", "practice", "patterns", "islands", "progress")
    val PROVIDERS = listOf("browser", "gemini", "aivis", "voicevox", "azure", "openai", "eleven")
    /** Keys the web backup defines; anything else is retained and reported. */
    val KNOWN_TOP = setOf(
        "activeIslandId", "tab", "settings", "comprehension", "speaking", "favorites", "passes", "mnemonics", "vocabMissed",
        "customIslands", "customSentences", "activity", "progress", "storyProgress", "savedAt", "course", "exams",
        "dictionary", "walk", "kanji", "version", "exportedAt",
        // Native only: the outside-listening log.
        "listening",
    )

    private val BOOL_SETTINGS = linkedMapOf("spacing" to true, "romaji" to false, "autoAudio" to true, "dark" to true, "inputOnly" to false, "keepScreenOn" to false)
    private val NUM_SETTINGS = linkedMapOf(
        "fontSize" to Triple(44.0, 30.0, 68.0), "speed" to Triple(0.9, 0.7, 1.1), "shadowReps" to Triple(3.0, 1.0, 5.0),
        "shadowGap" to Triple(2500.0, 0.0, 4000.0), "handsFreeGap" to Triple(3000.0, 1500.0, 4000.0),
        "handsFreeJpReps" to Triple(1.0, 1.0, 2.0), "listeningStage" to Triple(1.0, 1.0, 3.0),
    )
    private val ENUM_SETTINGS = linkedMapOf(
        "practiceRound" to ("2" to listOf("2", "5", "10", "continuous")),
        "deckFocus" to ("learning" to listOf("learning", "all", "review")),
        "levelFilter" to ("all" to listOf("all") + LEVELS),
        "sessionSize" to ("2" to listOf("2", "5", "all")),
        "provider" to ("browser" to PROVIDERS),
        // Native only: a daily practice-time goal in minutes; "0" is off.
        "minutesGoal" to ("0" to listOf("0", "10", "15", "30", "45", "60")),
    )
    private val FREE_SETTINGS = linkedMapOf(
        "geminiVoice" to "Kore", "aivisSpeaker" to "", "voicevoxSpeaker" to "1", "azureRegion" to "japaneast",
        "azureVoice" to "ja-JP-NanamiNeural", "openaiModel" to "gpt-4o-mini-tts", "openaiVoice" to "coral", "elevenVoiceId" to "",
    )
    private val URL_SETTINGS = linkedMapOf("aivisUrl" to "http://127.0.0.1:10101", "voicevoxUrl" to "http://127.0.0.1:50021")

    fun defaultSettings(): JsonObject = buildJsonObject {
        BOOL_SETTINGS.forEach { (k, v) -> put(k, v) }
        NUM_SETTINGS.forEach { (k, v) -> put(k, num(v.first)) }
        ENUM_SETTINGS.forEach { (k, v) -> put(k, v.first) }
        put("dailyGoal", 2)
        FREE_SETTINGS.forEach { (k, v) -> put(k, v) }
        put("browserVoiceURI", "")
        URL_SETTINGS.forEach { (k, v) -> put(k, v) }
    }

    fun defaultCourse(): JsonObject = buildJsonObject {
        put("level", "N5"); put("unit", JsonNull); put("line", JsonNull); put("view", "map"); put("revision", 4); put("part", 0)
        put("grammar", JsonArray(emptyList())); put("memory", JsonObject(emptyMap())); put("links", JsonObject(emptyMap()))
        put("seen", JsonArray(emptyList())); put("retired", JsonArray(emptyList())); put("spoken", JsonArray(emptyList()))
        put("first", JsonObject(emptyMap())); put("passed", JsonObject(emptyMap())); put("scores", JsonObject(emptyMap()))
        put("quiz", JsonNull); put("kanji", false); put("kanaRows", JsonArray(emptyList())); put("kanaRow", 0)
    }

    fun defaultExams(): JsonObject = buildJsonObject { put("level", "N5"); put("history", JsonArray(emptyList())); put("active", JsonNull) }
    fun defaultKanji(): JsonObject = buildJsonObject { put("mode", "learned"); put("ruby", true); put("records", JsonObject(emptyMap())); put("last", JsonNull); put("session", JsonNull) }

    /** JavaScript-compatible number: integral doubles print without a fraction. */
    fun num(d: Double): JsonPrimitive = if (d == floor(d) && !d.isInfinite() && kotlin.math.abs(d) < 1e15) JsonPrimitive(d.toLong()) else JsonPrimitive(d)

    private fun JsonElement?.prim(): JsonPrimitive? = this as? JsonPrimitive
    private fun JsonElement?.string(): String? = prim()?.takeIf { it.isString }?.content
    private fun JsonElement?.number(): Double? = prim()?.takeIf { !it.isString }?.doubleOrNull?.takeIf { it.isFinite() }
    private fun JsonElement?.boolean(): Boolean? = prim()?.takeIf { !it.isString }?.booleanOrNull
    private fun JsonElement?.obj(): JsonObject? = this as? JsonObject
    private fun JsonElement?.arr(): JsonArray? = this as? JsonArray
    private fun dateOk(s: String?) = Days.isDate(s)

    private fun safeVisible(v: JsonElement?, max: Int): String {
        val s = v.string() ?: throw BackupException(INVALID_TEXT)
        if (s.length > max || HAN.containsMatchIn(s) || s.contains('<') || s.contains('>')) throw BackupException(INVALID_TEXT)
        return s
    }

    private fun freeString(v: JsonElement?, max: Int = 200): String? =
        v.string()?.takeIf { it.length <= max && !HAN.containsMatchIn(it) && it.none { c -> c == '<' || c == '>' || c == '\r' || c == '\n' } }

    private fun loopbackUrl(v: JsonElement?): String? {
        val s = v.string() ?: return null
        return try {
            val u = URI(s)
            if (u.scheme !in setOf("http", "https") || u.userInfo != null) return null
            if (u.host !in setOf("localhost", "127.0.0.1", "[::1]", "::1")) return null
            val href = u.normalize().toString().let { if (u.path.isNullOrEmpty()) "$it/" else it }
            href.removeSuffix("/")
        } catch (_: Exception) { null }
    }

    /** Report of what an import changed, dropped or could not use. */
    data class Report(
        val warnings: List<String>,
        val unsupported: List<String>,
    )

    data class Result(val state: UserState, val report: Report)

    /**
     * Validates and normalises a parsed backup (or the stored state). Throws [BackupException] with
     * the web wording for anything the web app rejects. Never mutates [raw].
     */
    fun normalise(raw: JsonObject, ids: ContentIds): Result {
        val warnings = ArrayList<String>()
        if (raw["version"].number() != 1.0) throw BackupException(NOT_SUPPORTED)
        val rawIslands = raw["customIslands"].arr() ?: throw BackupException(NOT_SUPPORTED)
        val rawSentences = raw["customSentences"].arr() ?: throw BackupException(NOT_SUPPORTED)
        if (rawIslands.size > 300 || rawSentences.size > 5000) throw BackupException(NOT_SUPPORTED)

        // 1. Custom islands
        val islandIds = HashSet(ids.builtinIslandIds)
        val islands = rawIslands.map { e ->
            val o = e.obj() ?: throw BackupException("The backup has duplicate or invalid islands.")
            val id = o["id"].string()
            if (id == null || !ISLAND_ID.matches(id) || id == "saved" || !islandIds.add(id)) throw BackupException("The backup has duplicate or invalid islands.")
            buildJsonObject {
                put("id", id)
                put("name", safeVisible(o["name"], 120))
                put("kana", o["kana"].string()?.takeIf { KANA.matches(it) } ?: "わたしの しま")
                put("description", safeVisible(o["description"] ?: JsonPrimitive(""), 300))
                put("icon", "leaf")
                put("color", o["color"].string()?.takeIf { COLOR.matches(it) } ?: "#9dbb8d")
                put("track", "personal")
                put("level", o["level"].string()?.takeIf { it in LEVELS } ?: "Mixed")
            }
        }
        // 2. Custom sentences
        val sentenceIds = HashSet(ids.builtinSentenceIds)
        val sentences = rawSentences.map { e -> validateSentence(e.obj() ?: throw BackupException("The backup has an invalid sentence."), islandIds, sentenceIds) }
        val storyIds = ids.stories.flatMap { (id, n) -> (0 until n).map { "story-$id-$it" } }
        val knownIds: Set<String> = sentenceIds + storyIds

        fun scoreMap(key: String, max: Int): Map<String, Int> {
            val o = raw[key].obj() ?: return emptyMap()
            val out = LinkedHashMap<String, Int>()
            var dropped = 0
            for ((k, v) in o) {
                val n = v.number()
                if (k in knownIds && n != null) out[k] = minOf(max.toDouble(), maxOf(0.0, floor(n))).toInt() else dropped++
            }
            if (dropped > 0) warnings += "$dropped $key entries referred to unknown lines and were skipped."
            return out
        }
        val comprehension = scoreMap("comprehension", 3)
        val speaking = scoreMap("speaking", 3)
        val passes = scoreMap("passes", 1_000_000)
        val favorites = raw["favorites"].arr()?.mapNotNull { it.string()?.takeIf { s -> s in knownIds } }?.distinct() ?: emptyList()

        fun kanaMap(key: String, dateValues: Boolean): Map<String, String> {
            val o = raw[key].obj() ?: return emptyMap()
            val out = LinkedHashMap<String, String>()
            for ((k, v) in o.entries.take(10_000)) {
                val s = v.string() ?: continue
                if (!KANA.matches(k) || HAN.containsMatchIn(s) || s.length >= 3000) continue
                if (dateValues && !DAY_SHAPE.matches(s)) continue
                out[k] = s
            }
            return out
        }
        val mnemonics = kanaMap("mnemonics", false)
        val vocabMissed = kanaMap("vocabMissed", true)

        // 5. Activity: last 1000 entries, day-shaped keys
        val activity = LinkedHashMap<String, DayActivity>()
        raw["activity"].obj()?.entries?.toList()?.takeLast(1000)?.forEach { (day, v) ->
            if (!DAY_SHAPE.matches(day)) return@forEach
            val o = v.obj() ?: return@forEach
            fun c(k: String) = maxOf(0.0, o[k].number() ?: o[k].string()?.toDoubleOrNull() ?: 0.0)
            activity[day] = DayActivity(c("shadow"), c("recall"), c("practice"), c("input"),
                o["ids"].arr()?.mapNotNull { it.string()?.takeIf { s -> s in knownIds } } ?: emptyList(),
                minOf(DayActivity.MAX_SECONDS, floor(c("seconds"))))
        }

        val settings = normaliseSettings(raw["settings"].obj())
        val allIslandIds = islandIds + "saved"
        val activeIslandId = raw["activeIslandId"].string()?.takeIf { it in allIslandIds } ?: "routine"
        val course = normaliseCourse(raw["course"].obj(), ids, islandIds)
        val exams = normaliseExams(raw["exams"].obj(), ids)
        val dictionary = normaliseDictionary(raw["dictionary"].obj(), ids)
        var walk = WalkSettings.clean(raw["walk"].obj()) { it in knownIds }
        val rawWalk = raw["walk"].obj()
        if ((rawWalk?.get("playerVersion") == null || rawWalk["playerVersion"].number() == 0.0) && walk.mode == WalkMode.SHADOW && (settings["shadowGap"].number() ?: 2500.0) != 0.0) {
            walk = walk.copy(mode = WalkMode.REPEAT)
        }
        val kanji = normaliseKanji(raw["kanji"].obj(), ids)
        val tab = raw["tab"].string()?.takeIf { it in TABS } ?: "shadow"
        val progress = normaliseProgress(raw["progress"].obj(), knownIds, comprehension)
        val storyProgress = buildJsonObject {
            raw["storyProgress"].obj()?.forEach { (id, v) ->
                val n = ids.stories[id] ?: return@forEach
                val o = v.obj() ?: return@forEach
                put(id, buildJsonObject {
                    put("steps", JsonArray((o["steps"].arr() ?: JsonArray(emptyList())).mapNotNull { it.number()?.toInt()?.takeIf { s -> s == 2 || s == 4 || s == n } }.distinct().map { JsonPrimitive(it) }))
                    put("listens", num(minOf(1e6, maxOf(0.0, o["listens"].number() ?: 0.0))))
                    put("lastSeen", o["lastSeen"].string()?.takeIf { DAY_SHAPE.matches(it) }?.let(::JsonPrimitive) ?: JsonNull)
                })
            }
        }
        val savedAt = raw["savedAt"].string()?.takeIf { runCatching { java.time.Instant.parse(it) }.isSuccess || Days.isDate(it) }
        val unknown = raw.filterKeys { it !in KNOWN_TOP }
        val unsupported = unknown.keys.map { "Unknown field \"$it\" was kept for recovery but is not used." }
        val state = UserState(
            activeIslandId, tab, settings, comprehension, speaking, passes, favorites, mnemonics, vocabMissed,
            islands, sentences, activity, progress, storyProgress, savedAt, course, exams, dictionary, walk, kanji,
            JsonObject(unknown),
            listening = ListeningLog.normalise(raw["listening"].arr()),
        )
        return Result(state, Report(warnings, unsupported))
    }

    internal fun validateSentence(o: JsonObject, islandIds: Set<String>, sentenceIds: MutableSet<String>): JsonObject {
        val id = o["id"].string()
        val islandId = o["islandId"].string()
        if (id == null || !SENTENCE_ID.matches(id) || islandId == null || islandId !in islandIds) throw BackupException("The backup has an invalid sentence.")
        if (!sentenceIds.add(id)) throw BackupException("The backup has duplicate sentence IDs.")
        val tokens = o["tokens"].arr() ?: throw BackupException("The backup has an invalid sentence.")
        if (tokens.isEmpty() || tokens.size > 50) throw BackupException("The backup has an invalid sentence.")
        val cleanTokens = tokens.map { t ->
            val to = t.obj() ?: throw BackupException("Japanese words must contain kana only.")
            val kana = to["kana"].string()
            if (kana == null || kana.length > 250 || !KANA.matches(kana)) throw BackupException("Japanese words must contain kana only.")
            buildJsonObject {
                put("kana", kana)
                put("romaji", safeVisible(to["romaji"] ?: JsonPrimitive(""), 300))
                put("pos", safeVisible(to["pos"] ?: JsonPrimitive("word"), 80))
                put("meaning", safeVisible(to["meaning"] ?: JsonPrimitive(""), 500))
                put("tts", to["tts"].string()?.takeIf { it.length <= 500 } ?: kana)
            }
        }
        val blank = o["blankIndex"].number()
        if (blank == null || blank != floor(blank) || blank < 0 || blank >= cleanTokens.size) throw BackupException("The backup has an invalid sentence.")
        val rawDistractors = o["distractors"].arr() ?: throw BackupException("The backup has an invalid sentence.")
        if (rawDistractors.isEmpty() || rawDistractors.size > 8) throw BackupException("The backup has an invalid sentence.")
        val blankKana = (cleanTokens[blank.toInt()]["kana"] as JsonPrimitive).content
        val distractors = rawDistractors.map { d ->
            val s = d.string()
            if (s == null || s.length > 250 || !KANA.matches(s)) throw BackupException("Japanese words must contain kana only.")
            s
        }.distinct().filter { it != blankKana }
        if (distractors.isEmpty()) throw BackupException("A sentence needs a distinct practice option.")
        val tts = o["ttsText"].string()?.takeIf { it.length <= 2000 }
            ?: (cleanTokens.joinToString("") { (it["kana"] as JsonPrimitive).content } + "。")
        return buildJsonObject {
            put("id", id); put("islandId", islandId)
            put("english", safeVisible(o["english"], 1000))
            put("ttsText", tts)
            put("blankIndex", blank.toInt())
            put("distractors", JsonArray(distractors.map(::JsonPrimitive)))
            put("patternNote", safeVisible(o["patternNote"] ?: JsonPrimitive(""), 1000))
            put("tokens", JsonArray(cleanTokens))
            put("level", o["level"].string()?.takeIf { it in LEVELS } ?: "N5")
            // Where an imported line came from (island packs); kept so exports can name the same Anki note.
            IslandPack.cleanOrigin(o["origin"])?.let { put("origin", it) }
            IslandPack.cleanContext(o["context"])?.let { put("context", it) }
        }
    }

    fun normaliseSettings(raw: JsonObject?): JsonObject = buildJsonObject {
        BOOL_SETTINGS.forEach { (k, d) -> put(k, raw?.get(k).boolean() ?: d) }
        NUM_SETTINGS.forEach { (k, v) -> put(k, num(raw?.get(k).number()?.coerceIn(v.second, v.third) ?: v.first)) }
        ENUM_SETTINGS.forEach { (k, v) -> put(k, raw?.get(k).string()?.takeIf { it in v.second } ?: v.first) }
        put("dailyGoal", raw?.get("dailyGoal").number()?.toInt()?.takeIf { it in setOf(2, 5, 10) && raw?.get("dailyGoal").number() == it.toDouble() } ?: 2)
        FREE_SETTINGS.forEach { (k, d) -> put(k, freeString(raw?.get(k)) ?: d) }
        put("browserVoiceURI", raw?.get("browserVoiceURI").string()?.takeIf { it.length <= 1000 } ?: "")
        URL_SETTINGS.forEach { (k, d) -> put(k, loopbackUrl(raw?.get(k)) ?: d) }
    }

    fun stopsFor(story: Boolean) = if (story) listOf(0, 2, 4, 6, 9, 12, 15) else listOf(0, 3, 6, 9, 12, 15)

    private val FIRST_TYPES = setOf("later", "context", "grammar-test", "start", "final")

    private fun normaliseCourse(raw: JsonObject?, ids: ContentIds, islandIds: Set<String>): JsonObject {
        val units = ids.courseUnits
        fun unitList(k: String) = JsonArray((raw?.get(k).arr() ?: JsonArray(emptyList())).mapNotNull { it.string()?.takeIf { s -> s in units } }.distinct().map(::JsonPrimitive))
        val unit = raw?.get("unit").string()?.takeIf { it in units }
        val memory = LinkedHashMap<String, JsonElement>()
        raw?.get("memory").obj()?.forEach { (id, v) ->
            if (id !in units) return@forEach
            val o = v.obj() ?: return@forEach
            memory[id] = buildJsonObject {
                for (b in listOf("kept", "active", "needs", "responded", "said", "spoken")) if (o[b].boolean() == true) put(b, true)
                for (d in listOf("due", "date", "last", "retold", "prompted", "grammarDate")) o[d].string()?.takeIf(::dateOk)?.let { put(d, it) }
                for (n in listOf("retells", "streak")) o[n].number()?.let { put(n, floor(it).coerceIn(0.0, 1000.0).toInt()) }
            }
        }
        val passed = LinkedHashMap<String, JsonElement>()
        raw?.get("passed").obj()?.forEach { (id, v) ->
            val o = v.obj() ?: return@forEach
            val date = o["date"].string()
            if (id !in units || !dateOk(date)) return@forEach
            passed[id] = buildJsonObject { put("date", date); put("audio", o["audio"].boolean() == true) }
            if (id !in memory) memory[id] = buildJsonObject { put("due", date); put("date", date) }
        }
        val links = buildJsonObject {
            raw?.get("links").obj()?.forEach { (k, v) ->
                val parent = v.string()
                if (k in islandIds && k.startsWith("custom-") && parent != null && parent in units) put(k, parent)
            }
        }
        val first = buildJsonObject {
            raw?.get("first").obj()?.forEach { (key, v) ->
                val o = v.obj() ?: return@forEach
                if (!firstKeyValid(key, units)) return@forEach
                val correct = o["correct"].boolean() ?: return@forEach
                val date = o["date"].string()?.takeIf(::dateOk) ?: return@forEach
                put(key, buildJsonObject { put("correct", correct); o["kind"].string()?.takeIf { freeString(o["kind"], 40) != null }?.let { put("kind", it) }; put("date", date) })
            }
        }
        val scores = buildJsonObject {
            raw?.get("scores").obj()?.forEach { (level, v) ->
                val o = v.obj() ?: return@forEach
                val date = o["date"].string()?.takeIf(::dateOk) ?: return@forEach
                if (level !in LEVELS) return@forEach
                put(level, buildJsonObject { put("date", date); put("correct", floor(o["correct"].number() ?: 0.0).coerceIn(0.0, 6.0).toInt()); put("independent", o["independent"].boolean() == true) })
            }
        }
        val quiz = raw?.get("quiz").obj()?.let { q ->
            val type = q["type"].string(); val key = q["key"].string()
            val answers = q["answers"].arr()?.mapNotNull { a ->
                val ao = a.obj() ?: return@mapNotNull null
                val choice = ao["choice"].number()?.takeIf { it == 0.0 || it == 1.0 || it == 2.0 } ?: return@mapNotNull null
                buildJsonObject { put("choice", choice.toInt()); put("aided", ao["aided"].boolean() == true) }
            }
            if (type == null || key == null || answers == null || freeString(q["type"], 40) == null || freeString(q["key"], 120) == null) null
            else buildJsonObject {
                put("type", type); put("key", key); put("answers", JsonArray(answers)); put("hint", q["hint"].boolean() == true)
                if (answers.isNotEmpty()) put("feedback", q["feedback"].boolean() == true)
            }
        }
        val view = raw?.get("view").string().let { v ->
            when {
                v == "lesson" && unit != null -> "lesson"
                v in setOf("kana", "grammar", "words") -> v!!
                v == "quiz" && quiz != null -> "quiz"
                else -> "map"
            }
        }
        val story = unit?.let { units[it]?.second } ?: false
        val lastPart = stopsFor(story).size - 1
        val part = raw?.get("part").number()?.takeIf { it == floor(it) && it >= 0 && it <= lastPart }?.toInt() ?: 0
        return buildJsonObject {
            put("level", raw?.get("level").string()?.takeIf { it in LEVELS } ?: "N5")
            put("unit", unit?.let(::JsonPrimitive) ?: JsonNull)
            put("line", raw?.get("line").string()?.takeIf { it in ids.coreSentenceIds }?.let(::JsonPrimitive) ?: JsonNull)
            put("view", view)
            put("revision", 4)
            put("part", part)
            put("grammar", unitList("grammar"))
            put("memory", JsonObject(memory))
            put("links", links)
            put("seen", JsonArray((raw?.get("seen").arr() ?: JsonArray(emptyList())).mapNotNull { it.string()?.takeIf { s -> s in ids.coreSentenceIds } }.distinct().map(::JsonPrimitive)))
            put("retired", JsonArray((raw?.get("retired").arr() ?: JsonArray(emptyList())).mapNotNull { it.string()?.takeIf { s -> s in islandIds } }.distinct().map(::JsonPrimitive)))
            put("spoken", unitList("spoken"))
            put("first", first)
            put("passed", JsonObject(passed))
            put("scores", scores)
            put("quiz", quiz ?: JsonNull)
            put("kanji", raw?.get("kanji").boolean() == true)
            put("kanaRows", JsonArray((raw?.get("kanaRows").arr() ?: JsonArray(emptyList())).mapNotNull { it.number()?.takeIf { n -> n == floor(n) && n >= 0 && n < 40 }?.toInt() }.distinct().map(::JsonPrimitive)))
            put("kanaRow", raw?.get("kanaRow").number()?.takeIf { it == floor(it) && it >= 0 && it < 40 }?.toInt() ?: 0)
        }
    }

    private fun firstKeyValid(key: String, units: Map<String, Pair<String, Boolean>>): Boolean {
        val m = Regex("^(.+)-(check|later|context|grammar-test|start|final)-(\\d{1,3})$").matchEntire(key) ?: return false
        val (prefix, type, _) = m.destructured
        return when (type) {
            "check", "later", "context", "grammar-test" -> prefix in units
            "start", "final" -> prefix in LEVELS
            else -> false
        } && (type == "check" || type in FIRST_TYPES)
    }

    private fun normaliseExams(raw: JsonObject?, ids: ContentIds): JsonObject {
        fun run(o: JsonObject?, active: Boolean): JsonObject? {
            o ?: return null
            val mode = o["mode"].string()?.takeIf { it in setOf("practice", "timed", "diagnostic", "review") } ?: return null
            val level = o["level"].string()?.takeIf { it in LEVELS } ?: return null
            val form = o["form"].number()?.takeIf { it == floor(it) && it >= 0 && it < (ids.papers[level]?.size ?: 0) }?.toInt() ?: return null
            val size = ids.papers[level]!![form]
            val qs = o["ids"].arr()?.mapNotNull { it.number()?.takeIf { n -> n == floor(n) && n >= 0 && n < size }?.toInt() }?.distinct() ?: return null
            if (qs.isEmpty()) return null
            if (mode == "timed" && qs != (0 until size).toList()) return null
            fun idxList(k: String) = JsonArray((o[k].arr() ?: JsonArray(emptyList())).mapNotNull { it.number()?.takeIf { n -> n == floor(n) && n >= 0 && n < qs.size }?.toInt() }.distinct().map(::JsonPrimitive))
            val answers = (0 until qs.size).map { i -> o["answers"].arr()?.getOrNull(i).number()?.takeIf { it == floor(it) && it >= -1 && it < 8 }?.toInt() ?: -1 }
            return buildJsonObject {
                put("mode", mode); put("form", form); put("level", level)
                put("ids", JsonArray(qs.map(::JsonPrimitive)))
                put("at", o["at"].number()?.takeIf { it == floor(it) && it >= 0 && it <= qs.size }?.toInt() ?: 0)
                put("flag", idxList("flag"))
                put("date", o["date"].string()?.takeIf(::dateOk) ?: return null)
                put("played", idxList("played")); put("revealed", idxList("revealed"))
                put("pause", o["pause"].boolean() == true)
                put("answers", JsonArray(answers.map(::JsonPrimitive)))
                if (active) {
                    o["order"].arr()?.let { ord ->
                        if (ord.size == qs.size && ord.all { it is JsonArray && it.all { n -> n.number() != null } }) put("order", ord)
                    }
                    if (mode == "timed" && o["pause"].boolean() != true) o["until"].number()?.let { put("until", num(it)) }
                    o["section"].number()?.let { put("section", it.toInt().coerceIn(0, 2)) }
                }
            }
        }
        return buildJsonObject {
            put("level", raw?.get("level").string()?.takeIf { it in LEVELS } ?: "N5")
            // exam.js: raw.history.slice(0,80).map(run).filter(Boolean) (newest first).
            put("history", JsonArray((raw?.get("history").arr() ?: JsonArray(emptyList())).take(80).mapNotNull { run(it.obj(), false) }))
            put("active", run(raw?.get("active").obj(), true) ?: JsonNull)
        }
    }

    private fun normaliseDictionary(raw: JsonObject?, ids: ContentIds): JsonObject = buildJsonObject {
        raw?.forEach { (id, v) ->
            if (id !in ids.wordIds) return@forEach
            val o = v.obj() ?: return@forEach
            val entry = buildJsonObject {
                if (o["parked"].boolean() == true) put("parked", true)
                // Native only: wrong answers, kept for "keeps slipping" memory-hook suggestions.
                o["misses"].number()?.takeIf { it >= 1 && it == floor(it) }?.let { put("misses", minOf(it, 9999.0).toInt()) }
                for (k in listOf("meaning", "reading", "listening")) {
                    val t = o[k].arr() ?: continue
                    val step = t.getOrNull(1).number()
                    if (t.size == 3 && dateOk(t[0].string()) && step != null && step == floor(step) && step in 0.0..6.0 && dateOk(t[2].string()))
                        put(k, buildJsonArray { add(t[0]); add(JsonPrimitive(step.toInt())); add(t[2]) })
                }
            }
            if (entry.isNotEmpty()) put(id, entry)
        }
    }

    private fun normaliseKanji(raw: JsonObject?, ids: ContentIds): JsonObject = buildJsonObject {
        put("mode", raw?.get("mode").string()?.takeIf { it in setOf("learned", "kana", "all") } ?: "learned")
        put("ruby", raw?.get("ruby").boolean() != false)
        put("records", buildJsonObject {
            raw?.get("records").obj()?.forEach { (ch, v) ->
                if (ch !in ids.kanjiChars) return@forEach
                val o = v.obj() ?: return@forEach
                put(ch, buildJsonObject {
                    put("step", o["step"].number()?.takeIf { it == floor(it) && it in 0.0..6.0 }?.toInt() ?: 0)
                    put("manual", o["manual"].boolean() == true)
                    put("last", o["last"].string()?.takeIf(::dateOk)?.let(::JsonPrimitive) ?: JsonNull)
                    put("due", o["due"].string()?.takeIf(::dateOk)?.let(::JsonPrimitive) ?: JsonNull)
                })
            }
        })
        put("last", raw?.get("last").string()?.takeIf { it in ids.kanjiChars }?.let(::JsonPrimitive) ?: JsonNull)
        val session = raw?.get("session").obj()?.let { s ->
            val keys = s["keys"].arr()?.mapNotNull { it.string()?.takeIf { c -> c in ids.kanjiChars } }?.take(5) ?: emptyList()
            if (keys.isEmpty()) null else buildJsonObject {
                put("keys", JsonArray(keys.map(::JsonPrimitive)))
                put("at", s["at"].number()?.takeIf { it == floor(it) && it >= 0 && it <= keys.size }?.toInt() ?: 0)
            }
        }
        put("session", session ?: JsonNull)
    }

    private fun days(e: JsonElement?): List<String> =
        (e.arr() ?: JsonArray(emptyList())).mapNotNull { it.string()?.takeIf(::dateOk) }.distinct().sorted().takeLast(3660)

    private fun count(e: JsonElement?): Long = e.number()?.let { floor(it.coerceIn(0.0, Progress.MAX_COUNT.toDouble())).toLong() } ?: 0

    /** RIProgress.normalise: rebuilds records for valid IDs; migrates legacy comprehension >= 2. */
    fun normaliseProgress(raw: JsonObject?, valid: Set<String>, comprehension: Map<String, Int>): ProgressState {
        val src = raw?.get("records").obj() ?: JsonObject(emptyMap())
        val records = LinkedHashMap<String, ProgressRecord>()
        for (id in valid) {
            if (!Progress.validId(id)) continue
            val r = src[id].obj()
            val rec = if (r == null) {
                if (src.containsKey(id)) ProgressRecord.DEFAULT
                else if ((comprehension[id] ?: 0) >= 2) ProgressRecord(legacyKnown = true) else continue
            } else {
                val attempts = count(r["attempts"])
                ProgressRecord(
                    manualKnown = r["manualKnown"].boolean() == true,
                    legacyKnown = r["legacyKnown"].boolean() == true,
                    listenDays = days(r["listenDays"]),
                    difficulty = r["difficulty"].string()?.takeIf { it in setOf("easy", "hard", "just-right") } ?: "just-right",
                    parked = r["parked"].boolean() == true,
                    attempts = attempts,
                    correct = minOf(attempts, count(r["correct"])),
                    listens = count(r["listens"]),
                    lastSeen = r["lastSeen"].string()?.takeIf(::dateOk),
                    nextReview = r["nextReview"].string()?.takeIf(::dateOk),
                    speakingDays = days(r["speakingDays"]),
                    recallMs = r["recallMs"].number()?.takeIf { it >= 0 }?.let { floor(minOf(it, 600_000.0)).toLong() },
                    quickDays = days(r["quickDays"]),
                )
            }
            // Keep explicit (possibly default) entries for ids that had comprehension, so a cleared
            // legacyKnown is not migrated again (progress compact keeps `{}` for them).
            if (!rec.isDefault || src.containsKey(id) || (comprehension[id] ?: 0) > 0) records[id] = rec
        }
        val sessions = (raw?.get("sessions").arr() ?: JsonArray(emptyList())).filterIsInstance<JsonObject>().takeLast(1000).map { safeJson(it, valid, 0) ?: JsonObject(emptyMap()) }
        return ProgressState(
            records = records,
            sessions = JsonArray(sessions),
            lastBackupAt = Days.stamp(raw?.get("lastBackupAt").string()),
            resume = raw?.get("resume").obj()?.let { safeJson(it, valid, 0) as? JsonObject },
        )
    }

    private val ID_ARRAYS = setOf("ids", "completedIds", "sentenceIds", "queue", "recallQueue", "missed")
    private val FORBIDDEN = setOf("__proto__", "prototype", "constructor")

    /** progress.js safeJSON: bounded, prototype-safe copy of resume/session data. */
    fun safeJson(e: JsonElement, valid: Set<String>, depth: Int, key: String? = null): JsonElement? {
        if (depth > 8) return null
        return when (e) {
            is JsonNull -> e
            is JsonPrimitive -> when {
                e.isString -> {
                    val s = e.content.take(20_000)
                    if ((key == "day" || key == "date") && !dateOk(s)) null else JsonPrimitive(s)
                }
                e.booleanOrNull != null -> e
                else -> e.doubleOrNull?.takeIf { it.isFinite() && kotlin.math.abs(it) <= 9007199254740991.0 }?.let { num(it) }
            }
            is JsonArray -> if (key in ID_ARRAYS) JsonArray(e.take(20_000).mapNotNull { it.string()?.takeIf { s -> s in valid }?.let(::JsonPrimitive) })
                else JsonArray(e.take(2000).mapNotNull { safeJson(it, valid, depth + 1) })
            is JsonObject -> JsonObject(LinkedHashMap<String, JsonElement>().apply {
                for ((k, v) in e.entries) {
                    if (size >= 100) break
                    if (k in FORBIDDEN || k.length > 120) continue
                    safeJson(v, valid, depth + 1, k)?.let { put(k, it) }
                }
            })
        }
    }

    /** RIProgress.compact: only records with evidence; `{}` for ids kept by comprehension alone. */
    fun compactProgress(p: ProgressState, comprehension: Map<String, Int>): JsonObject = buildJsonObject {
        put("records", buildJsonObject {
            for ((id, r) in p.records) {
                if (r.isDefault && (comprehension[id] ?: 0) == 0) continue
                put(id, r.compactJson())
            }
        })
        put("sessions", p.sessions)
        put("lastBackupAt", p.lastBackupAt?.let(::JsonPrimitive) ?: JsonNull)
        put("resume", p.resume ?: JsonNull)
    }

    private fun walkJson(w: WalkSettings): JsonObject = buildJsonObject {
        put("id", w.id?.let(::JsonPrimitive) ?: JsonNull); put("done", w.done); put("playerVersion", 3)
        put("gap", w.gap); put("answer", w.answer); put("order", w.order?.web?.let(::JsonPrimitive) ?: JsonNull)
        put("listenCount", w.listenCount); put("mode", w.mode.web); put("scope", w.scope.web)
        put("mix", w.mix); put("announce", w.announce); put("meaning", w.meaning); put("bilingual", w.bilingual); put("englishOnly", w.englishOnly)
        // Native only; the website ignores them.
        put("talkEvery", w.talkEvery); put("talkSeconds", w.talkSeconds)
    }

    fun activityJson(a: Map<String, DayActivity>): JsonObject = buildJsonObject {
        a.forEach { (day, v) ->
            put(day, buildJsonObject {
                put("shadow", num(v.shadow)); put("recall", num(v.recall)); put("practice", num(v.practice)); put("input", num(v.input))
                put("ids", JsonArray(v.ids.map(::JsonPrimitive)))
                if (v.seconds > 0) put("seconds", num(floor(v.seconds)))
            })
        }
    }

    /**
     * Web-format export (`export-json`): same key order as the web app, compact progress, version 1.
     * Native-only preferences and secrets are never included.
     */
    fun toWebJson(s: UserState, exportedAt: String?): JsonObject = buildJsonObject {
        put("activeIslandId", s.activeIslandId)
        put("tab", s.tab)
        put("settings", s.settings)
        put("comprehension", JsonObject(s.comprehension.mapValues { JsonPrimitive(it.value) }))
        put("speaking", JsonObject(s.speaking.mapValues { JsonPrimitive(it.value) }))
        put("favorites", JsonArray(s.favorites.map(::JsonPrimitive)))
        put("passes", JsonObject(s.passes.mapValues { JsonPrimitive(it.value) }))
        put("mnemonics", JsonObject(s.mnemonics.mapValues { JsonPrimitive(it.value) }))
        put("vocabMissed", JsonObject(s.vocabMissed.mapValues { JsonPrimitive(it.value) }))
        put("customIslands", JsonArray(s.customIslands))
        put("customSentences", JsonArray(s.customSentences))
        put("activity", activityJson(s.activity))
        put("progress", compactProgress(s.progress, s.comprehension))
        put("storyProgress", s.storyProgress)
        put("savedAt", s.savedAt?.let(::JsonPrimitive) ?: JsonNull)
        put("course", s.course)
        put("exams", s.exams)
        put("dictionary", s.dictionary)
        put("walk", walkJson(s.walk))
        put("kanji", s.kanji)
        put("listening", ListeningLog.json(s.listening))
        put("version", 1)
        exportedAt?.let { put("exportedAt", it) }
    }
}
