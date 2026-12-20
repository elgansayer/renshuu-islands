package com.elgansayer.renshuuislands.core.walk

import com.elgansayer.renshuuislands.core.content.bool
import com.elgansayer.renshuuislands.core.content.int
import com.elgansayer.renshuuislands.core.content.str
import com.elgansayer.renshuuislands.core.support.TestData
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Test

/** data/player-cases.json: nine golden sequences produced by the web RIWalk.clips. */
class PlayerCasesTest {
    private val cases = TestData.json("player-cases").jsonArray.map { it.jsonObject }

    @Test fun allNineGoldenSequencesMatchExactly() {
        assertEquals(9, cases.size)
        cases.forEachIndexed { n, case ->
            val walk = WalkSettings.clean(case["walk"]!!.jsonObject) { true }
            val st = case["settings"]!!.jsonObject
            val settings = PracticeSettings(st.int("shadowReps")!!, st.int("shadowGap")!!, st.int("handsFreeGap")!!, st.int("handsFreeJpReps")!!)
            val line = TestData.catalog.builtinSentence(case.str("lineId")!!)!!
            val actual = ClipPlanner.clips(walk, settings, line)
            val expected = case["clips"]!!.jsonArray.map { it.jsonObject }
            assertEquals("case $n length", expected.size, actual.size)
            expected.zip(actual).forEachIndexed { i, (e, a) ->
                val where = "case $n clip $i"
                assertEquals(where, e.str("text"), a.text)
                assertEquals(where, e.str("lang"), a.lang.tag)
                assertEquals(where, e.int("gap"), a.gapMs)
                assertEquals(where, e.str("label"), a.label)
                assertEquals(where, e.str("phase"), a.phase.web)
                assertEquals(where, e.int("rep"), a.rep)
            }
        }
    }

    @Test fun guidedExampleFromTheBriefPlaysJapaneseEnglishAnswerJapanese() {
        val walk = WalkSettings.NEW_INSTALL
        val line = TestData.catalog.allSentences.first { it.ttsText.startsWith("駅は") || it.ttsText.contains("どこですか") }
        val clips = ClipPlanner.clips(walk, PracticeSettings(), line)
        assertEquals(listOf(Lang.JA, Lang.EN, Lang.JA), clips.map { it.lang })
        assertEquals(listOf(2000, 5000, 2000), clips.map { it.gapMs })
        assertEquals(listOf(Phase.MODEL, Phase.PROMPT, Phase.FINISH), clips.map { it.phase })
        assertEquals(line.ttsText, clips[0].text)
        assertEquals(line.english, clips[1].text)
    }

    @Test fun announceAddsTitleOnlyForFirstLineOrStart() {
        val walk = WalkSettings(announce = true)
        val island = TestData.catalog.courseIslands[1]
        val lines = TestData.catalog.builtinLines(island.id)
        val section = Section(island, lines[0])
        val first = ClipPlanner.clips(walk, PracticeSettings(), lines[0], section)
        assertEquals(Phase.TITLE, first[0].phase)
        assertEquals("Level N5. Island ${island.number}. ${island.name}", first[0].text)
        assertEquals(Phase.PROMPT, ClipPlanner.clips(walk, PracticeSettings(), lines[3], section)[0].phase)
        assertEquals(Phase.TITLE, ClipPlanner.clips(walk, PracticeSettings(), lines[3], section, starting = true)[0].phase)
    }

    @Test fun repeatGapZeroFallsBackTo2500AndShadowNeedsTwoPlays() {
        val line = TestData.catalog.courseIslands.first().let { TestData.catalog.builtinLines(it.id)[0] }
        val repeat = ClipPlanner.clips(WalkSettings(mode = WalkMode.REPEAT), PracticeSettings(shadowReps = 1, shadowGap = 0), line)
        assertEquals(listOf(2500), repeat.map { it.gapMs })
        val shadow = ClipPlanner.clips(WalkSettings(mode = WalkMode.SHADOW, gap = 0), PracticeSettings(shadowReps = 1), line)
        assertEquals(2, shadow.size)
    }

    @Test fun neverReadsJapaneseWithEnglishVoice() {
        val line = TestData.catalog.builtinLines(TestData.catalog.courseIslands[5].id)[2]
        for (mode in WalkMode.entries) for (order in listOf(null, ListenOrder.JA_EN, ListenOrder.GUIDED)) for (bi in listOf(true, false)) {
            ClipPlanner.clips(WalkSettings(mode = mode, order = order, bilingual = bi, meaning = bi, announce = true), PracticeSettings(), line, Section(TestData.catalog.courseIslands[5], line)).forEach {
                when (it.lang) {
                    Lang.JA -> assertEquals(line.ttsText, it.text)
                    Lang.EN -> assert(it.text == line.english || it.phase == Phase.TITLE)
                }
            }
        }
    }
}
