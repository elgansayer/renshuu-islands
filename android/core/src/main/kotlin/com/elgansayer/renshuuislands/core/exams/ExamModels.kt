package com.elgansayer.renshuuislands.core.exams

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.put

/** One mock-paper item. In the data the correct choice is always `options[0]`; display order is shuffled. */
data class ExamItem(
    val kind: String,
    val type: String,
    val passage: String,
    val ask: String,
    val options: List<String>,
    val why: String,
    val spoken: String?,
) {
    val listening: Boolean get() = kind == "Listening"
    /** exam.js testsKanji: these questions are answered before any read-aloud help. */
    val testsKanji: Boolean get() = type in KANJI_TYPES
    /** exam.js `script`: what a listening item (or a results replay) speaks. */
    val script: String get() = spoken?.takeIf { it.isNotEmpty() } ?: "$passage。$ask"

    companion object {
        private val KANJI_TYPES = setOf("Kanji reading", "Spelling", "Word formation")
        fun from(o: JsonObject) = ExamItem(
            kind = o.s("kind") ?: "",
            type = o.s("type") ?: "",
            passage = o.s("passage") ?: "",
            ask = o.s("ask") ?: "",
            options = (o["options"] as? JsonArray)?.mapNotNull { (it as? JsonPrimitive)?.takeIf { p -> p.isString }?.content } ?: emptyList(),
            why = o.s("why") ?: "",
            spoken = o.s("spoken"),
        )
        private fun JsonObject.s(k: String) = (this[k] as? JsonPrimitive)?.takeIf { it.isString }?.content
    }
}

/** RI_PAPERS: level to five forms, each a list of items. */
class PaperBank(val papers: Map<String, List<List<ExamItem>>>) {
    fun paper(level: String, form: Int): List<ExamItem> = papers[level]?.getOrNull(form) ?: emptyList()
    fun forms(level: String): Int = papers[level]?.size ?: 0

    companion object {
        fun of(raw: Map<String, List<List<JsonObject>>>) = PaperBank(raw.mapValues { (_, forms) -> forms.map { f -> f.map(ExamItem::from) } })
        fun of(raw: JsonObject) = PaperBank(raw.mapValues { (_, v) ->
            (v as? JsonArray)?.map { f -> (f as? JsonArray)?.mapNotNull { (it as? JsonObject)?.let(ExamItem::from) } ?: emptyList() } ?: emptyList()
        })
    }
}

/**
 * One attempt (`S.exams.active` or a history entry). Indexes in [flag], [played], [revealed] and
 * [answers] refer to positions in [ids]; answers hold the ORIGINAL option index (0 is correct)
 * or -1. [order] maps display position to original option index and exists only while active.
 * [until] is the wall-clock deadline (epoch ms) of the running timed section.
 */
data class ExamRun(
    val mode: String,
    val form: Int,
    val level: String,
    val ids: List<Int>,
    val at: Int,
    val flag: List<Int>,
    val date: String,
    val played: List<Int>,
    val revealed: List<Int>,
    val pause: Boolean,
    val answers: List<Int>,
    val order: List<List<Int>>? = null,
    val until: Long? = null,
) {
    val timed: Boolean get() = mode == ExamCentre.TIMED

    /** Same key order as WebNormaliser.normaliseExams so a save survives normalisation byte for byte. */
    fun toJson(active: Boolean): JsonObject = buildJsonObject {
        put("mode", mode); put("form", form); put("level", level)
        put("ids", ints(ids)); put("at", at); put("flag", ints(flag)); put("date", date)
        put("played", ints(played)); put("revealed", ints(revealed)); put("pause", pause)
        put("answers", ints(answers))
        if (active) {
            order?.let { o -> put("order", JsonArray(o.map(::ints))) }
            if (timed && !pause && until != null) put("until", until)
        }
    }

    private fun ints(l: List<Int>) = JsonArray(l.map(::JsonPrimitive))
}

/** `S.exams`: the selected level, finished attempts (newest first, at most 80) and the active one. */
data class ExamsState(val level: String = "N5", val history: List<ExamRun> = emptyList(), val active: ExamRun? = null) {
    fun toJson(): JsonObject = buildJsonObject {
        put("level", level)
        put("history", JsonArray(history.map { it.toJson(false) }))
        put("active", active?.toJson(true) ?: JsonNull)
    }
}

/** Lenient readers for stored JSON; anything malformed reads as missing. */
internal object J {
    fun prim(e: JsonElement?) = e as? JsonPrimitive
    fun str(e: JsonElement?): String? = prim(e)?.takeIf { it.isString }?.content
    fun num(e: JsonElement?): Double? = prim(e)?.takeIf { !it.isString }?.doubleOrNull?.takeIf { it.isFinite() }
    fun bool(e: JsonElement?): Boolean = prim(e)?.takeIf { !it.isString }?.booleanOrNull == true
    /** JS `Number.isInteger(x) && x >= 0 && x < n`. */
    fun int(e: JsonElement?, n: Int): Int? = num(e)?.takeIf { it == kotlin.math.floor(it) && it >= 0 && it < n }?.toInt()
    /** exam.js `clean`: valid indexes below [n], first occurrence kept. */
    fun clean(e: JsonElement?, n: Int): List<Int> = (e as? JsonArray)?.mapNotNull { int(it, n) }?.distinct() ?: emptyList()
}
