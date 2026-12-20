package com.elgansayer.renshuuislands.playback

import android.os.Looper
import android.os.SystemClock
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.SimpleBasePlayer
import androidx.media3.common.util.UnstableApi
import com.elgansayer.renshuuislands.core.content.Island
import com.elgansayer.renshuuislands.core.playback.EngineState
import com.elgansayer.renshuuislands.core.playback.EngineStatus
import com.elgansayer.renshuuislands.core.walk.Phase
import com.elgansayer.renshuuislands.ui.IslandArt
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture

/**
 * The player the media session exposes (lock screen, notification, headset, Bluetooth, Android Auto).
 * One media item per learning line, in a sliding window [previous, current, next], so "next" and
 * "previous" mean lines, not audio clips. All audio is produced by the engine's ExoPlayer timeline.
 */
@UnstableApi
class LessonPlayer(
    looper: Looper,
    private val coordinator: LessonCoordinator,
    private val privateLockScreen: () -> Boolean,
) : SimpleBasePlayer(looper) {

    /** False until the learner first asks to play; keeps the session idle (no notification) on launch. */
    private var activated = false

    // Elapsed time within the visible line (for "previous" = restart within the first 3 s).
    private var lineKey: String? = null
    private var lineElapsedBase = 0L
    private var runningSince: Long? = null

    fun engineChanged() {
        val e = coordinator.engine.state.value
        val key = "${e.revision}/${e.visibleIndex}"
        val now = SystemClock.elapsedRealtime()
        val running = e.playWhenReady && e.status == EngineStatus.PLAYING
        if (key != lineKey) {
            lineKey = key; lineElapsedBase = 0; runningSince = if (running) now else null
        } else if (running && runningSince == null) {
            runningSince = now
        } else if (!running && runningSince != null) {
            lineElapsedBase += now - runningSince!!; runningSince = null
        }
        if (e.status == EngineStatus.IDLE && !e.playWhenReady) activated = false
        invalidateState()
    }

    private fun lineElapsedMs(): Long = lineElapsedBase + (runningSince?.let { SystemClock.elapsedRealtime() - it } ?: 0)

    override fun getState(): State {
        val e = coordinator.engine.state.value
        val route = coordinator.route
        val b = State.Builder()
            .setAudioAttributes(AudioAttributes.Builder().setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_SPEECH).build())
            .setMaxSeekToPreviousPositionMs(3_000)
        if (route == null || route.lines.isEmpty() || e.visibleIndex !in route.lines.indices) {
            return b.setAvailableCommands(Player.Commands.Builder().addAll(Player.COMMAND_GET_CURRENT_MEDIA_ITEM, Player.COMMAND_GET_TIMELINE, Player.COMMAND_GET_METADATA, Player.COMMAND_RELEASE).build())
                .setPlaybackState(Player.STATE_IDLE)
                .build()
        }
        val at = e.visibleIndex
        val window = listOfNotNull((at - 1).takeIf { it >= 0 }, at, (at + 1).takeIf { it < route.lines.size })
        val items = window.map { i -> item(route.lines[i].id, i, i == at, e) }
        val commands = Player.Commands.Builder().addAll(
            Player.COMMAND_PLAY_PAUSE, Player.COMMAND_PREPARE, Player.COMMAND_STOP,
            Player.COMMAND_SEEK_TO_PREVIOUS, Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM,
            Player.COMMAND_SEEK_TO_NEXT, Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM,
            Player.COMMAND_SEEK_TO_MEDIA_ITEM, Player.COMMAND_SEEK_TO_DEFAULT_POSITION,
            Player.COMMAND_GET_CURRENT_MEDIA_ITEM, Player.COMMAND_GET_TIMELINE, Player.COMMAND_GET_METADATA,
            Player.COMMAND_GET_AUDIO_ATTRIBUTES, Player.COMMAND_RELEASE,
        ).build()
        val state = when {
            !activated -> Player.STATE_IDLE
            e.status == EngineStatus.ENDED -> Player.STATE_ENDED
            e.status == EngineStatus.ERROR || e.status == EngineStatus.IDLE -> Player.STATE_IDLE
            e.status == EngineStatus.PREPARING || e.status == EngineStatus.WAITING_FOR_VOICE -> Player.STATE_BUFFERING
            else -> Player.STATE_READY
        }
        val error = e.error?.takeIf { e.status == EngineStatus.ERROR }?.let { PlaybackException(it, null, PlaybackException.ERROR_CODE_UNSPECIFIED) }
        return b.setAvailableCommands(commands)
            .setPlaylist(items)
            .setCurrentMediaItemIndex(window.indexOf(at))
            .setContentPositionMs { lineElapsedMs() }
            .setPlayWhenReady(activated && e.playWhenReady, Player.PLAY_WHEN_READY_CHANGE_REASON_USER_REQUEST)
            .setPlaybackState(state)
            .setPlayerError(error)
            .setIsLoading(e.status == EngineStatus.PREPARING || e.status == EngineStatus.WAITING_FOR_VOICE)
            .build()
    }

    private fun item(lineId: String, routeIndex: Int, current: Boolean, e: EngineState): MediaItemData {
        val route = coordinator.route!!
        val line = route.lines[routeIndex]
        val section = route.sectionFor(line)
        val island = section?.island
        val n = (section?.lines?.indexOfFirst { it.id == line.id } ?: -1) + 1
        val total = section?.lines?.size ?: 0
        val privateMode = privateLockScreen()
        val place = listOfNotNull(island?.level?.takeIf { it.isNotEmpty() }, island?.name).joinToString(" · ")
        val title = when {
            !current -> "Line $n of $total"
            privateMode -> "Line $n of $total"
            else -> visibleText(e) ?: "Line $n of $total"
        }
        val artist = when {
            !current -> place
            e.status == EngineStatus.ERROR -> "Audio stopped"
            e.status == EngineStatus.ENDED -> "End of playlist"
            e.inGap -> e.clip?.label ?: place
            privateMode -> place
            else -> e.clip?.let { phaseName(it.phase) } ?: place
        }
        val meta = MediaMetadata.Builder()
            .setTitle(title)
            .setArtist(artist)
            .setAlbumTitle(if (privateMode) "Renshuu Islands" else "$place · Line $n/$total")
            .setDisplayTitle(title)
            .setSubtitle(artist)
            .setIsPlayable(true)
            .setIsBrowsable(false)
            .setMediaType(MediaMetadata.MEDIA_TYPE_PODCAST_EPISODE)
            .setTrackNumber(n).setTotalTrackCount(total)
            .apply { artwork(island)?.let { setArtworkData(it, MediaMetadata.PICTURE_TYPE_FRONT_COVER) } }
            .build()
        return MediaItemData.Builder("$routeIndex/$lineId")
            .setMediaItem(MediaItem.Builder().setMediaId(lineId).setMediaMetadata(meta).build())
            .setMediaMetadata(meta)
            .setIsSeekable(false)
            .setDurationUs(C.TIME_UNSET)
            .build()
    }

    /** What has been said so far on this line; never the upcoming answer. */
    private fun visibleText(e: EngineState): String? {
        return e.clip?.text
    }

    private fun phaseName(p: Phase) = when (p) {
        Phase.TITLE -> "Island"
        Phase.MODEL -> "Listen"
        Phase.PROMPT -> "Meaning"
        Phase.TRANSLATION -> "Meaning"
        Phase.REPEAT -> "Again"
        Phase.FINISH -> "Answer"
        Phase.TALK -> "Talk"
    }

    private fun artwork(island: Island?): ByteArray? = island?.let {
        runCatching { IslandArt.png(it.color.takeIf { c -> c.startsWith("#") } ?: levelColour(it.level), IslandArt.variantFor(it.level)) }.getOrNull()
    }

    private fun levelColour(level: String) = when (level) { "N5" -> "#adc788"; "N4" -> "#7fbdb6"; "N3" -> "#a0b5df"; "N2" -> "#d9ac72"; else -> "#a5cda0" }

    override fun handleSetPlayWhenReady(playWhenReady: Boolean): ListenableFuture<*> {
        if (playWhenReady) {
            activated = true
            coordinator.play()
        } else {
            coordinator.engine.pause()
        }
        return Futures.immediateVoidFuture()
    }

    override fun handlePrepare(): ListenableFuture<*> {
        activated = true
        return Futures.immediateVoidFuture()
    }

    override fun handleStop(): ListenableFuture<*> {
        coordinator.engine.stop()
        activated = false
        return Futures.immediateVoidFuture()
    }

    override fun handleRelease(): ListenableFuture<*> = Futures.immediateVoidFuture()

    override fun handleSeek(mediaItemIndex: Int, positionMs: Long, seekCommand: Int): ListenableFuture<*> {
        val e = coordinator.engine.state.value
        val at = e.visibleIndex
        val target = at - currentMediaItemIndex + mediaItemIndex
        val engine = coordinator.engine
        when {
            e.status == EngineStatus.ENDED && seekCommand == Player.COMMAND_SEEK_TO_DEFAULT_POSITION -> engine.restartRoute()
            target == at -> engine.replayLine()
            target == at + 1 -> engine.nextLine()
            target == at - 1 -> engine.previousLine()
            else -> engine.jumpTo(target)
        }
        return Futures.immediateVoidFuture()
    }

    /** Called by the service when the user chose a line explicitly: the session becomes active. */
    fun activate() {
        activated = true
        invalidateState()
    }
}
