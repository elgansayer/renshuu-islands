package com.elgansayer.renshuuislands.playback

import android.content.Context
import androidx.core.net.toUri
import android.util.Log
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.MediaSource
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import androidx.media3.exoplayer.source.SilenceMediaSource
import com.elgansayer.renshuuislands.core.playback.AudioSink
import com.elgansayer.renshuuislands.core.playback.PauseReason
import com.elgansayer.renshuuislands.core.playback.SinkItem
import com.elgansayer.renshuuislands.core.playback.SinkListener

/**
 * The real timeline: rendered speech files and exact silences in one ExoPlayer playlist. A long
 * "hold" silence always sits at the end while more audio is expected, so the player stays READY
 * (wake lock held by Media3) during synthesis waits instead of ending and releasing the CPU.
 * ExoPlayer handles audio focus (speech attributes pause instead of ducking) and noisy routes.
 */
@OptIn(UnstableApi::class)
class ExoAudioSink(context: Context) : AudioSink {

    val player: ExoPlayer = ExoPlayer.Builder(context)
        .setAudioAttributes(
            AudioAttributes.Builder().setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_SPEECH).build(),
            /* handleAudioFocus= */ true,
        )
        .setHandleAudioBecomingNoisy(true)
        .setWakeMode(C.WAKE_MODE_LOCAL)
        .build()

    override var listener: SinkListener? = null

    private data class Entry(val id: String, val hold: Boolean)

    private val entries = ArrayList<Entry>()
    private val progressive = ProgressiveMediaSource.Factory(DefaultDataSource.Factory(context))
    private var currentId: String? = null
    private var ended = true
    private var endOfTimeline = false
    private var suppressEvents = false
    private var holdSeq = 0
    private var transientPause = false

    init {
        player.addListener(object : Player.Listener {
            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                if (suppressEvents) return
                val natural = reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO
                transitionTo(player.currentMediaItemIndex, natural)
            }

            override fun onPlaybackStateChanged(state: Int) {
                if (suppressEvents) return
                if (state == Player.STATE_ENDED) {
                    val id = currentId
                    currentId = null
                    ended = true
                    if (id != null && !isHold(id)) listener?.onItemEnded(id, true)
                }
            }

            override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
                if (suppressEvents) return
                val why = when (reason) {
                    Player.PLAY_WHEN_READY_CHANGE_REASON_AUDIO_BECOMING_NOISY -> PauseReason.NOISY
                    Player.PLAY_WHEN_READY_CHANGE_REASON_AUDIO_FOCUS_LOSS -> PauseReason.FOCUS_LOSS
                    else -> if (playWhenReady) PauseReason.NONE else PauseReason.USER
                }
                if (reason == Player.PLAY_WHEN_READY_CHANGE_REASON_USER_REQUEST) return // our own calls
                listener?.onPlayingChanged(playWhenReady, why)
            }

            override fun onPlaybackSuppressionReasonChanged(reason: Int) {
                if (suppressEvents) return
                val transient = reason == Player.PLAYBACK_SUPPRESSION_REASON_TRANSIENT_AUDIO_FOCUS_LOSS
                if (transient && !transientPause) {
                    transientPause = true
                    listener?.onPlayingChanged(false, PauseReason.FOCUS_LOSS_TRANSIENT)
                } else if (!transient && transientPause) {
                    transientPause = false
                    if (player.playWhenReady) listener?.onPlayingChanged(true, PauseReason.NONE)
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                Log.w(TAG, "player error ${error.errorCodeName}")
                listener?.onSinkError(error.errorCodeName)
            }
        })
    }

    private fun isHold(id: String) = id.startsWith(HOLD)

    private fun transitionTo(index: Int, natural: Boolean) {
        val previous = currentId
        val next = entries.getOrNull(index)
        if (previous != null && previous != next?.id && !isHold(previous)) listener?.onItemEnded(previous, natural)
        currentId = next?.id
        ended = next == null
        if (next != null) {
            if (next.hold) listener?.onStarved() else listener?.onItemStarted(next.id)
        }
        trimPlayed()
    }

    /** Keeps the playlist small: removes items already played (keeps one behind). */
    private fun trimPlayed() {
        val idx = player.currentMediaItemIndex
        if (idx > 8) {
            suppressEvents = true
            try {
                player.removeMediaItems(0, idx - 1)
                repeat(idx - 1) { entries.removeAt(0) }
            } finally { suppressEvents = false }
        }
    }

    private fun holdSource(): MediaSource =
        SilenceMediaSource.Factory().setDurationUs(HOLD_US).setTag("hold").createMediaSource()

    override fun append(items: List<SinkItem>) {
        if (items.isEmpty()) return
        val sources = items.map { item ->
            when (item) {
                is SinkItem.Speech -> progressive.createMediaSource(MediaItem.Builder().setUri(item.uri.toUri()).setMediaId(item.id).build())
                is SinkItem.Silence -> SilenceMediaSource.Factory().setDurationUs(item.durationMs.coerceAtLeast(1) * 1000).setTag(item.id).createMediaSource()
            }
        }
        val newEntries = items.map { Entry(it.id, false) }
        val holdIndex = entries.indexOfLast { it.hold }
        val currentIndex = player.currentMediaItemIndex
        val holding = holdIndex >= 0 && entries.getOrNull(currentIndex)?.hold == true && !ended
        if (holdIndex < 0) {
            // Nothing queued (first use, or after the end of the timeline).
            val restart = ended || player.playbackState == Player.STATE_IDLE || player.playbackState == Player.STATE_ENDED
            val startIndex = entries.size
            suppressEvents = true
            try {
                entries.addAll(newEntries)
                player.addMediaSources(sources)
                if (!endOfTimeline) addHold()
                if (restart) {
                    player.seekTo(startIndex, 0)
                    player.prepare()
                }
            } finally { suppressEvents = false }
            if (restart) transitionTo(startIndex, natural = false)
        } else if (holding) {
            // Synthesis caught up while the hold silence plays: insert after it and jump in.
            // Move the hold to the end so it is ready for the next wait.
            suppressEvents = true
            try {
                entries.addAll(holdIndex + 1, newEntries)
                player.addMediaSources(holdIndex + 1, sources)
                player.seekTo(holdIndex + 1, 0)
                player.removeMediaItem(holdIndex)
                entries.removeAt(holdIndex)
                if (!endOfTimeline) addHold()
            } finally { suppressEvents = false }
            transitionTo(player.currentMediaItemIndex, natural = false)
        } else {
            suppressEvents = true
            try {
                entries.addAll(holdIndex, newEntries)
                player.addMediaSources(holdIndex, sources)
            } finally { suppressEvents = false }
        }
    }

    private fun addHold() {
        entries.add(Entry("$HOLD${holdSeq++}", true))
        player.addMediaSource(holdSource())
    }

    override fun clear() {
        suppressEvents = true
        try {
            player.clearMediaItems()
            entries.clear()
            endOfTimeline = false
            // Keep the timeline alive (and the CPU awake) while the next clip is synthesised.
            addHold()
            currentId = entries.last().id
            ended = false
            player.seekTo(0, 0)
            player.prepare()
        } finally { suppressEvents = false }
    }

    override fun play() {
        transientPause = false
        if (player.playbackState == Player.STATE_IDLE) player.prepare()
        player.playWhenReady = true
    }

    override fun pause() { player.playWhenReady = false }

    override fun skipCurrent() {
        if (player.hasNextMediaItem()) player.seekToNextMediaItem()
    }

    override fun markEndOfTimeline() {
        endOfTimeline = true
        val holdIndex = entries.indexOfLast { it.hold }
        if (holdIndex >= 0 && holdIndex != player.currentMediaItemIndex) {
            suppressEvents = true
            try { player.removeMediaItem(holdIndex); entries.removeAt(holdIndex) } finally { suppressEvents = false }
        }
    }

    override fun currentItemPositionMs(): Long = if (currentId == null || ended) 0 else player.currentPosition.coerceAtLeast(0)

    override fun isPlaying(): Boolean = player.playWhenReady && !transientPause

    fun release() {
        listener = null
        player.release()
    }

    companion object {
        private const val TAG = "ExoAudioSink"
        private const val HOLD = "hold#"
        private const val HOLD_US = 30L * 60 * 1_000_000 // 30 minutes of silence while waiting
    }
}
