package com.elgansayer.renshuuislands

import android.content.ComponentName
import android.os.Bundle
import android.util.Log
import androidx.media3.session.MediaController
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionToken
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.UiDevice
import com.elgansayer.renshuuislands.core.walk.WalkScope
import com.elgansayer.renshuuislands.core.walk.WalkSettings
import com.elgansayer.renshuuislands.playback.Cmd
import com.elgansayer.renshuuislands.playback.PlaybackService
import com.elgansayer.renshuuislands.playback.PlayerView
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.util.concurrent.TimeUnit

/**
 * Acceptance journey 2-4 against the real playback service, real course data and the device's
 * offline voices: Guided bilingual timing, crossing island boundaries with the screen off,
 * pause in the answer gap with a 30 s wait and resume, line skip/back, and resume after reconnect.
 * Needs an offline ja-JP voice and an offline English voice (en-GB preferred; the English clip is
 * requested as en-GB and the device may fall back to another English voice). See
 * docs/DEVICE-CHECKLIST.md.
 */
@RunWith(AndroidJUnit4::class)
class PlaybackJourneyTest {
    private val instr = InstrumentationRegistry.getInstrumentation()
    private val context = instr.targetContext
    private val device = UiDevice.getInstance(instr)
    private lateinit var controller: MediaController

    /**
     * Builds the controller on the main thread but waits for it on the test thread: blocking the
     * main looper while it connects would deadlock (the connection completes on that looper).
     */
    private fun connect(): MediaController {
        val token = SessionToken(context, ComponentName(context, PlaybackService::class.java))
        lateinit var f: com.google.common.util.concurrent.ListenableFuture<MediaController>
        instr.runOnMainSync { f = MediaController.Builder(context, token).buildAsync() }
        return f.get(30, TimeUnit.SECONDS)
    }

    private fun view(): PlayerView {
        var v = PlayerView()
        instr.runOnMainSync { v = PlayerView.from(controller.sessionExtras) }
        return v
    }

    private fun main(block: () -> Unit) = instr.runOnMainSync(block)

    private fun waitFor(what: String, timeoutMs: Long, cond: (PlayerView) -> Boolean): PlayerView {
        val end = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < end) {
            val v = view()
            if (v.error != null) throw AssertionError("Playback error while waiting for $what: ${v.error}")
            if (cond(v)) return v
            Thread.sleep(100)
        }
        throw AssertionError("Timed out waiting for $what; last state ${view()}")
    }

    private fun send(cmd: String, args: Bundle = Bundle.EMPTY) = main { controller.sendCustomCommand(SessionCommand(cmd, Bundle.EMPTY), args) }

    @Before
    fun setUp(): Unit = runBlocking {
        val ready = (context.applicationContext as RenshuuApp).graph.ready.await()
        ready.repo.update { it.copy(walk = WalkSettings.NEW_INSTALL) }
        controller = connect()
        waitFor("service ready", 30_000) { it.ready }
    }

    @After
    fun tearDown() {
        if (::controller.isInitialized) main { controller.stop(); controller.release() }
        device.wakeUp()
    }

    @Test
    fun guidedBilingualAcrossIslandsWithScreenOffPauseAndResume(): Unit = runBlocking {
        val ready = (context.applicationContext as RenshuuApp).graph.ready.await()
        val island = ready.content.courseIslands.first { it.level == "N5" }
        val lines = ready.content.builtinLines(island.id)
        // Start two lines before the end of the first island so the run crosses into the next one.
        val start = lines[lines.size - 2]
        send(Cmd.START, Bundle().apply { putString(Cmd.ARG_LINE, start.id); putString(Cmd.ARG_SCOPE, WalkScope.ALL.web); putBoolean(Cmd.ARG_PLAY, true) })

        // Guided: Japanese model, 2 s, English prompt, 5 s answer window, Japanese finish, 2 s.
        val model = waitFor("Japanese model", 90_000) { it.lineId == start.id && it.clipPhase == "model" && it.status == "PLAYING" && !it.inGap }
        assertEquals("ja-JP", model.clipLang)
        val modelGap = waitFor("pause after model", 30_000) { it.clipPhase == "model" && it.inGap }
        assertEquals(2_000, modelGap.gapMs)
        waitFor("English prompt", 30_000) { it.clipPhase == "prompt" && !it.inGap }.also { assertEquals("en-GB", it.clipLang) }
        val answer = waitFor("answer window", 30_000) { it.clipPhase == "prompt" && it.inGap }
        assertEquals(5_000, answer.gapMs)

        // Headset-style pause in the answer gap, 30 s wait, resume the remainder of the same exercise.
        Thread.sleep(1_500)
        main { controller.pause() }
        val paused = waitFor("paused", 5_000) { !it.playWhenReady }
        Thread.sleep(30_000)
        val still = view()
        assertEquals(paused.lineId, still.lineId)
        assertEquals("prompt", still.clipPhase)
        assertTrue("still in the answer gap", still.inGap)
        main { controller.play() }
        waitFor("finish answer", 15_000) { it.lineId == start.id && it.clipPhase == "finish" && !it.inGap }

        // Screen off from here on: playback must cross the island boundary with no screen.
        device.sleep()
        Thread.sleep(500)
        val crossed = waitFor("next island with the screen off", 180_000) { it.islandId != island.id && it.lineInIsland >= 1 && it.status == "PLAYING" }
        Log.i("PlaybackJourneyTest", "crossed into ${crossed.islandId} line ${crossed.lineInIsland} with screen off")
        device.wakeUp()

        // Line navigation like a headset or lock-screen next/previous.
        val before = view().routeIndex
        main { controller.seekToNextMediaItem() }
        waitFor("next line", 10_000) { it.routeIndex == before + 1 }
        main { controller.seekToPreviousMediaItem() }
        waitFor("previous line", 10_000) { it.routeIndex == before }

        // Stop, reconnect: the bookmark is the exact island and line.
        val place = view()
        if (::controller.isInitialized) main { controller.stop(); controller.release() }
        Thread.sleep(1_000)
        controller = connect()
        val back = waitFor("reconnected", 30_000) { it.ready }
        assertEquals(place.islandId, back.islandId)
        assertEquals(ready.repo.state.value.walk.id, back.lineId)
        Unit
    }
}
