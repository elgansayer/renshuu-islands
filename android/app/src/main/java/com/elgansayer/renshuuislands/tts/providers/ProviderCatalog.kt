package com.elgansayer.renshuuislands.tts.providers

import com.elgansayer.renshuuislands.core.providers.ProviderId

/**
 * What each provider receives, where it goes, what it may cost and the consent sentence the
 * learner agrees to. Changing any of this text must change [consentVersion], which asks for
 * consent again.
 */
data class ProviderInfo(
    val id: ProviderId,
    val title: String,
    val sends: String,
    val where: String,
    val cost: String,
    val privacy: String,
    val consentText: String,
    val consentVersion: String,
    val keyLabel: String?,
    /** Where the learner creates a key, opened from the key field. */
    val keyUrl: String? = null,
)

object ProviderCatalog {
    private const val VERSION = "2026-12-20"

    private const val SENDS_CLOUD = "The text of each line you play, and the voice settings below. Japanese lines, and English lines in lessons that include English. Nothing else about you or your progress."
    private const val SENDS_LOCAL = "The text of each Japanese line you play, and the speaker ID below. English lines keep using the voice on this phone."
    private const val KEY_NOTE = "Your key is encrypted on this phone. It is sent only to this provider, is never included in backups and is not shown again after you save it."

    val all: List<ProviderInfo> = listOf(
        ProviderInfo(
            ProviderId.GEMINI, "Gemini",
            SENDS_CLOUD,
            "Google's Gemini API at generativelanguage.googleapis.com, over an encrypted (HTTPS) connection.",
            "Charged to your Google AI account at Google's current rates. Free-tier limits may apply.",
            "Google handles the text under its Gemini API terms. On unpaid tiers Google may use it to improve its services. $KEY_NOTE",
            "I agree that Renshuu Islands may send the text of lines I play to Google's Gemini API using my own key, and that Google may charge my account.",
            "gemini-$VERSION", "Gemini API key",
            keyUrl = "https://aistudio.google.com/apikey",
        ),
        ProviderInfo(
            ProviderId.OPENAI, "OpenAI",
            SENDS_CLOUD,
            "OpenAI's API at api.openai.com, over an encrypted (HTTPS) connection.",
            "Charged to your OpenAI account for each request, at OpenAI's current rates.",
            "OpenAI handles the text under its API terms. This is an AI-generated voice. $KEY_NOTE",
            "I agree that Renshuu Islands may send the text of lines I play to OpenAI using my own key, and that OpenAI may charge my account.",
            "openai-$VERSION", "OpenAI API key",
            keyUrl = "https://platform.openai.com/api-keys",
        ),
        ProviderInfo(
            ProviderId.AZURE, "Azure Speech",
            SENDS_CLOUD,
            "Microsoft Azure Speech in the region you choose (for example japaneast.tts.speech.microsoft.com), over an encrypted (HTTPS) connection.",
            "Charged to your Azure subscription per character. A free tier may apply.",
            "Microsoft handles the text under the terms of your Azure subscription. $KEY_NOTE",
            "I agree that Renshuu Islands may send the text of lines I play to Microsoft Azure Speech using my own key, and that Microsoft may charge my subscription.",
            "azure-$VERSION", "Azure Speech key",
            keyUrl = "https://portal.azure.com/#create/Microsoft.CognitiveServicesSpeechServices",
        ),
        ProviderInfo(
            ProviderId.ELEVEN, "ElevenLabs",
            SENDS_CLOUD,
            "ElevenLabs at api.elevenlabs.io, over an encrypted (HTTPS) connection.",
            "Uses credits from your ElevenLabs plan.",
            "ElevenLabs handles the text under its terms. $KEY_NOTE",
            "I agree that Renshuu Islands may send the text of lines I play to ElevenLabs using my own key, and that ElevenLabs may use my plan's credits.",
            "eleven-$VERSION", "ElevenLabs API key",
            keyUrl = "https://elevenlabs.io/app/settings/api-keys",
        ),
        ProviderInfo(
            ProviderId.VOICEVOX, "VOICEVOX",
            SENDS_LOCAL,
            "A VOICEVOX engine at the address below, which must be on this phone (127.0.0.1 or localhost). The connection is plain HTTP inside the phone.",
            "Free. Each voice has its own licence and credit rules; check them before sharing audio.",
            "The text stays on this phone unless your server sends it elsewhere. No key is needed.",
            "I agree that Renshuu Islands may send the text of Japanese lines I play to the VOICEVOX server at the address below.",
            "voicevox-$VERSION", null,
        ),
        ProviderInfo(
            ProviderId.AIVIS, "AivisSpeech",
            SENDS_LOCAL,
            "An AivisSpeech engine at the address below, which must be on this phone (127.0.0.1 or localhost). The connection is plain HTTP inside the phone.",
            "Free. Each voice model has its own licence; check it before sharing audio.",
            "The text stays on this phone unless your server sends it elsewhere. No key is needed.",
            "I agree that Renshuu Islands may send the text of Japanese lines I play to the AivisSpeech server at the address below.",
            "aivis-$VERSION", null,
        ),
    )

    fun of(id: ProviderId): ProviderInfo = all.first { it.id == id }
}
