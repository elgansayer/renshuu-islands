package com.elgansayer.renshuuislands.core.backup

import com.elgansayer.renshuuislands.core.content.Island
import com.elgansayer.renshuuislands.core.content.Sentence
import com.elgansayer.renshuuislands.core.content.str
import com.elgansayer.renshuuislands.core.progress.DayActivity
import com.elgansayer.renshuuislands.core.progress.ListeningSession
import com.elgansayer.renshuuislands.core.progress.ProgressState
import com.elgansayer.renshuuislands.core.walk.PracticeSettings
import com.elgansayer.renshuuislands.core.walk.WalkSettings
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.doubleOrNull

/** Identifiers of the bundled content that learner records may refer to. */
data class ContentIds(
    /** Built-in island IDs: legacy islands plus the 620 course units. */
    val builtinIslandIds: Set<String>,
    /** Course units: ID to (level, story). */
    val courseUnits: Map<String, Pair<String, Boolean>>,
    /** Every built-in line ID (legacy and course). */
    val builtinSentenceIds: Set<String>,
    /** The 9,300 course line IDs. */
    val coreSentenceIds: Set<String>,
    /** Story (monologue) ID to line count. */
    val stories: Map<String, Int>,
    val kanjiChars: Set<String>,
    val wordIds: Set<String>,
    /** Papers per level and item count per paper. */
    val papers: Map<String, List<Int>>,
)

/**
 * The learner's state `S` in normalised web form. Field names and JSON shapes follow the web
 * app so backups round-trip. Native-only preferences live in [native] and are never sent to the
 * web-format export.
 */
data class UserState(
    val activeIslandId: String = "routine",
    val tab: String = "shadow",
    val settings: JsonObject = WebNormaliser.defaultSettings(),
    val comprehension: Map<String, Int> = emptyMap(),
    val speaking: Map<String, Int> = emptyMap(),
    val passes: Map<String, Int> = emptyMap(),
    val favorites: List<String> = emptyList(),
    val mnemonics: Map<String, String> = emptyMap(),
    val vocabMissed: Map<String, String> = emptyMap(),
    val customIslands: List<JsonObject> = emptyList(),
    val customSentences: List<JsonObject> = emptyList(),
    val activity: Map<String, DayActivity> = emptyMap(),
    val progress: ProgressState = ProgressState(),
    val storyProgress: JsonObject = JsonObject(emptyMap()),
    val savedAt: String? = null,
    val course: JsonObject = WebNormaliser.defaultCourse(),
    val exams: JsonObject = WebNormaliser.defaultExams(),
    val dictionary: JsonObject = JsonObject(emptyMap()),
    val walk: WalkSettings = WalkSettings.NEW_INSTALL,
    val kanji: JsonObject = WebNormaliser.defaultKanji(),
    /** Unknown top-level fields from an imported backup, kept for recovery and reported. */
    val retained: JsonObject = JsonObject(emptyMap()),
    /** Native only (backup field `listening`): timed outside-listening sessions. */
    val listening: List<ListeningSession> = emptyList(),
) {
    val islands: List<Island> get() = customIslands.map { Island.from(it, custom = true) }
    val sentences: List<Sentence> get() = customSentences.map { Sentence.from(it, custom = true) }

    fun setting(key: String): JsonPrimitive? = settings[key] as? JsonPrimitive
    fun settingNumber(key: String): Double = setting(key)?.doubleOrNull ?: (WebNormaliser.defaultSettings()[key] as JsonPrimitive).doubleOrNull!!
    fun settingBool(key: String): Boolean = setting(key)?.booleanOrNull ?: false
    fun settingString(key: String): String = setting(key)?.takeIf { it.isString }?.content ?: ""

    val speed: Float get() = settingNumber("speed").toFloat()
    val practice: PracticeSettings
        get() = PracticeSettings(
            shadowReps = settingNumber("shadowReps").toInt(),
            shadowGap = settingNumber("shadowGap").toInt(),
            handsFreeGap = settingNumber("handsFreeGap").toInt(),
            handsFreeJpReps = settingNumber("handsFreeJpReps").toInt(),
        )

    val courseLevel: String get() = course.str("level") ?: "N5"
    val links: Map<String, String>
        get() = (course["links"] as? JsonObject)?.mapNotNull { (k, v) -> (v as? JsonPrimitive)?.content?.let { k to it } }?.toMap() ?: emptyMap()
    val retired: Set<String>
        get() = (course["retired"] as? JsonArray)?.mapNotNull { (it as? JsonPrimitive)?.content }?.toSet() ?: emptySet()
}
