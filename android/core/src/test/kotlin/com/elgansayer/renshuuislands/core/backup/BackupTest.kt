package com.elgansayer.renshuuislands.core.backup

import com.elgansayer.renshuuislands.core.content.RiJson
import com.elgansayer.renshuuislands.core.content.parseObject
import com.elgansayer.renshuuislands.core.progress.Progress
import com.elgansayer.renshuuislands.core.support.Ids
import com.elgansayer.renshuuislands.core.walk.WalkMode
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

/** Synthetic fixtures only (ported from tests/app.test.mjs legacyFixture); never a real backup. */
class BackupTest {
    private val ids = Ids.ids

    private val legacyFixture = """
    {"version":1,"activeIslandId":"routine","tab":"shadow","settings":{"autoAudio":false,"provider":"azure","azureVoice":"ja-JP-KeitaNeural","fontSize":52},
     "comprehension":{"routine-1":2},"speaking":{"routine-1":1},"passes":{"routine-1":9},
     "favorites":["routine-1"],"mnemonics":{"まいあさ":"Morning sound hook"},"vocabMissed":{"まいあさ":"2026-12-09"},
     "customIslands":[{"id":"custom-existing","name":"My trip","kana":"わたしの たび","description":"Words I saved","color":"#9dbb8d"}],
     "customSentences":[{"id":"custom-existing-1","islandId":"custom-existing","level":"N5","english":"The coffee is good.","ttsText":"コーヒーはおいしい。","blankIndex":1,"distractors":["を","で","に"],"patternNote":"A useful sentence.","tokens":[{"kana":"コーヒー","romaji":"koohii","pos":"noun","meaning":"coffee","tts":"コーヒー"},{"kana":"は","romaji":"wa","pos":"particle","meaning":"topic","tts":"わ"},{"kana":"おいしい","romaji":"oishii","pos":"adjective","meaning":"good","tts":"美味しい"}]}],
     "activity":{"2026-12-07":{"shadow":9,"recall":1,"practice":2,"ids":["routine-1"]}}}
    """.trimIndent()

    @Test fun legacyFixtureMigratesLikeTheWebApp() {
        val r = WebNormaliser.normalise(parseObject(legacyFixture), ids)
        val s = r.state
        assertEquals(2, s.comprehension["routine-1"])
        assertEquals(1, s.speaking["routine-1"])
        assertEquals(9, s.passes["routine-1"])
        assertEquals(listOf("routine-1"), s.favorites)
        assertEquals("ja-JP-KeitaNeural", s.settingString("azureVoice"))
        assertEquals(52.0, s.settingNumber("fontSize"), 0.0)
        assertEquals("azure", s.settingString("provider"))
        assertFalse(s.settingBool("autoAudio"))
        assertEquals(0.9, s.settingNumber("speed"), 0.0)
        val island = s.customIslands.single()
        assertEquals("Mixed", island["level"]!!.jsonPrimitive.content)
        assertEquals("leaf", island["icon"]!!.jsonPrimitive.content)
        assertEquals("personal", island["track"]!!.jsonPrimitive.content)
        assertEquals(1, s.customSentences.size)
        assertTrue(s.progress.records["routine-1"]!!.legacyKnown)
        assertEquals("Known · previous progress", Progress.status(s.progress.records["routine-1"]!!).label)
        assertEquals(9.0, s.activity["2026-12-07"]!!.shadow, 0.0)
        // No saved walk object: fresh defaults (guided is a native improvement only for new installs).
        assertEquals(WalkMode.LISTEN, s.walk.mode)
        assertEquals(2, s.walk.listenCount)
    }

    @Test fun roundTripIsIdempotent() {
        val first = WebNormaliser.normalise(parseObject(legacyFixture), ids).state
        val text = BackupFile.webExport(first, 1_765_188_000_000)
        assertTrue(text.startsWith("\uFEFF"))
        val parsed = BackupFile.parse(text.toByteArray())
        val second = WebNormaliser.normalise(parsed.web, ids).state
        assertEquals(first.copy(progress = second.progress, savedAt = second.savedAt), second.copy(savedAt = second.savedAt))
        assertEquals(first.progress.records, second.progress.records)
        val again = WebNormaliser.normalise(BackupFile.parse(BackupFile.webExport(second, 1_765_188_000_000).toByteArray()).web, ids).state
        assertEquals(second, again)
    }

    @Test fun compactDoesNotRemigrateClearedLegacyKnown() {
        val s = WebNormaliser.normalise(parseObject(legacyFixture), ids).state
        val cleared = s.copy(progress = Progress.mark(s.progress, "routine-1", "learning", "2026-12-08"))
        assertFalse(cleared.progress.records["routine-1"]!!.legacyKnown)
        val back = WebNormaliser.normalise(BackupFile.parse(BackupFile.webExport(cleared, 0).toByteArray()).web, ids).state
        assertFalse(back.progress.records["routine-1"]!!.legacyKnown)
    }

    @Test fun rejectsWrongVersionDamagedInputAndOversize() {
        assertThrows(BackupException::class.java) { WebNormaliser.normalise(parseObject("""{"version":2,"customIslands":[],"customSentences":[]}"""), ids) }
        assertThrows(BackupException::class.java) { BackupFile.parse("{not json".toByteArray()) }
        assertThrows(BackupException::class.java) { BackupFile.parse(byteArrayOf(0xC3.toByte(), 0x28)) }
        assertThrows(BackupException::class.java) { BackupFile.parse(ByteArray(BackupFile.MAX_BYTES + 1)) }
        val e = assertThrows(BackupException::class.java) {
            WebNormaliser.normalise(parseObject(legacyFixture.replace("\"My trip\"", "\"私の旅\"")), ids)
        }
        assertTrue(e.message!!.contains("kana"))
    }

    @Test fun duplicateIdsAreRejected() {
        val dupIsland = legacyFixture.replace("\"custom-existing\",\"name\"", "\"n5-hello\",\"name\"")
        assertThrows(BackupException::class.java) { WebNormaliser.normalise(parseObject(dupIsland), ids) }
        val dupLine = legacyFixture.replace("\"id\":\"custom-existing-1\"", "\"id\":\"routine-1\"")
        assertThrows(BackupException::class.java) { WebNormaliser.normalise(parseObject(dupLine), ids) }
    }

    @Test fun bomAndNativeWrapperAreAccepted() {
        val s = WebNormaliser.normalise(parseObject(legacyFixture), ids).state
        val native = BackupFile.nativeExport(s, JsonObject(mapOf("lockScreenText" to JsonPrimitive("minimal"))), 0, "1.0.0")
        val p = BackupFile.parse(native.toByteArray())
        assertTrue(p.isNative)
        assertEquals("minimal", p.native!!["lockScreenText"]!!.jsonPrimitive.content)
        assertEquals(s.customSentences, WebNormaliser.normalise(p.web, ids).state.customSentences)
        assertFalse(native.contains("Key\""))
    }

    @Test fun unknownFieldsAreRetainedAndReported() {
        val r = WebNormaliser.normalise(parseObject(legacyFixture.dropLast(1) + ",\"futureFeature\":{\"x\":1}}"), ids)
        assertTrue(r.state.retained.containsKey("futureFeature"))
        assertEquals(1, r.report.unsupported.size)
    }

    @Test fun walkBookmarkAndShadowMigration() {
        val raw = parseObject(legacyFixture.dropLast(1) + ",\"walk\":{\"id\":\"n5-hello-4\",\"mode\":\"shadow\"}}")
        val s = WebNormaliser.normalise(raw, ids).state
        assertEquals("n5-hello-4", s.walk.id)
        assertEquals(WalkMode.REPEAT, s.walk.mode)
        val zero = parseObject(legacyFixture.replace("\"fontSize\":52", "\"fontSize\":52,\"shadowGap\":0").dropLast(1) + ",\"walk\":{\"mode\":\"shadow\"}}")
        assertEquals(WalkMode.SHADOW, WebNormaliser.normalise(zero, ids).state.walk.mode)
        val gone = parseObject(legacyFixture.dropLast(1) + ",\"walk\":{\"id\":\"no-such-line\"}}")
        assertNull(WebNormaliser.normalise(gone, ids).state.walk.id)
    }

    @Test fun settingsClampAndRejectUnsafeStrings() {
        val raw = parseObject(legacyFixture.replace("\"fontSize\":52", "\"fontSize\":99,\"speed\":0.1,\"geminiVoice\":\"<b>\",\"aivisUrl\":\"http://evil.example:1/\",\"voicevoxUrl\":\"http://localhost:50021/\",\"dailyGoal\":7"))
        val s = WebNormaliser.normalise(raw, ids).state
        assertEquals(68.0, s.settingNumber("fontSize"), 0.0)
        assertEquals(0.7, s.settingNumber("speed"), 0.0)
        assertEquals("Kore", s.settingString("geminiVoice"))
        assertEquals("http://127.0.0.1:10101", s.settingString("aivisUrl"))
        assertEquals("http://localhost:50021", s.settingString("voicevoxUrl"))
        assertEquals(2.0, s.settingNumber("dailyGoal"), 0.0)
    }

    @Test fun progressSafeJsonDropsPollutionAndInvalidDates() {
        val raw = parseObject(legacyFixture.dropLast(1) + ""","progress":{"records":{"routine-2":{"attempts":-3,"correct":5,"listens":2.7,"listenDays":["2026-02-29","2026-12-01","2026-12-01"],"nextReview":"bad"},"__proto__":{"parked":true}},"resume":{"islandId":"routine","day":"2026-13-01","recallQueue":["routine-1","nope"],"constructor":{"a":1}}}}""")
        val s = WebNormaliser.normalise(raw, ids).state
        val r = s.progress.records["routine-2"]!!
        assertEquals(0L, r.attempts)
        assertEquals(0L, r.correct)
        assertEquals(2L, r.listens)
        assertEquals(listOf("2026-12-01"), r.listenDays)
        assertNull(r.nextReview)
        val resume = s.progress.resume!!
        assertFalse(resume.containsKey("day"))
        assertFalse(resume.containsKey("constructor"))
        assertEquals(1, (resume["recallQueue"] as kotlinx.serialization.json.JsonArray).size)
    }

    @Test fun exportHasWebKeyOrderAndNoSecrets() {
        val s = WebNormaliser.normalise(parseObject(legacyFixture), ids).state
        val o = RiJson.parseToJsonElement(BackupFile.webExport(s, 0).removePrefix("\uFEFF")).jsonObject
        assertEquals(listOf("activeIslandId", "tab", "settings", "comprehension", "speaking", "favorites", "passes", "mnemonics", "vocabMissed",
            "customIslands", "customSentences", "activity", "progress", "storyProgress", "savedAt", "course", "exams", "dictionary", "walk", "kanji", "listening", "version", "exportedAt"), o.keys.toList())
        assertTrue(o["settings"]!!.jsonObject.keys.none { it.endsWith("Key") })
    }
}
