package com.elgansayer.renshuuislands.core.walk

import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.intOrNull

enum class WalkMode(val web: String) { LISTEN("listen"), REPEAT("repeat"), SHADOW("shadow"), RECALL("recall");
    companion object { fun fromWeb(s: String?) = entries.firstOrNull { it.web == s } }
}

enum class WalkScope(val web: String) { ALL("all"), LEVEL("level"), ISLAND("island");
    companion object { fun fromWeb(s: String?) = entries.firstOrNull { it.web == s } }
}

/** Listen order. `null` in the web state means "English first" when bilingual (the original default). */
enum class ListenOrder(val web: String) { JA_EN("ja-en"), GUIDED("guided");
    companion object { fun fromWeb(s: String?) = entries.firstOrNull { it.web == s } }
}

/**
 * Port of `RIWalk.clean` (web/src/walk.js). Field names and allowed values are identical so the
 * web backup's `walk` object round-trips. `id` is the bookmark line ID, `done` marks end of route.
 */
data class WalkSettings(
    val id: String? = null,
    val done: Boolean = false,
    val playerVersion: Int = 3,
    val gap: Int = 2000,
    val answer: Int = 5000,
    val order: ListenOrder? = null,
    val listenCount: Int = 2,
    val mode: WalkMode = WalkMode.LISTEN,
    val scope: WalkScope = WalkScope.ALL,
    val mix: Boolean = false,
    val announce: Boolean = false,
    val meaning: Boolean = false,
    val bilingual: Boolean = true,
    val englishOnly: Boolean = false,
    /** Native only: a speaking break after every [talkEvery] lines; 0 is off. */
    val talkEvery: Int = 0,
    /** Native only: length of the speaking break in seconds. */
    val talkSeconds: Int = 60,
) {
    companion object {
        val GAP_CHOICES = listOf(0, 500, 1000, 1500, 2000, 3000, 4000, 5000, 6000, 8000, 10000)
        val TALK_EVERY_CHOICES = listOf(0, 5, 10, 20)
        val TALK_SECONDS_CHOICES = listOf(30, 60, 120)
        val ANSWER_CHOICES = listOf(2000, 3000, 4000, 5000, 6000, 8000, 10000, 15000)

        /** Recommended one-tap routine for new installs: Guided bilingual practice. */
        val NEW_INSTALL = WalkSettings(order = ListenOrder.GUIDED)

        /**
         * Exact port of `clean(raw, valid)`. [raw] is the stored JSON object or null for a fresh state;
         * [validIds] decides whether the bookmark still exists.
         */
        fun clean(raw: JsonObject?, validIds: (String) -> Boolean): WalkSettings {
            fun p(k: String): JsonPrimitive? = raw?.get(k) as? JsonPrimitive
            fun intOf(k: String): Int? = p(k)?.takeIf { !it.isString }?.let { prim ->
                prim.intOrNull ?: prim.content.toDoubleOrNull()?.takeIf { d -> d == Math.floor(d) }?.toInt()
            }
            fun isTrue(k: String) = p(k)?.takeIf { !it.isString }?.booleanOrNull == true
            fun strOf(k: String) = p(k)?.takeIf { it.isString }?.content
            val rawId = strOf("id")
            val id = if (rawId != null && validIds(rawId)) rawId else null
            val gap = intOf("gap").takeIf { it in GAP_CHOICES } ?: 2000
            val answer = intOf("answer").takeIf { it in ANSWER_CHOICES } ?: 5000
            val order = ListenOrder.fromWeb(strOf("order"))
            // listenCount: raw?.listenCount===2 || !raw ? 2 : 1
            val listenCount = if (raw == null || intOf("listenCount") == 2) 2 else 1
            val mode = WalkMode.entries.firstOrNull { it != WalkMode.LISTEN && it.web == strOf("mode") } ?: WalkMode.LISTEN
            val scope = WalkScope.entries.firstOrNull { it != WalkScope.ALL && it.web == strOf("scope") } ?: WalkScope.ALL
            // bilingual: raw?.bilingual ?? (raw ? raw.meaning===true : true)
            val bilingualRaw: JsonElement? = raw?.get("bilingual")
            val bilingual: Boolean = when {
                raw == null -> true
                bilingualRaw == null || bilingualRaw is JsonNull -> isTrue("meaning")
                else -> truthy(bilingualRaw)
            }
            return WalkSettings(
                id = id,
                done = id != null && isTrue("done"),
                playerVersion = 3,
                gap = gap,
                answer = answer,
                order = order,
                listenCount = listenCount,
                mode = mode,
                scope = scope,
                mix = isTrue("mix"),
                announce = isTrue("announce"),
                meaning = isTrue("meaning"),
                bilingual = bilingual,
                englishOnly = isTrue("englishOnly"),
                talkEvery = intOf("talkEvery").takeIf { it in TALK_EVERY_CHOICES } ?: 0,
                talkSeconds = intOf("talkSeconds").takeIf { it in TALK_SECONDS_CHOICES } ?: 60,
            )
        }

        /** JavaScript truthiness for a JSON value (used where the web code keeps a raw value). */
        fun truthy(e: JsonElement): Boolean = when (e) {
            is JsonNull -> false
            is JsonPrimitive -> when {
                e.isString -> e.content.isNotEmpty()
                e.booleanOrNull != null -> e.booleanOrNull!!
                else -> e.content.toDoubleOrNull()?.let { it != 0.0 && !it.isNaN() } ?: true
            }
            else -> true
        }
    }
}

/** The subset of `S.settings` the sequencer reads (web defaults where the backup omits them). */
data class PracticeSettings(
    val shadowReps: Int = 3,
    val shadowGap: Int = 2500,
    val handsFreeGap: Int = 3000,
    val handsFreeJpReps: Int = 1,
)
