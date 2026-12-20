package com.elgansayer.renshuuislands.core.playback

import com.elgansayer.renshuuislands.core.walk.Lang

/** Wall-clock source. Tests use a virtual clock. */
fun interface Clock {
    fun nowMs(): Long
}

/** What the renderer is asked to speak. Speed is applied once, at synthesis. */
data class RenderRequest(
    val text: String,
    val lang: Lang,
    /** Speech rate multiplier (0.5 to 2.0). Silence is never scaled by it. */
    val speed: Float,
)

/** A complete, decodable audio file published atomically by the renderer. */
data class RenderedClip(
    val uri: String,
    val durationMs: Long,
    val cacheKey: String,
    val fromCache: Boolean = false,
)

/** Typed failures so the player can explain exactly what is wrong and what to do next. */
sealed class SpeechFailure(message: String, val retryable: Boolean) : Exception(message) {
    class VoiceMissing(val lang: Lang, message: String) : SpeechFailure(message, false)
    class EngineUnavailable(message: String) : SpeechFailure(message, false)
    class Timeout(message: String) : SpeechFailure(message, true)
    class CorruptAudio(message: String) : SpeechFailure(message, true)
    class LowStorage(message: String) : SpeechFailure(message, false)
    class Provider(message: String, retryable: Boolean) : SpeechFailure(message, retryable)
}

/** Produces speech audio files. Implementations must be safe to cancel. */
interface SpeechRenderer {
    suspend fun render(request: RenderRequest): RenderedClip
    /** Marks files that are queued for playback so cache eviction never removes them. */
    fun pin(keys: Set<String>) {}
}

/** One item on the audio timeline. IDs are unique for the life of an engine. */
sealed interface SinkItem {
    val id: String
    data class Speech(override val id: String, val uri: String, val durationMs: Long) : SinkItem
    data class Silence(override val id: String, val durationMs: Long) : SinkItem
}

/** Events from the audio timeline, delivered on the engine's thread. */
interface SinkListener {
    fun onItemStarted(id: String)
    /** [natural] is true only when the item played to its end without seek, skip or clear. */
    fun onItemEnded(id: String, natural: Boolean)
    /** Nothing queued is ready: the sink is holding silence while synthesis catches up. */
    fun onStarved() {}
    /** The sink's own play/pause state changed (focus loss, noisy route, user). */
    fun onPlayingChanged(playing: Boolean, reason: PauseReason) {}
    fun onSinkError(message: String) {}
}

enum class PauseReason { USER, FOCUS_LOSS_TRANSIENT, FOCUS_LOSS, NOISY, ERROR, NONE }

/**
 * The real timeline (Media3 ExoPlayer in the app, a virtual player in tests). Speech and timed
 * silence share one timeline; the engine appends in order and never relies on UI timers.
 */
interface AudioSink {
    var listener: SinkListener?
    fun append(items: List<SinkItem>)
    /** Removes everything and stops output. No natural end events are produced. */
    fun clear()
    fun play()
    fun pause()
    /** Ends the current item early (interrupting a silence); not a natural end. */
    fun skipCurrent()
    /** Called when the route has no more lines so the sink may end instead of holding. */
    fun markEndOfTimeline()
    /** Position inside the current item in ms (0 when idle). */
    fun currentItemPositionMs(): Long
    fun isPlaying(): Boolean
}
