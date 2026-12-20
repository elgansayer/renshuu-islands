package com.elgansayer.renshuuislands.tts.providers

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.elgansayer.renshuuislands.core.providers.ProviderId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.providerStore: DataStore<Preferences> by preferencesDataStore(name = "provider_prefs")

/** One provider's consent: the choice, when it was made and which consent text was shown. */
data class ProviderConsent(val granted: Boolean, val changedAtMs: Long, val textVersion: String)

/**
 * Provider consent and the native-only provider options that the web settings have no field for.
 * Nothing here is a secret; keys live in SecretStore.
 */
data class ProviderPrefsState(
    val consents: Map<ProviderId, ProviderConsent> = emptyMap(),
    /** Gemini speech model; empty means the web default (gemini-3.8-flash-tts). */
    val geminiModel: String = "",
    /** Azure voice for English lines; empty means en-GB-SoniaNeural. */
    val azureEnglishVoice: String = "",
) {
    /** Consent counts only if it was given to the consent text shown now. */
    fun consented(p: ProviderId): Boolean =
        consents[p]?.let { it.granted && it.textVersion == ProviderCatalog.of(p).consentVersion } ?: false

    /** Values for [com.elgansayer.renshuuislands.core.providers.ProviderSettings.read]; empty if not native. */
    fun extra(key: String): String = when (key) {
        "geminiModel" -> geminiModel
        "azureEnglishVoice" -> azureEnglishVoice
        else -> ""
    }
}

/** DataStore file "provider_prefs". Safe to construct more than once: the store is per process. */
class ProviderPrefs(context: Context) {
    private val store = context.applicationContext.providerStore

    private fun granted(p: ProviderId) = booleanPreferencesKey("consent_${p.web}")
    private fun at(p: ProviderId) = longPreferencesKey("consent_${p.web}_at")
    private fun version(p: ProviderId) = stringPreferencesKey("consent_${p.web}_version")
    private val geminiModel = stringPreferencesKey("gemini_model")
    private val azureEnglishVoice = stringPreferencesKey("azure_english_voice")

    val state: Flow<ProviderPrefsState> = store.data.map { p ->
        ProviderPrefsState(
            consents = ProviderId.entries.mapNotNull { id ->
                val g = p[granted(id)] ?: return@mapNotNull null
                id to ProviderConsent(g, p[at(id)] ?: 0L, p[version(id)] ?: "")
            }.toMap(),
            geminiModel = p[geminiModel] ?: "",
            azureEnglishVoice = p[azureEnglishVoice] ?: "",
        )
    }

    suspend fun current(): ProviderPrefsState = state.first()

    /** Records consent (or its withdrawal) with the time and the consent text version shown. */
    suspend fun setConsent(provider: ProviderId, granted: Boolean, textVersion: String, nowMs: Long = System.currentTimeMillis()) {
        store.edit { p ->
            p[granted(provider)] = granted
            p[at(provider)] = nowMs
            p[version(provider)] = textVersion
        }
    }

    suspend fun setGeminiModel(value: String) { store.edit { it[geminiModel] = value.trim() } }
    suspend fun setAzureEnglishVoice(value: String) { store.edit { it[azureEnglishVoice] = value.trim() } }

    /** Forgets every consent and option (for example on Reset). Keys are cleared separately. */
    suspend fun clear() { store.edit { it.clear() } }
}
