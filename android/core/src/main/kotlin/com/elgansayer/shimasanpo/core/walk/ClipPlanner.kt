package com.elgansayer.shimasanpo.core.walk

import com.elgansayer.shimasanpo.core.content.Island
import com.elgansayer.shimasanpo.core.content.Sentence

enum class Lang(val tag: String) { JA("ja-JP"), EN("en-GB");
    companion object { fun fromTag(t: String) = entries.first { it.tag == t } }
}

/**
 * What a clip is for. Matches the web `phase` strings. [TALK] is native only: a speaking break
 * between lines (see `WalkActions.withTalkBreak`) that never counts as hearing the line.
 */
enum class Phase(val web: String) { TITLE("title"), MODEL("model"), PROMPT("prompt"), TRANSLATION("translation"), REPEAT("repeat"), FINISH("finish"), TALK("talk");
    companion object { fun fromWeb(s: String) = entries.first { it.web == s } }
}

/** One spoken clip followed by [gapMs] of silence. Identical to the objects produced by `RIWalk.clips`. */
data class Clip(
    val text: String,
    val lang: Lang,
    val gapMs: Int,
    val label: String,
    val phase: Phase,
    val rep: Int? = null,
)

/** Section information used for spoken island titles. */
data class Section(val island: Island, val firstLine: Sentence)

/** Exact port of `RIWalk.clips(S, s, section, starting)`. */
object ClipPlanner {
    /** The spoken island title that opens an island when announcements are on. */
    fun title(u: Island): String = if (u.number != null && u.number != 0) "Level ${u.level}. Island ${u.number}. ${u.name}" else u.name

    fun clips(
        walk: WalkSettings,
        settings: PracticeSettings,
        s: Sentence,
        section: Section? = null,
        starting: Boolean = false,
    ): List<Clip> {
        val repeat = walk.mode == WalkMode.REPEAT
        val shadow = walk.mode == WalkMode.SHADOW
        val recall = walk.mode == WalkMode.RECALL
        val reps = when {
            shadow -> maxOf(2, settings.shadowReps)
            repeat -> settings.shadowReps
            recall -> settings.handsFreeJpReps
            else -> walk.listenCount
        }
        // settings.shadowGap||2500: a zero repeat gap falls back to 2500 in the reference.
        val gap = if (repeat) (settings.shadowGap.takeIf { it != 0 } ?: 2500) else walk.gap
        val out = ArrayList<Clip>()
        if (walk.announce && section != null && (starting || section.firstLine.id == s.id)) {
            out += Clip(title(section.island), Lang.EN, walk.gap, "Listen for the first line", Phase.TITLE)
        }
        if (walk.mode == WalkMode.LISTEN && walk.englishOnly) {
            out += Clip(s.english, Lang.EN, gap, "Next line", Phase.TRANSLATION)
            return out
        }
        if (walk.mode == WalkMode.LISTEN && walk.bilingual && walk.order != null) {
            val guided = walk.order == ListenOrder.GUIDED
            val n = if (guided) 1 else reps
            for (i in 0 until n) out += Clip(
                s.ttsText, Lang.JA, gap,
                if (!guided && i + 1 < reps) "Listen again" else "English next", Phase.MODEL, rep = i,
            )
            out += Clip(
                s.english, Lang.EN, if (guided) walk.answer else gap,
                if (guided) "Say it in Japanese" else "Next line",
                if (guided) Phase.PROMPT else Phase.TRANSLATION,
            )
            if (guided) out += Clip(s.ttsText, Lang.JA, gap, "Next line", Phase.FINISH)
            return out
        }
        val englishFirst = recall || (if (walk.mode == WalkMode.LISTEN) walk.bilingual else walk.meaning)
        if (englishFirst) out += Clip(
            s.english, Lang.EN, if (recall) settings.handsFreeGap else walk.gap,
            if (recall) "Say it in Japanese" else "Listen for the Japanese", Phase.PROMPT,
        )
        for (i in 0 until reps) out += Clip(
            s.ttsText, Lang.JA, gap,
            when {
                repeat -> "Your turn"
                i == reps - 1 -> "Next line"
                shadow -> "Speak along"
                else -> "Listen again"
            },
            if (i == reps - 1) Phase.FINISH else Phase.REPEAT, rep = i,
        )
        return out
    }
}
