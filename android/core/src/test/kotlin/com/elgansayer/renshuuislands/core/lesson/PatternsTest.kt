package com.elgansayer.renshuuislands.core.lesson

import com.elgansayer.renshuuislands.core.backup.UserState
import com.elgansayer.renshuuislands.core.backup.WebNormaliser
import com.elgansayer.renshuuislands.core.content.parseObject
import com.elgansayer.renshuuislands.core.progress.Progress
import com.elgansayer.renshuuislands.core.support.Ids
import com.elgansayer.renshuuislands.core.support.TestData
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Patterns tab and story rules. Web cases from web/tests/app.test.mjs are cited by line. */
class PatternsTest {
    private val day = "2026-12-08"
    private val legacy = TestData.json("legacy").jsonObject
    private val book = PatternBook.from(legacy["verbs"], legacy["escalator"], legacy["monologues"])

    @Test fun bookMatchesTheWebData() {
        assertEquals(8, book.verbs.size)
        assertTrue(book.verbs.all { it.forms.size == 8 })
        assertEquals(listOf("Plain", "Polite", "Negative", "Polite negative", "Past", "Please", "Want to", "Can"), book.verbs[0].forms.map { it.label })
        assertEquals("パンを食べる。", book.verbs[0].forms[0].ttsText)
        assertEquals(6, book.escalator.size)
        assertEquals("Start with a useful sentence. Say it smoothly.", book.escalator[0].note)
        assertEquals(listOf("intro", "day", "weekend", "mywork"), book.stories.map { it.id })
        assertEquals(6, book.stories[0].lines.size)
    }

    // app.js:569 `storyLines`, app.js:576 `patternSet`, app.js:574 `patternCard`.
    @Test fun patternSetsAndLabels() {
        val story = book.stories[1]
        assertEquals(2, Patterns.storyLines(story, 2).size)
        assertEquals(4, Patterns.storyLines(story, 4).size)
        assertEquals(story.lines, Patterns.storyLines(story, null))
        assertEquals(book.verbs[2].forms, Patterns.patternSet(book, PatternMode.MATRIX, 2, 0, 2))
        assertEquals(book.escalator, Patterns.patternSet(book, PatternMode.ESCALATOR, 2, 0, 2))
        assertEquals(story.lines.take(2), Patterns.patternSet(book, PatternMode.MONOLOGUES, 0, 1, 2))
        assertEquals("Step 3", Patterns.cardLabel(story.lines[2], 2))
        assertEquals("Statement", Patterns.cardLabel(book.escalator[0], 0))
        assertEquals("Listen to sentence 1", Patterns.audioLabel(story.lines[0], 0))
        assertEquals("Listen to Can", Patterns.audioLabel(book.verbs[0].forms[7], 7))
        assertEquals("story-day-4", Patterns.storyLineId(story, 4))
        assertEquals(PatternMode.MATRIX, PatternMode.of("matrix"))
        assertEquals(650, Patterns.gapMs(PatternMode.MONOLOGUES, UserState()))
        assertEquals(2500, Patterns.gapMs(PatternMode.MATRIX, UserState()))
    }

    // app.js:764-768: the mask hides kana until a card is revealed; mask, verb and tab changes clear reveals.
    @Test fun recallMask() {
        assertFalse(Patterns.hidden(false, emptySet(), 0))
        assertTrue(Patterns.hidden(true, emptySet(), 0))
        assertFalse(Patterns.hidden(true, setOf(0), 0))
        assertTrue(Patterns.hidden(true, setOf(0), 1))
    }

    // app.test.mjs:379 "connected-story steps survive save/load without being counted as listening-test proof"
    @Test fun twoStoryFollowedSurvivesSaveAndLoadWithoutKnownProof() {
        val story = book.stories[Patterns.TWO_STORY_INDEX]
        var s = Patterns.followed(UserState(), story, Patterns.TWO_STORY_SPAN, day)
        assertEquals(listOf(2), Patterns.progress(s, story).steps)
        assertEquals(day, Patterns.progress(s, story).lastSeen)
        val storyIds = story.lines.indices.map { Patterns.storyLineId(story, it) }.toSet()
        val overview = Progress.overview(s.progress, s.activity, storyIds, day, 2)
        assertEquals(0, overview.checkedKnown)
        assertEquals(0, overview.known)
        assertEquals(2, overview.today)
        assertTrue(s.passes.isEmpty())
        assertTrue(s.progress.records.isEmpty())
        // Following the same step again adds no duplicate step.
        s = Patterns.followed(s, story, 2, day)
        assertEquals(listOf(2), Patterns.progress(s, story).steps)
        val back = WebNormaliser.normalise(WebNormaliser.toWebJson(s, null), Ids.ids).state
        assertEquals(s.storyProgress, back.storyProgress)
        assertEquals(listOf(2), Patterns.progress(back, story).steps)
    }

    // app.js:572: the whole-story step is the story's line count; app.js:581: whole listens.
    @Test fun storyProgressMatchesTheWebShapeAndRoundTrips() {
        val story = book.stories[0]
        var s = Patterns.followed(UserState(), story, null, day)
        s = Patterns.followed(s, story, 4, "2026-12-09")
        s = Patterns.listenedWhole(s, story, "2026-12-10")
        s = Patterns.listenedWhole(Patterns.followed(s, book.stories[2], 2, day), book.stories[2], day)
        assertTrue(Patterns.spanDone(s, story, null))
        assertTrue(Patterns.spanDone(s, story, 4))
        assertFalse(Patterns.spanDone(s, story, 2))
        assertEquals(3, Patterns.stepsFollowed(s))
        val expected = buildJsonObject {
            put("steps", JsonArray(listOf(JsonPrimitive(6), JsonPrimitive(4))))
            put("listens", JsonPrimitive(1))
            put("lastSeen", JsonPrimitive("2026-12-10"))
        }
        assertEquals(expected, s.storyProgress["intro"])
        assertEquals(listOf("intro", "weekend"), s.storyProgress.keys.toList())
        val back = WebNormaliser.normalise(WebNormaliser.toWebJson(s, null), Ids.ids).state
        assertEquals(s.storyProgress, back.storyProgress)
        assertEquals(s.storyProgress.toString(), back.storyProgress.toString())
        // A second pass through the normaliser is also unchanged.
        assertEquals(back.storyProgress, WebNormaliser.normalise(WebNormaliser.toWebJson(back, null), Ids.ids).state.storyProgress)
    }

    // The web load (app.js:677) keeps a web-written entry as it is; reading it back gives the same values.
    @Test fun readsAWebWrittenEntry() {
        val raw = parseObject("""{"steps":[2,4],"listens":3,"lastSeen":null}""")
        val p = StoryProgress.from(raw)!!
        assertEquals(StoryProgress(listOf(2, 4), 3, null), p)
        assertEquals(raw, p.json())
        assertEquals(StoryProgress(), StoryProgress.from(JsonObject(mapOf("steps" to JsonNull))))
    }

    @Test fun invalidDayChangesNothing() {
        val s = UserState()
        assertEquals(s, Patterns.followed(s, book.stories[0], 2, ""))
        assertEquals(s, Patterns.listenedWhole(s, book.stories[0], "yesterday"))
    }
}
