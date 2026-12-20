package com.elgansayer.renshuuislands.core.ai

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Mic check (app.js 641-652), transcription (app.js 640, 658, 660) and recogniser lifecycle (app.test.mjs 299, 312). */
class SpeechRulesTest {
    private val tts = "毎朝コーヒーを飲みます。"
    private val kana = "まいあさ コーヒー を のみます。"

    @Test fun cleanDropsSpacesAndSentenceMarks() {
        assertEquals("毎朝コーヒーを飲みます", SpeechRules.clean(" 毎朝 コーヒーを、飲みます！ "))
        assertEquals("はい", SpeechRules.clean("はい\u3000?"))
    }

    @Test fun heardTextMatchesTheSpeechTextOrTheKana() {
        assertTrue(SpeechRules.matches("毎朝 コーヒーを 飲みます", listOf(tts, kana)))
        assertTrue(SpeechRules.matches("まいあさコーヒーをのみます", listOf(tts, kana)))
        assertFalse(SpeechRules.matches("毎晩コーヒーを飲みます", listOf(tts, kana)))
        assertEquals(SpeechRules.MATCHED, SpeechRules.micResult("毎朝コーヒーを飲みます。", listOf(tts)))
        assertEquals(SpeechRules.CAPTURED, SpeechRules.micResult("こんばんは", listOf(tts)))
    }

    @Test fun widthVariantsAndRecogniserCommasStillMatch() {
        assertTrue(SpeechRules.matches("ｺｰﾋｰ", listOf("コーヒー")))
        assertTrue(SpeechRules.matches("３じ，です．", listOf("3じです。")))
        assertTrue(SpeechRules.matches("「はい」", listOf("はい")))
    }

    @Test fun emptySpeechNeverMatches() {
        assertFalse(SpeechRules.matches("  。", listOf("。")))
        assertFalse(SpeechRules.matches("", listOf("")))
        assertFalse(SpeechRules.matches("はい", listOf("")))
    }

    @Test fun kanjiTranscriptsStayHidden() {
        assertEquals(SpeechRules.SPOKEN_PLACEHOLDER, SpeechRules.boxText("私は学生です"))
        assertEquals("わたし は がくせい です", SpeechRules.boxText("わたし は がくせい です"))
        assertEquals(SpeechRules.CAPTURED_HIDDEN, SpeechRules.capturedStatus("私"))
        assertEquals(SpeechRules.CAPTURED_KANA, SpeechRules.capturedStatus("わたし"))
        assertEquals("私は学生です", SpeechRules.coachText(SpeechRules.SPOKEN_PLACEHOLDER, "私は学生です"))
        assertEquals("わたし", SpeechRules.coachText("  わたし\n", "ignored"))
        assertEquals(SpeechRules.SPOKEN_TURN, SpeechRules.visibleTurn("私は学生です"))
        assertEquals("はい", SpeechRules.visibleTurn("はい"))
        assertNull(SpeechRules.showable("私"))
        assertEquals("はい", SpeechRules.showable(" はい "))
        assertEquals("はい いいえ", SpeechRules.join(listOf(" はい", "", "いいえ ")))
    }

    @Test fun timerFormatsMinutesAndSeconds() {
        assertEquals("00:07", SpeechRules.timer(7))
        assertEquals("01:00", SpeechRules.timer(60))
        assertEquals("7 seconds", SpeechRules.timerSpoken(7))
        assertEquals("1 minute", SpeechRules.timerSpoken(60))
    }

    /** app.test.mjs 312: a stale recogniser end cannot prevent the active microphone from stopping. */
    @Test fun staleEndCannotClearTheActiveSession() {
        val gate = RecognitionGate()
        val old = gate.begin()
        val active = gate.begin() // a second mic check replaces the first
        assertFalse(gate.isCurrent(old))
        assertTrue(gate.isCurrent(active))
        assertFalse(gate.ended(old)) // the old recogniser's end arrives late
        assertTrue(gate.isActive)
        assertEquals(active, gate.stop()) // hiding the app still reaches the active microphone
        assertFalse(gate.isActive)
    }

    /** app.test.mjs 299: hidden-page cleanup invalidates a pending microphone permission. */
    @Test fun stopInvalidatesAPendingPermission() {
        val gate = RecognitionGate()
        val pending = gate.begin() // waiting for the permission dialog
        assertEquals(pending, gate.stop()) // the app went to the background
        assertFalse(gate.isCurrent(pending)) // a late grant must not start the microphone
        assertNull(gate.stop())
        val next = gate.begin()
        assertTrue(gate.isCurrent(next))
        assertTrue(gate.ended(next))
        assertFalse(gate.ended(next))
    }

    @Test fun recogniserErrorsMapToPlainWording() {
        assertEquals(RecognitionProblem.PERMISSION, RecognitionErrors.problem(RecognitionErrors.INSUFFICIENT_PERMISSIONS))
        assertEquals(RecognitionProblem.NO_SPEECH, RecognitionErrors.problem(RecognitionErrors.NO_MATCH))
        assertEquals(RecognitionProblem.LANGUAGE_MISSING, RecognitionErrors.problem(RecognitionErrors.LANGUAGE_UNAVAILABLE))
        assertEquals(RecognitionProblem.NETWORK, RecognitionErrors.problem(RecognitionErrors.SERVER_DISCONNECTED))
        assertEquals(RecognitionProblem.BUSY, RecognitionErrors.problem(RecognitionErrors.TOO_MANY_REQUESTS))
        assertEquals(RecognitionProblem.OTHER, RecognitionErrors.problem(99))
        assertEquals(SpeechRules.MIC_PERMISSION, RecognitionErrors.micCheck(RecognitionProblem.PERMISSION))
        assertEquals(SpeechRules.NO_SPEECH, RecognitionErrors.micCheck(RecognitionProblem.NO_SPEECH))
        assertEquals(SpeechRules.TRANSCRIBE_BLOCKED, RecognitionErrors.transcription(RecognitionProblem.PERMISSION))
        assertEquals(SpeechRules.TRANSCRIBE_PAUSED, RecognitionErrors.transcription(RecognitionProblem.OTHER))
    }

    @Test fun onDeviceIsPreferredAndOnlineNeedsConsent() {
        assertEquals(RecognizerChoice.ON_DEVICE, RecognizerPolicy.choose(onDevice = true, onDeviceLacksJapanese = false, online = true, onlineConsented = false))
        assertEquals(RecognizerChoice.NEEDS_CONSENT, RecognizerPolicy.choose(onDevice = false, onDeviceLacksJapanese = false, online = true, onlineConsented = false))
        assertEquals(RecognizerChoice.ONLINE, RecognizerPolicy.choose(onDevice = false, onDeviceLacksJapanese = false, online = true, onlineConsented = true))
        assertEquals(RecognizerChoice.NEEDS_CONSENT, RecognizerPolicy.choose(onDevice = true, onDeviceLacksJapanese = true, online = true, onlineConsented = false))
        assertEquals(RecognizerChoice.NONE, RecognizerPolicy.choose(onDevice = true, onDeviceLacksJapanese = true, online = false, onlineConsented = true))
        assertEquals(RecognizerChoice.NONE, RecognizerPolicy.choose(onDevice = false, onDeviceLacksJapanese = false, online = false, onlineConsented = false))
    }
}
