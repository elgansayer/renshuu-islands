package com.elgansayer.renshuuislands.core.course

import com.elgansayer.renshuuislands.core.time.Days
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.put
import kotlin.math.floor

/**
 * Evidence kept per course unit (`course.memory[id]`). Only `true` flags, valid dates and whole
 * numbers are stored, exactly what journey.js `normalise` and WebNormaliser keep.
 */
data class Memory(
    val kept: Boolean = false,
    val active: Boolean = false,
    val needs: Boolean = false,
    val responded: Boolean = false,
    val said: Boolean = false,
    val spoken: Boolean = false,
    val due: String? = null,
    val date: String? = null,
    val last: String? = null,
    val retold: String? = null,
    val prompted: String? = null,
    val grammarDate: String? = null,
    val retells: Int? = null,
    val streak: Int? = null,
) {
    fun toJson(): JsonObject = buildJsonObject {
        if (kept) put("kept", true); if (active) put("active", true); if (needs) put("needs", true)
        if (responded) put("responded", true); if (said) put("said", true); if (spoken) put("spoken", true)
        due?.let { put("due", it) }; date?.let { put("date", it) }; last?.let { put("last", it) }
        retold?.let { put("retold", it) }; prompted?.let { put("prompted", it) }; grammarDate?.let { put("grammarDate", it) }
        retells?.let { put("retells", it.coerceIn(0, 1000)) }; streak?.let { put("streak", it.coerceIn(0, 1000)) }
    }

    companion object {
        fun from(o: JsonObject): Memory {
            fun b(k: String) = (o[k] as? JsonPrimitive)?.takeIf { !it.isString }?.booleanOrNull == true
            fun d(k: String) = (o[k] as? JsonPrimitive)?.takeIf { it.isString }?.content?.takeIf(Days::isDate)
            fun n(k: String) = (o[k] as? JsonPrimitive)?.takeIf { !it.isString }?.doubleOrNull?.takeIf { it.isFinite() }?.let { floor(it).coerceIn(0.0, 1000.0).toInt() }
            return Memory(
                b("kept"), b("active"), b("needs"), b("responded"), b("said"), b("spoken"),
                d("due"), d("date"), d("last"), d("retold"), d("prompted"), d("grammarDate"), n("retells"), n("streak"),
            )
        }
    }
}

data class Answer(val choice: Int, val aided: Boolean)

/** The open check (`course.quiz`); [feedback] means the last answer is being shown. */
data class Quiz(val type: String, val key: String, val answers: List<Answer> = emptyList(), val hint: Boolean = false, val feedback: Boolean = false) {
    fun toJson(): JsonObject = buildJsonObject {
        put("type", type); put("key", key)
        put("answers", JsonArray(answers.map { a -> buildJsonObject { put("choice", a.choice); put("aided", a.aided) } }))
        put("hint", hint)
        // The web stores `feedback:false` on a fresh quiz; its normaliser keeps it only once answered.
        if (answers.isNotEmpty()) put("feedback", feedback)
    }
}

/** First answer to one course question (`course.first[key]`). */
data class FirstAnswer(val correct: Boolean, val kind: String?, val date: String)

data class Passed(val date: String, val audio: Boolean)

data class LevelScore(val date: String, val correct: Int, val independent: Boolean)

/**
 * `S.course` (journey.js `normalise` shape). [toJson] writes exactly the keys and value shapes the
 * web app and WebNormaliser keep, in the web's key order, so saving never loses or invents data.
 * The `retell` view is screen state only: it is never saved (the web reloads it as the map).
 */
data class Course(
    val level: String = "N5",
    val unit: String? = null,
    val line: String? = null,
    val view: String = "map",
    val part: Int = 0,
    val grammar: List<String> = emptyList(),
    val memory: Map<String, Memory> = emptyMap(),
    val links: Map<String, String> = emptyMap(),
    val seen: List<String> = emptyList(),
    val retired: List<String> = emptyList(),
    val spoken: List<String> = emptyList(),
    val first: Map<String, FirstAnswer> = emptyMap(),
    val passed: Map<String, Passed> = emptyMap(),
    val scores: Map<String, LevelScore> = emptyMap(),
    val quiz: Quiz? = null,
    val kanji: Boolean = false,
    val kanaRows: List<Int> = emptyList(),
    val kanaRow: Int = 0,
) {
    val seenSet: Set<String> by lazy { seen.toHashSet() }
    val retiredSet: Set<String> by lazy { retired.toHashSet() }

    fun toJson(): JsonObject = buildJsonObject {
        put("level", level)
        put("unit", unit?.let(::JsonPrimitive) ?: JsonNull)
        put("line", line?.let(::JsonPrimitive) ?: JsonNull)
        put("view", if (view in SAVED_VIEWS) view else "map")
        put("revision", 4)
        put("part", part)
        put("grammar", strings(grammar))
        put("memory", JsonObject(memory.mapValues { it.value.toJson() }))
        put("links", JsonObject(links.mapValues { JsonPrimitive(it.value) }))
        put("seen", strings(seen))
        put("retired", strings(retired))
        put("spoken", strings(spoken))
        put("first", JsonObject(first.mapValues { (_, f) ->
            buildJsonObject { put("correct", f.correct); f.kind?.let { put("kind", it) }; put("date", f.date) }
        }))
        put("passed", JsonObject(passed.mapValues { (_, p) -> buildJsonObject { put("date", p.date); put("audio", p.audio) } }))
        put("scores", JsonObject(scores.mapValues { (_, s) -> buildJsonObject { put("date", s.date); put("correct", s.correct); put("independent", s.independent) } }))
        put("quiz", quiz?.toJson() ?: JsonNull)
        put("kanji", kanji)
        put("kanaRows", JsonArray(kanaRows.map(::JsonPrimitive)))
        put("kanaRow", kanaRow)
    }

    companion object {
        /** Views the web normaliser restores; anything else reloads as the map. */
        val SAVED_VIEWS = setOf("map", "lesson", "quiz", "kana", "grammar", "words")

        private fun strings(list: List<String>) = JsonArray(list.map(::JsonPrimitive))

        /** Reads an already-normalised course object (UserState.course), tolerating missing keys. */
        fun from(o: JsonObject): Course {
            fun str(k: String) = (o[k] as? JsonPrimitive)?.takeIf { it.isString }?.content
            fun bool(e: JsonElement?) = (e as? JsonPrimitive)?.takeIf { !it.isString }?.booleanOrNull == true
            fun int(e: JsonElement?) = (e as? JsonPrimitive)?.takeIf { !it.isString }?.doubleOrNull?.takeIf { it.isFinite() && it == floor(it) }?.toInt()
            fun list(k: String) = (o[k] as? JsonArray)?.mapNotNull { (it as? JsonPrimitive)?.takeIf { p -> p.isString }?.content } ?: emptyList()
            fun objects(k: String) = (o[k] as? JsonObject)?.mapNotNull { (id, v) -> (v as? JsonObject)?.let { id to it } } ?: emptyList()
            val quiz = (o["quiz"] as? JsonObject)?.let { q ->
                val type = (q["type"] as? JsonPrimitive)?.takeIf { it.isString }?.content ?: return@let null
                val key = (q["key"] as? JsonPrimitive)?.takeIf { it.isString }?.content ?: return@let null
                val answers = (q["answers"] as? JsonArray)?.mapNotNull { a ->
                    val ao = a as? JsonObject ?: return@mapNotNull null
                    val c = int(ao["choice"])?.takeIf { it in 0..2 } ?: return@mapNotNull null
                    Answer(c, bool(ao["aided"]))
                } ?: emptyList()
                Quiz(type, key, answers, bool(q["hint"]), answers.isNotEmpty() && bool(q["feedback"]))
            }
            return Course(
                level = str("level") ?: "N5",
                unit = str("unit"),
                line = str("line"),
                view = str("view") ?: "map",
                part = int(o["part"])?.coerceAtLeast(0) ?: 0,
                grammar = list("grammar"),
                memory = objects("memory").associate { (id, v) -> id to Memory.from(v) },
                links = (o["links"] as? JsonObject)?.mapNotNull { (k, v) -> (v as? JsonPrimitive)?.takeIf { it.isString }?.content?.let { k to it } }?.toMap() ?: emptyMap(),
                seen = list("seen"),
                retired = list("retired"),
                spoken = list("spoken"),
                first = objects("first").mapNotNull { (k, v) ->
                    val c = (v["correct"] as? JsonPrimitive)?.takeIf { !it.isString }?.booleanOrNull ?: return@mapNotNull null
                    val date = (v["date"] as? JsonPrimitive)?.takeIf { it.isString }?.content ?: return@mapNotNull null
                    k to FirstAnswer(c, (v["kind"] as? JsonPrimitive)?.takeIf { it.isString }?.content, date)
                }.toMap(),
                passed = objects("passed").mapNotNull { (k, v) ->
                    val date = (v["date"] as? JsonPrimitive)?.takeIf { it.isString }?.content ?: return@mapNotNull null
                    k to Passed(date, bool(v["audio"]))
                }.toMap(),
                scores = objects("scores").mapNotNull { (k, v) ->
                    val date = (v["date"] as? JsonPrimitive)?.takeIf { it.isString }?.content ?: return@mapNotNull null
                    k to LevelScore(date, int(v["correct"]) ?: 0, bool(v["independent"]))
                }.toMap(),
                quiz = quiz,
                kanji = bool(o["kanji"]),
                kanaRows = (o["kanaRows"] as? JsonArray)?.mapNotNull { int(it) } ?: emptyList(),
                kanaRow = int(o["kanaRow"]) ?: 0,
            )
        }
    }
}
