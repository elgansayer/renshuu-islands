package com.elgansayer.shimasanpo.core.ai

import java.net.URLEncoder

/**
 * Reporting AI output (Google Play's AI-generated content policy): the learner flags a generated
 * island, sound hook or coach reply inside the app, the app hides it at once, and the report
 * reaches the developer as a prefilled GitHub issue (`.github/ISSUE_TEMPLATE/ai-content-report.yml`).
 * A report carries only the reported text, the reason, the learner's note and the app version:
 * never a key, progress or anything else from the phone.
 */
object AiReport {
    const val ISSUES = "https://github.com/elgansayer/shima-sanpo/issues/new"
    const val TEMPLATE = "ai-content-report.yml"
    /** Characters the learner can type as a note. */
    const val MAX_NOTE = 500
    /**
     * Encoded lengths of the two free-text fields. A kana character becomes nine characters once
     * percent-encoded, so the limits apply after encoding; together they keep the whole address
     * under about 6,000 characters, inside what GitHub's prefill accepts.
     */
    const val MAX_CONTENT_ENCODED = 4000
    const val MAX_NOTE_ENCODED = 1500

    enum class Reason(val label: String) {
        OFFENSIVE("Offensive, hateful or harassing"),
        SEXUAL("Sexual content"),
        HARMFUL("Dangerous, violent or harmful"),
        WRONG("Wrong or misleading Japanese"),
        OTHER("Something else"),
    }

    enum class Feature(val label: String) {
        ISLAND("Lab island"),
        SOUND_HOOK("Memory hook"),
        QUESTION("Lab question"),
        COACH_FEEDBACK("Coach feedback"),
        COACH_REPLY("Coach conversation reply"),
    }

    /** The prefilled issue form. Field ids match the template's `id:` keys. */
    fun issueUrl(feature: Feature, reason: Reason, content: String, note: String, appVersion: String): String {
        val fields = linkedMapOf(
            "template" to TEMPLATE,
            "title" to "AI content report: ${feature.label}",
            "feature" to feature.label,
            "reason" to reason.label,
            "version" to appVersion,
        )
        val encoded = fields.mapValues { encode(it.value) } +
            mapOf("content" to clipEncoded(content, MAX_CONTENT_ENCODED), "note" to clipEncoded(note, MAX_NOTE_ENCODED))
        val order = listOf("template", "title", "feature", "reason", "content", "note", "version")
        return ISSUES + "?" + order.mapNotNull { k -> encoded[k]?.takeIf { it.isNotEmpty() }?.let { "$k=$it" } }.joinToString("&")
    }

    /** The same report as plain text, for the clipboard when the phone has no browser. */
    fun plainText(feature: Feature, reason: Reason, content: String, note: String, appVersion: String): String =
        listOfNotNull(
            "Shima Sanpo AI content report (app $appVersion)",
            "Where: ${feature.label}",
            "Reason: ${reason.label}",
            "",
            content.trim(),
            note.trim().takeIf { it.isNotEmpty() }?.let { "\nNote: $it" },
            "",
            "Report at: https://github.com/elgansayer/shima-sanpo/issues",
        ).joinToString("\n")

    /** The encoded text, cut at a whole character with an ellipsis when it is longer than [max]. */
    internal fun clipEncoded(text: String, max: Int): String {
        val t = text.trim()
        val full = encode(t)
        if (full.length <= max) return full
        val room = max - encode("…").length
        var used = 0
        var i = 0
        while (i < t.length) {
            val end = t.offsetByCodePoints(i, 1)
            val piece = encode(t.substring(i, end)).length
            if (used + piece > room) break
            used += piece
            i = end
        }
        return encode(t.substring(0, i).trimEnd() + "…")
    }

    /**
     * RFC 3986 percent-encoding: a space is %20, never `+`. The String charset overload, because
     * the Charset one only exists from Android 13 and this module runs on Android 8.
     */
    private fun encode(value: String): String = URLEncoder.encode(value, "UTF-8").replace("+", "%20")
}
