package com.elgansayer.renshuuislands.core.lesson

import com.elgansayer.renshuuislands.core.backup.UserState
import com.elgansayer.renshuuislands.core.backup.WebNormaliser
import com.elgansayer.renshuuislands.core.content.objects
import com.elgansayer.renshuuislands.core.content.str
import com.elgansayer.renshuuislands.core.session.WalkActions
import com.elgansayer.renshuuislands.core.time.Days
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull

/** One card of the pattern matrix, the escalator or a story (web data.js `verbs`, `escalator`, `monologues`). */
data class PatternLine(val label: String?, val kana: String, val ttsText: String, val english: String, val note: String?) {
    companion object {
        fun from(o: JsonObject) = PatternLine(
            label = o.str("label") ?: o.str("title"),
            kana = o.str("kana") ?: "",
            ttsText = o.str("ttsText") ?: o.str("tts") ?: "",
            english = o.str("english") ?: "",
            note = o.str("note"),
        )
    }
}

data class Verb(val id: String, val kana: String, val english: String, val forms: List<PatternLine>)
data class Story(val id: String, val title: String, val description: String, val lines: List<PatternLine>)

/** The three pattern sets. Built from the content documents `legacy.verbs`, `legacy.escalator`, `legacy.monologues`. */
data class PatternBook(val verbs: List<Verb>, val escalator: List<PatternLine>, val stories: List<Story>) {
    companion object {
        fun from(verbs: JsonElement?, escalator: JsonElement?, monologues: JsonElement?) = PatternBook(
            verbs = verbs?.objects().orEmpty().map { v ->
                Verb(v.str("id") ?: "", v.str("kana") ?: "", v.str("english") ?: "", (v["forms"] ?: JsonArray(emptyList())).objects().map(PatternLine::from))
            },
            escalator = escalator?.objects().orEmpty().map(PatternLine::from),
            stories = monologues?.objects().orEmpty().map { m ->
                Story(m.str("id") ?: "", m.str("title") ?: "", m.str("description") ?: "", (m["lines"] ?: JsonArray(emptyList())).objects().map(PatternLine::from))
            },
        )
    }
}

/** Sub-tabs of the Patterns tab, in the web order (app.js:574). The web starts on [MATRIX]. */
enum class PatternMode(val web: String, val label: String) {
    MONOLOGUES("monologues", "Connected stories"), MATRIX("matrix", "Verb patterns"), ESCALATOR("escalator", "Build it up");

    companion object {
        fun of(web: String?): PatternMode? = entries.firstOrNull { it.web == web }
    }
}

/** A story's saved progress (`S.storyProgress[id]`): followed steps, whole listens, last day. */
data class StoryProgress(val steps: List<Int> = emptyList(), val listens: Long = 0, val lastSeen: String? = null) {
    fun json(): JsonObject = buildJsonObject {
        put("steps", JsonArray(steps.map(::JsonPrimitive)))
        put("listens", WebNormaliser.num(listens.toDouble()))
        put("lastSeen", lastSeen?.let(::JsonPrimitive) ?: JsonNull)
    }

    companion object {
        fun from(e: JsonElement?): StoryProgress? {
            val o = e as? JsonObject ?: return null
            val steps = (o["steps"] as? JsonArray)?.mapNotNull { (it as? JsonPrimitive)?.takeIf { p -> !p.isString }?.intOrNull } ?: emptyList()
            val listens = ((o["listens"] as? JsonPrimitive)?.takeIf { !it.isString }?.doubleOrNull ?: 0.0).toLong()
            return StoryProgress(steps, listens, o.str("lastSeen"))
        }
    }
}

/**
 * Pure ports of the Patterns tab (app.js:569-583 `storyLines`, `storyView`, `patterns`,
 * `patternCard`, `patternSet`, `playPatterns`) and its actions (app.js:709-714, 762-769).
 */
object Patterns {
    /** Story span choices (app.js:572). `null` is the whole story (`'all'`). */
    val SPANS: List<Pair<Int?, String>> = listOf(2 to "Two sentences", 4 to "Four sentences", null to "Whole story")

    /** app.js:37 `storySentenceId`: progress and passes of a story line use this ID. */
    fun storyLineId(story: Story, index: Int): String = "story-${story.id}-$index"

    /** app.js:569 `storyLines`. */
    fun storyLines(story: Story, span: Int?): List<PatternLine> = if (span == null) story.lines else story.lines.take(span)

    /** app.js:576 `patternSet`. */
    fun patternSet(book: PatternBook, mode: PatternMode, verb: Int, monologue: Int, span: Int?): List<PatternLine> = when (mode) {
        PatternMode.MATRIX -> book.verbs.getOrNull(verb)?.forms.orEmpty()
        PatternMode.ESCALATOR -> book.escalator
        PatternMode.MONOLOGUES -> book.stories.getOrNull(monologue)?.let { storyLines(it, span) }.orEmpty()
    }

    /** app.js:574 `patternCard` label. */
    fun cardLabel(line: PatternLine, index: Int): String = line.label ?: "Step ${index + 1}"

    /** Accessible name of a card's play button (app.js:574 `aria-label`). */
    fun audioLabel(line: PatternLine, index: Int): String = "Listen to " + (line.label ?: "sentence ${index + 1}")

    /** Section title and subtitle per mode (app.js:572). */
    fun title(mode: PatternMode): Pair<String, String> = when (mode) {
        PatternMode.MATRIX -> "Eight ways to make it yours" to "Hear each form in a complete sentence."
        PatternMode.ESCALATOR -> "One sentence, six steps" to "Try a new sentence shape when you are ready."
        PatternMode.MONOLOGUES -> "Two sentences. Then a little more." to "Stay with a familiar topic as the passage grows."
    }

    /** The pause after each line while playing a set (app.js:580). */
    fun gapMs(mode: PatternMode, s: UserState): Int = if (mode == PatternMode.MONOLOGUES) 650 else s.settingNumber("shadowGap").toInt().coerceAtLeast(0)
    fun gapLabel(mode: PatternMode): String = if (mode == PatternMode.MONOLOGUES) "Next sentence" else "Your turn"

    /** Recall mask (app.js:574, 764-765, 768): a card is hidden while the mask is on and it is not revealed. */
    fun hidden(mask: Boolean, unmasked: Set<Int>, index: Int): Boolean = mask && index !in unmasked

    fun progress(s: UserState, story: Story): StoryProgress = StoryProgress.from(s.storyProgress[story.id]) ?: StoryProgress()

    /** The step recorded for a span: its line count (app.js:572, 714). */
    fun stepFor(story: Story, span: Int?): Int = storyLines(story, span).size

    /** app.js:572: the check mark beside a span (`steps.includes(v==='all' ? lines.length : v)`). */
    fun spanDone(s: UserState, story: Story, span: Int?): Boolean = (span ?: story.lines.size) in progress(s, story).steps

    private fun withStory(s: UserState, story: Story, p: StoryProgress): UserState =
        s.copy(storyProgress = JsonObject(s.storyProgress + (story.id to p.json())))

    /**
     * app.js:714 `story-followed`: record the step (once), the day, and an input touch for each
     * line shown. A personal check-in: no listen, no pass and never a known mark.
     */
    fun followed(s: UserState, story: Story, span: Int?, day: String): UserState {
        if (!Days.isDate(day)) return s
        val n = stepFor(story, span)
        val p = progress(s, story)
        var next = withStory(s, story, p.copy(steps = if (n in p.steps) p.steps else p.steps + n, lastSeen = day))
        for (i in 0 until n) next = WalkActions.touch(next, "input", storyLineId(story, i), day)
        return next
    }

    fun followedToast(n: Int): String = "$n connected sentences marked as followed. Your next step is ready when you are."

    /** app.js:581: a passage played to the end adds one story listen and the day. */
    fun listenedWhole(s: UserState, story: Story, day: String): UserState {
        if (!Days.isDate(day)) return s
        val p = progress(s, story)
        return withStory(s, story, p.copy(listens = minOf(1_000_000L, p.listens + 1), lastSeen = day))
    }

    /** Followed steps across all stories (app.js:532 progress view). */
    fun stepsFollowed(s: UserState): Int = s.storyProgress.values.sumOf { StoryProgress.from(it)?.steps?.size ?: 0 }

    /** app.js:710 `two-story`: the second story, two sentences, English hidden. */
    const val TWO_STORY_INDEX = 1
    const val TWO_STORY_SPAN = 2
}
