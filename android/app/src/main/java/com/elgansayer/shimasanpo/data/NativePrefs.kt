package com.elgansayer.shimasanpo.data

import android.content.Context
import com.elgansayer.shimasanpo.core.progress.ListeningLog
import com.elgansayer.shimasanpo.core.time.ReminderTime
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.put

private val Context.nativeStore: DataStore<Preferences> by preferencesDataStore(name = "native_prefs")

/** Android-only preferences (voices, privacy, storage). Exported in the native backup only. */
data class NativeSettings(
    val onboardingDone: Boolean = false,
    val jaEngine: String = "",
    val jaVoice: String = "",
    val enEngine: String = "",
    val enVoice: String = "",
    /** "full": show the line once spoken; "private": island, line number and phase only. */
    val lockScreenText: String = "full",
    val cacheCapMb: Int = 300,
    /** Adds speaking time after long sentences in answer gaps. */
    val longSentenceTime: Boolean = false,
    /** Announce the countdown in TalkBack at most at phase changes. */
    val announcePhases: Boolean = true,
    /** "system", "light" or "dark"; empty until the learner chooses (see ThemeMode.of). */
    val themeMode: String = "",
    /** App text size in percent, applied on top of Android's font size (one of [TEXT_SCALES]). */
    val textScale: Int = 100,
    /** Daily practice reminder (a notification) at [reminderMinute] minutes after midnight. */
    val reminderOn: Boolean = false,
    val reminderMinute: Int = ReminderTime.DEFAULT,
    /** Outside-listening timer: when it ends (wall clock ms, 0 when none) and its length. */
    val listeningEndsAt: Long = 0L,
    val listeningMinutes: Int = 5,
) {
    fun toJson(): JsonObject = buildJsonObject {
        put("onboardingDone", onboardingDone); put("jaEngine", jaEngine); put("jaVoice", jaVoice)
        put("enEngine", enEngine); put("enVoice", enVoice); put("lockScreenText", lockScreenText)
        put("cacheCapMb", cacheCapMb); put("longSentenceTime", longSentenceTime); put("announcePhases", announcePhases)
        put("reminderOn", reminderOn); put("reminderMinute", reminderMinute); put("listeningMinutes", listeningMinutes)
        put("themeMode", themeMode); put("textScale", textScale)
    }

    companion object {
        val THEME_MODES = setOf("system", "light", "dark")
        val TEXT_SCALES = listOf(85, 100, 115, 130, 150)

        fun fromJson(o: JsonObject?, base: NativeSettings): NativeSettings {
            if (o == null) return base
            fun s(k: String) = (o[k] as? JsonPrimitive)?.takeIf { it.isString }?.content
            fun b(k: String) = (o[k] as? JsonPrimitive)?.booleanOrNull
            return base.copy(
                jaEngine = s("jaEngine") ?: base.jaEngine, jaVoice = s("jaVoice") ?: base.jaVoice,
                enEngine = s("enEngine") ?: base.enEngine, enVoice = s("enVoice") ?: base.enVoice,
                lockScreenText = s("lockScreenText")?.takeIf { it in setOf("full", "private") } ?: base.lockScreenText,
                cacheCapMb = (o["cacheCapMb"] as? JsonPrimitive)?.intOrNull?.coerceIn(50, 4000) ?: base.cacheCapMb,
                longSentenceTime = b("longSentenceTime") ?: base.longSentenceTime,
                announcePhases = b("announcePhases") ?: base.announcePhases,
                reminderOn = b("reminderOn") ?: base.reminderOn,
                reminderMinute = (o["reminderMinute"] as? JsonPrimitive)?.intOrNull?.takeIf(ReminderTime::valid) ?: base.reminderMinute,
                listeningMinutes = (o["listeningMinutes"] as? JsonPrimitive)?.intOrNull?.takeIf { it in 1..ListeningLog.MAX_MINUTES } ?: base.listeningMinutes,
                themeMode = s("themeMode")?.takeIf { it in THEME_MODES } ?: base.themeMode,
                textScale = (o["textScale"] as? JsonPrimitive)?.intOrNull?.takeIf { it in TEXT_SCALES } ?: base.textScale,
            )
        }
    }
}

class NativePrefs(private val context: Context) {
    private object K {
        val onboarding = booleanPreferencesKey("onboarding_done")
        val jaEngine = stringPreferencesKey("ja_engine")
        val jaVoice = stringPreferencesKey("ja_voice")
        val enEngine = stringPreferencesKey("en_engine")
        val enVoice = stringPreferencesKey("en_voice")
        val lock = stringPreferencesKey("lock_screen_text")
        val cache = intPreferencesKey("cache_cap_mb")
        val longTime = booleanPreferencesKey("long_sentence_time")
        val announce = booleanPreferencesKey("announce_phases")
        val checkpoint = stringPreferencesKey("checkpoint")
        val reminderOn = booleanPreferencesKey("reminder_on")
        val reminderMinute = intPreferencesKey("reminder_minute")
        val listeningEndsAt = longPreferencesKey("listening_ends_at")
        val listeningMinutes = intPreferencesKey("listening_minutes")
        val themeMode = stringPreferencesKey("theme_mode")
        val textScale = intPreferencesKey("text_scale")
    }

    private fun read(p: Preferences) = NativeSettings(
        onboardingDone = p[K.onboarding] ?: false,
        jaEngine = p[K.jaEngine] ?: "", jaVoice = p[K.jaVoice] ?: "",
        enEngine = p[K.enEngine] ?: "", enVoice = p[K.enVoice] ?: "",
        lockScreenText = p[K.lock] ?: "full",
        cacheCapMb = p[K.cache] ?: 300,
        longSentenceTime = p[K.longTime] ?: false,
        announcePhases = p[K.announce] ?: true,
        reminderOn = p[K.reminderOn] ?: false,
        reminderMinute = p[K.reminderMinute]?.takeIf(ReminderTime::valid) ?: ReminderTime.DEFAULT,
        listeningEndsAt = p[K.listeningEndsAt] ?: 0L,
        listeningMinutes = p[K.listeningMinutes] ?: 5,
        themeMode = p[K.themeMode]?.takeIf { it in NativeSettings.THEME_MODES } ?: "",
        textScale = p[K.textScale]?.takeIf { it in NativeSettings.TEXT_SCALES } ?: 100,
    )

    val settings: Flow<NativeSettings> = context.nativeStore.data.map(::read)

    suspend fun current(): NativeSettings = settings.first()

    suspend fun update(change: (NativeSettings) -> NativeSettings) {
        context.nativeStore.edit { p ->
            val cur = read(p)
            val n = change(cur)
            p[K.onboarding] = n.onboardingDone; p[K.jaEngine] = n.jaEngine; p[K.jaVoice] = n.jaVoice
            p[K.enEngine] = n.enEngine; p[K.enVoice] = n.enVoice; p[K.lock] = n.lockScreenText
            p[K.cache] = n.cacheCapMb; p[K.longTime] = n.longSentenceTime; p[K.announce] = n.announcePhases
            p[K.reminderOn] = n.reminderOn; p[K.reminderMinute] = n.reminderMinute
            p[K.listeningEndsAt] = n.listeningEndsAt; p[K.listeningMinutes] = n.listeningMinutes
            if (n.themeMode in NativeSettings.THEME_MODES) p[K.themeMode] = n.themeMode
            if (n.textScale in NativeSettings.TEXT_SCALES) p[K.textScale] = n.textScale
        }
    }

    val checkpoint: Flow<String?> = context.nativeStore.data.map { it[K.checkpoint] }
    suspend fun saveCheckpoint(json: String?) {
        context.nativeStore.edit { if (json == null) it.remove(K.checkpoint) else it[K.checkpoint] = json }
    }
}
