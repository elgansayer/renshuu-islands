package com.elgansayer.renshuuislands.ai

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.elgansayer.renshuuislands.core.ai.AiTerms
import com.elgansayer.renshuuislands.core.ai.ConsentRecord
import com.elgansayer.renshuuislands.core.ai.ConsentTerms
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.aiStore: DataStore<Preferences> by preferencesDataStore(name = "ai_prefs")

/** Consent decisions for the optional AI helper and online speech recognition. Both start off. */
data class AiPrefsState(val records: Map<String, ConsentRecord> = emptyMap()) {
    fun record(terms: ConsentTerms): ConsentRecord? = records[terms.id]
    fun accepts(terms: ConsentTerms): Boolean = terms.accepts(records[terms.id])
}

/**
 * DataStore file "ai_prefs" (native only, never in backups). Nothing here is a secret: the Gemini
 * key lives in SecretStore under `geminiKey`, shared with the Gemini voice.
 */
class AiPrefs(context: Context) {
    private val store = context.applicationContext.aiStore

    private fun granted(t: ConsentTerms) = booleanPreferencesKey("consent_${t.id}")
    private fun at(t: ConsentTerms) = longPreferencesKey("consent_${t.id}_at")
    private fun version(t: ConsentTerms) = stringPreferencesKey("consent_${t.id}_version")

    val state: Flow<AiPrefsState> = store.data.map { p ->
        AiPrefsState(
            TERMS.mapNotNull { t ->
                val g = p[granted(t)] ?: return@mapNotNull null
                t.id to ConsentRecord(g, p[version(t)] ?: "", p[at(t)] ?: 0L)
            }.toMap(),
        )
    }

    suspend fun current(): AiPrefsState = state.first()

    /** Records consent (or its withdrawal) with the time and the version of the terms shown. */
    suspend fun setConsent(terms: ConsentTerms, granted: Boolean, nowMs: Long = System.currentTimeMillis()) {
        store.edit { p ->
            p[granted(terms)] = granted
            p[at(terms)] = nowMs
            p[version(terms)] = terms.version
        }
    }

    /** Forgets every decision (for example on Reset). The key is cleared separately. */
    suspend fun clear() { store.edit { it.clear() } }

    companion object {
        val TERMS = listOf(AiTerms.gemini, AiTerms.onlineSpeech)
        /** SecretStore name of the learner's Gemini key (the web's `secrets.geminiKey`). */
        const val GEMINI_KEY = "geminiKey"
    }
}
