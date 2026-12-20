package com.elgansayer.renshuuislands.core.ai

import java.security.MessageDigest

/** One stored consent decision: the choice, when it was made and which terms were shown. */
data class ConsentRecord(val granted: Boolean, val version: String, val atMs: Long)

/**
 * Terms the learner reads before an optional online service is used. The [version] is derived
 * from every sentence shown, so any change to the wording asks for consent again; a record made
 * for older wording no longer [accepts].
 */
class ConsentTerms(
    val id: String,
    val title: String,
    val sends: String,
    val where: String,
    val cost: String,
    val privacy: String,
    val agreement: String,
) {
    val version: String = "$id-" + sha256(listOf(title, sends, where, cost, privacy, agreement).joinToString("\n")).take(16)

    /** True only for a granted record made for exactly these terms. */
    fun accepts(record: ConsentRecord?): Boolean = record != null && record.granted && record.version == version

    /** What the learner sees about an older or withdrawn decision, or null when nothing was recorded. */
    fun status(record: ConsentRecord?, formattedDate: String): String? = when {
        record == null -> null
        record.granted && record.version != version -> "These terms changed after you agreed on $formattedDate. Please read them and agree again."
        record.granted -> "You agreed on $formattedDate."
        else -> "You withdrew your agreement on $formattedDate."
    }

    private companion object {
        fun sha256(text: String): String =
            MessageDigest.getInstance("SHA-256").digest(text.toByteArray(Charsets.UTF_8)).joinToString("") { "%02x".format(it) }
    }
}

/** The two optional online services of the Coach, Lab and speaking checks. Both are off by default. */
object AiTerms {
    /** Gemini text generation (engine.js `ai()`): the only AI provider the web app uses for these features. */
    val gemini = ConsentTerms(
        id = "gemini-ai",
        title = "Gemini AI helper",
        sends = "Only the text you choose to send when you press a button: a word and its meaning for a sound hook, a transcript you paste, " +
            "your typed or transcribed coach turns with the conversation so far, or a topic. Your study level (N5 to N2) is included. " +
            "Nothing else about you or your progress, and never audio.",
        where = "Google's Gemini API at generativelanguage.googleapis.com, over an encrypted (HTTPS) connection, using your own API key.",
        cost = "Each request is charged to your Google AI account at Google's current rates. Free-tier limits may apply.",
        privacy = "Requests ask Google not to keep the exchange (store: false). Google handles the text under its Gemini API terms; " +
            "on unpaid tiers Google may use it to improve its services. AI suggestions can be wrong. Your key is encrypted on this phone, " +
            "sent only to Google, never included in backups and not shown again after you save it.",
        agreement = "I agree that Renshuu Islands may send the text I choose to Google's Gemini API using my own key, and that Google may charge my account.",
    )

    /** The phone's speech recognition service when it is not on-device. */
    val onlineSpeech = ConsentTerms(
        id = "online-speech",
        title = "Online speech recognition",
        sends = "Your voice, as audio, while the microphone is on. It stops when you finish, after a pause, or after one minute.",
        where = "This phone's speech recognition service (for example Google's), which sends the audio to its own servers to turn it into text. " +
            "Renshuu Islands does not choose that server.",
        cost = "Free from Renshuu Islands. The service may use mobile data.",
        privacy = "The recognition service's own privacy terms apply. Renshuu Islands receives only the text, keeps no recording, " +
            "and sends the text nowhere unless you then ask the AI coach.",
        agreement = "I agree that, when I press the microphone, my speech may be sent to this phone's online speech recognition service.",
    )
}
