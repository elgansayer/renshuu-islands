package com.elgansayer.shimasanpo.core.offline

import com.elgansayer.shimasanpo.core.content.Island
import com.elgansayer.shimasanpo.core.content.Sentence
import com.elgansayer.shimasanpo.core.course.CourseBook
import com.elgansayer.shimasanpo.core.exams.ExamCentre
import com.elgansayer.shimasanpo.core.exams.PaperBank
import com.elgansayer.shimasanpo.core.support.TestData
import com.elgansayer.shimasanpo.core.walk.ClipPlanner
import com.elgansayer.shimasanpo.core.walk.Lang
import com.elgansayer.shimasanpo.core.words.WordsFixture
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OfflineCatalogTest {
    private object Shared {
        val book: CourseBook by lazy {
            val json = TestData.json("book").jsonObject
            CourseBook.from(TestData.catalog, json["exams"]!!.jsonObject, json["syllabary"]!!.jsonArray)
        }
        val papers: PaperBank by lazy { PaperBank.of(TestData.json("papers").jsonObject) }
        val catalog: OfflineCatalog by lazy {
            OfflineCatalog(book, TestData.catalog::builtinLines, WordsFixture.words + WordsFixture.extra, WordsFixture.kanji, papers)
        }
        val levels: Map<String, List<SpeechItem>> by lazy { book.levels.associateWith(catalog::level) }
    }

    private fun items(level: String) = Shared.levels.getValue(level)

    @Test fun everyLevelHasItsOwnDistinctNonBlankClips() {
        assertEquals(listOf("N5", "N4", "N3", "N2"), Shared.book.levels)
        for ((level, list) in Shared.levels) {
            assertTrue("$level is empty", list.isNotEmpty())
            assertEquals("$level repeats a clip", list.size, list.toSet().size)
            assertTrue("$level has a blank clip", list.all { it.text.isNotBlank() })
        }
    }

    @Test fun islandLinesTitlesAndWordsAreIncluded() {
        val n5 = items("N5").toSet()
        val hello = TestData.catalog.builtinSentence("n5-hello-1")!!
        assertTrue(SpeechItem(hello.ttsText, Lang.JA) in n5)
        assertTrue(SpeechItem(hello.english, Lang.EN) in n5)
        assertTrue(SpeechItem(ClipPlanner.title(TestData.catalog.courseIslands.first { it.id == "n5-hello" }), Lang.EN) in n5)
        val token = hello.tokens.first()
        assertTrue(SpeechItem(token.tts.ifEmpty { token.kana }, Lang.JA) in n5)
        assertTrue(SpeechItem(token.meaning, Lang.EN) in n5)
        // Every built-in line is in its own level's download.
        for (s in TestData.catalog.allSentences) {
            val level = items(s.level).toSet()
            assertTrue("${s.id} Japanese", SpeechItem(s.ttsText, Lang.JA) in level)
            assertTrue("${s.id} English", SpeechItem(s.english, Lang.EN) in level)
        }
    }

    @Test fun dictionaryWordsAndKanjiCuesAreIncluded() {
        for (w in WordsFixture.words + WordsFixture.extra) {
            val level = items(w.level).toSet()
            assertTrue("${w.jp} reading", SpeechItem(w.k, Lang.JA) in level)
            assertTrue("${w.jp} meaning", SpeechItem(w.meaning, Lang.EN) in level)
        }
        val k = WordsFixture.kanji
        val all = Shared.levels.values.flatten().toSet()
        for (c in k.cues.keys) {
            if (k.info(c) != null && k.cue(c).isNotBlank()) assertTrue("cue for $c", SpeechItem(k.cue(c), Lang.EN) in all)
        }
    }

    @Test fun examOptionsCanBeHeardInAnyOrderFromDownloadedClips() {
        for ((level, forms) in Shared.papers.papers) {
            val set = items(level).toSet()
            for (q in forms.flatten()) {
                assertTrue(SpeechItem(q.script, Lang.JA) in set)
                val order = q.options.indices.reversed().toList()
                for (text in ExamCentre.optionsAloud(q, order)) assertTrue("$level option \"$text\"", SpeechItem(text, Lang.JA) in set)
                for ((text, lang) in ExamCentre.explanation(q)) assertTrue(SpeechItem(text, lang) in set)
                for (text in ExamCentre.readAloud(q)) assertTrue(SpeechItem(text, Lang.JA) in set)
            }
            assertTrue(SpeechItem(ExamCentre.AUDIO_CHECK, Lang.JA) in set)
        }
    }

    @Test fun courseFollowUpsChecksAndKanaGuideAreIncluded() {
        val book = Shared.book
        val u = book.units.first { it.follow.isNotEmpty() }
        assertTrue(SpeechItem(u.follow, Lang.JA) in items(u.level))
        assertTrue(SpeechItem(u.followEn, Lang.EN) in items(u.level))
        val listening = book.units.flatMap { x -> x.questions.filter { it.listening }.map { x.level to it } }.first()
        assertTrue(SpeechItem(listening.second.written, Lang.JA) in items(listening.first))
        val pair = book.syllabary.first().pairs.first()
        assertTrue(SpeechItem(pair.tts, Lang.JA) in items("N5"))
    }

    @Test fun personalIslandsCoverTheirLinesAndLinesAddedToBuiltInIslands() {
        val island = Island("mine-1", "My café", "", "", "mine", "personal", null, "#ffffff", "", null, null, custom = true)
        fun line(id: String, islandId: String, ja: String, en: String) =
            Sentence(id, islandId, "N5", ja, en, emptyList(), null, emptyList(), null, null, custom = true, raw = JsonObject(emptyMap()))
        val items = Shared.catalog.personal(
            listOf(island),
            listOf(line("a", "mine-1", "コーヒーをください。", "Coffee, please."), line("b", "n5-hello", "よろしく。", "Nice to meet you.")),
        )
        assertEquals(
            listOf(
                SpeechItem("My café", Lang.EN), SpeechItem("コーヒーをください。", Lang.JA), SpeechItem("Coffee, please.", Lang.EN),
                SpeechItem("よろしく。", Lang.JA), SpeechItem("Nice to meet you.", Lang.EN),
            ),
            items,
        )
    }

    /** Prints the size of each level's download (for the docs and the size estimate). */
    @Test fun reportSizes() {
        for ((level, list) in Shared.levels) {
            val mb = OfflineSize.bytes(list, 1f) / 1_000_000
            val chars = OfflineSize.characters(list, Lang.entries.toSet())
            println("offline $level: ${list.size} clips, about $mb MB, $chars characters")
        }
    }
}
