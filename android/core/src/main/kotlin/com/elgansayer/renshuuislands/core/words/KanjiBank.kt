package com.elgansayer.renshuuislands.core.words

import com.elgansayer.renshuuislands.core.time.Days
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.put

/** One character's schedule: `{step 0..6, manual, last, due}`. */
data class KanjiRecord(val step: Int = 0, val manual: Boolean = false, val last: String? = null, val due: String? = null)

/** The saved study set: up to five characters and the one in progress. */
data class KanjiSession(val keys: List<String>, val at: Int)

data class KanjiSummary(val unlocked: Int, val marked: Int, val retained: Int, val due: Int)

/**
 * `S.kanji` (kanji.js `clean()` shape): writing mode, furigana, per-character records, the last
 * character viewed and the active set. [toJson] produces exactly what `WebNormaliser` keeps.
 */
data class KanjiBank(
    val mode: String = LEARNED,
    val ruby: Boolean = true,
    val records: Map<String, KanjiRecord> = emptyMap(),
    val last: String? = null,
    val session: KanjiSession? = null,
) {
    /** Unlocked: marked known, or passed both checks at least once (`step > 0`). */
    fun known(k: String): Boolean = records[k]?.let { it.manual || it.step > 0 } == true

    fun due(k: String, today: String): Boolean = records[k]?.due?.let { it <= today } == true

    fun status(k: String, today: String): String {
        val r = records[k]
        return when {
            due(k, today) -> "Due now"
            r?.manual == true -> "Marked known"
            r != null && r.step >= 2 -> "Retained"
            known(k) -> "Unlocked"
            r != null -> "Learning"
            else -> "New"
        }
    }

    fun summary(today: String): KanjiSummary = KanjiSummary(
        unlocked = records.keys.count(::known),
        marked = records.values.count { it.manual },
        retained = records.values.count { it.step >= 2 },
        due = records.keys.count { due(it, today) },
    )

    /**
     * kanji.js `grade`: a pass advances one step (not twice on the same day); a miss, a relearn or
     * a manual mark resets to step 0. Manual marks are due in seven days, others by [DAYS].
     */
    fun grade(k: String, correct: Boolean, manual: Boolean, today: String): KanjiBank {
        val prev = records[k]
        val step = when {
            !correct || manual -> 0
            prev != null && prev.step > 0 && prev.last == today -> prev.step
            else -> minOf((prev?.step ?: 0) + 1, 6)
        }
        val due = Days.add(today, if (manual) 7 else DAYS[step])
        return copy(records = records + (k to KanjiRecord(step, manual, today, due)))
    }

    /**
     * Applies the change from [before] to [after] onto this (newer) bank, so a screen working from
     * a slightly older copy never undoes a change that was saved in the meantime.
     */
    fun rebase(before: KanjiBank, after: KanjiBank): KanjiBank = copy(
        mode = if (before.mode != after.mode) after.mode else mode,
        ruby = if (before.ruby != after.ruby) after.ruby else ruby,
        records = records + after.records.filter { (k, v) -> before.records[k] != v },
        last = if (before.last != after.last) after.last else last,
        session = if (before.session != after.session) after.session else session,
    )

    fun toJson(): JsonObject = buildJsonObject {
        put("mode", mode)
        put("ruby", ruby)
        put("records", JsonObject(records.mapValues { (_, r) ->
            buildJsonObject {
                put("step", r.step); put("manual", r.manual)
                put("last", r.last?.let(::JsonPrimitive) ?: JsonNull); put("due", r.due?.let(::JsonPrimitive) ?: JsonNull)
            }
        }))
        put("last", last?.let(::JsonPrimitive) ?: JsonNull)
        put("session", session?.let { s -> buildJsonObject { put("keys", JsonArray(s.keys.map(::JsonPrimitive))); put("at", s.at) } } ?: JsonNull)
    }

    companion object {
        const val KANA = "kana"
        const val LEARNED = "learned"
        const val ALL = "all"
        /** Review interval in days by step. */
        val DAYS = listOf(0, 1, 3, 7, 14, 30, 60)

        private fun JsonObject.text(k: String): String? = (this[k] as? JsonPrimitive)?.takeIf { it.isString }?.contentOrNull

        /** Reads an already normalised `S.kanji`; anything malformed falls back to the defaults. */
        fun from(json: JsonObject): KanjiBank {
            val records = (json["records"] as? JsonObject)?.mapNotNull { (k, v) ->
                val o = v as? JsonObject ?: return@mapNotNull null
                k to KanjiRecord(
                    step = (o["step"] as? JsonPrimitive)?.intOrNull?.takeIf { it in 0..6 } ?: 0,
                    manual = (o["manual"] as? JsonPrimitive)?.booleanOrNull == true,
                    last = o.text("last"), due = o.text("due"),
                )
            }?.toMap() ?: emptyMap()
            val session = (json["session"] as? JsonObject)?.let { s ->
                val keys = (s["keys"] as? JsonArray)?.mapNotNull { (it as? JsonPrimitive)?.contentOrNull } ?: emptyList()
                val at = (s["at"] as? JsonPrimitive)?.intOrNull ?: 0
                if (keys.isEmpty() || at !in keys.indices) null else KanjiSession(keys, at)
            }
            return KanjiBank(
                mode = json.text("mode")?.takeIf { it in setOf(KANA, LEARNED, ALL) } ?: LEARNED,
                ruby = (json["ruby"] as? JsonPrimitive)?.booleanOrNull != false,
                records = records, last = json.text("last"), session = session,
            )
        }
    }
}
