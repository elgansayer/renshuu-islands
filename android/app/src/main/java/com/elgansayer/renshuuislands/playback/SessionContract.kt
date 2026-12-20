package com.elgansayer.renshuuislands.playback

import android.os.Bundle
import androidx.media3.session.SessionCommand

/** Custom session commands understood by [PlaybackService]. Standard transport uses Player commands. */
object Cmd {
    const val START = "ri.start"
    const val NEXT_ISLAND = "ri.next_island"
    const val PREVIOUS_ISLAND = "ri.previous_island"
    const val RESTART_ISLAND = "ri.restart_island"
    const val REPLAY = "ri.replay"
    const val SKIP_GAP = "ri.skip_gap"
    const val SLEEP = "ri.sleep"
    const val RETRY = "ri.retry"
    const val RESTART_ROUTE = "ri.restart_route"
    const val RELOAD = "ri.reload"

    val ALL = listOf(START, NEXT_ISLAND, PREVIOUS_ISLAND, RESTART_ISLAND, REPLAY, SKIP_GAP, SLEEP, RETRY, RESTART_ROUTE, RELOAD)
    fun command(action: String) = SessionCommand(action, Bundle.EMPTY)

    const val ARG_LINE = "line"
    const val ARG_SCOPE = "scope"
    const val ARG_PLAY = "play"
    const val ARG_MINUTES = "minutes"
    const val ARG_END_OF_ISLAND = "end_of_island"
}

/**
 * Everything the screen needs about the player, published by the service as session extras so the
 * UI observes the single playback authority through its MediaController.
 */
data class PlayerView(
    val ready: Boolean = false,
    val status: String = "IDLE",
    val playWhenReady: Boolean = false,
    val lineId: String? = null,
    val islandId: String? = null,
    val islandName: String = "",
    val level: String = "",
    val islandNumber: Int = 0,
    val lineInIsland: Int = 0,
    val islandLineCount: Int = 0,
    val routeIndex: Int = -1,
    val routeSize: Int = 0,
    val islandIndex: Int = 0,
    val islandCount: Int = 0,
    val done: Boolean = false,
    val clipText: String? = null,
    val clipLang: String? = null,
    val clipPhase: String? = null,
    val clipLabel: String? = null,
    val clipIndex: Int = -1,
    val clipCount: Int = 0,
    val inGap: Boolean = false,
    val gapMs: Long = 0,
    /** Position inside the current clip or silence at [snapshotElapsedMs]. */
    val positionMs: Long = 0,
    /** SystemClock.elapsedRealtime() when this view was published. */
    val snapshotElapsedMs: Long = 0,
    val error: String? = null,
    val errorLang: String? = null,
    val pauseReason: String = "NONE",
    val sleepDeadlineMs: Long = 0,
    val sleepEndOfIsland: Boolean = false,
    val mode: String = "listen",
    val order: String? = null,
    val englishOnly: Boolean = false,
    val scope: String = "all",
) {
    val playing: Boolean get() = playWhenReady && (status == "PLAYING" || status == "PREPARING" || status == "WAITING_FOR_VOICE")

    /** Japanese may be shown: never during a Guided or Recall prompt (it is the answer). */
    val revealJapanese: Boolean
        get() = when {
            clipPhase == null || clipPhase == "title" -> mode != "recall"
            clipPhase == "prompt" -> !(mode == "recall" || (mode == "listen" && order == "guided"))
            else -> true
        }

    /** Remaining silence in the current gap, extrapolated while playing. */
    fun gapRemainingMs(nowElapsedMs: Long): Long {
        if (!inGap) return 0
        val moved = if (playing && status == "PLAYING") nowElapsedMs - snapshotElapsedMs else 0
        return (gapMs - positionMs - moved).coerceIn(0, gapMs)
    }

    fun toBundle(): Bundle = Bundle().apply {
        putBoolean("ready", ready); putString("status", status); putBoolean("pwr", playWhenReady)
        putString("lineId", lineId); putString("islandId", islandId); putString("islandName", islandName)
        putString("level", level); putInt("islandNumber", islandNumber); putInt("lineInIsland", lineInIsland)
        putInt("islandLineCount", islandLineCount); putInt("routeIndex", routeIndex); putInt("routeSize", routeSize)
        putInt("islandIndex", islandIndex); putInt("islandCount", islandCount); putBoolean("done", done)
        putString("clipText", clipText); putString("clipLang", clipLang); putString("clipPhase", clipPhase)
        putString("clipLabel", clipLabel); putInt("clipIndex", clipIndex); putInt("clipCount", clipCount)
        putBoolean("inGap", inGap); putLong("gapMs", gapMs); putLong("positionMs", positionMs)
        putLong("snapshot", snapshotElapsedMs); putString("error", error); putString("errorLang", errorLang)
        putString("pauseReason", pauseReason); putLong("sleepDeadline", sleepDeadlineMs)
        putBoolean("sleepEnd", sleepEndOfIsland); putString("mode", mode); putString("order", order)
        putBoolean("englishOnly", englishOnly); putString("scope", scope)
    }

    companion object {
        const val EXTRA = "ri.player"

        fun from(extras: Bundle?): PlayerView {
            val b = extras?.getBundle(EXTRA) ?: return PlayerView()
            return PlayerView(
                ready = b.getBoolean("ready"), status = b.getString("status") ?: "IDLE", playWhenReady = b.getBoolean("pwr"),
                lineId = b.getString("lineId"), islandId = b.getString("islandId"), islandName = b.getString("islandName") ?: "",
                level = b.getString("level") ?: "", islandNumber = b.getInt("islandNumber"), lineInIsland = b.getInt("lineInIsland"),
                islandLineCount = b.getInt("islandLineCount"), routeIndex = b.getInt("routeIndex", -1), routeSize = b.getInt("routeSize"),
                islandIndex = b.getInt("islandIndex"), islandCount = b.getInt("islandCount"), done = b.getBoolean("done"),
                clipText = b.getString("clipText"), clipLang = b.getString("clipLang"), clipPhase = b.getString("clipPhase"),
                clipLabel = b.getString("clipLabel"), clipIndex = b.getInt("clipIndex", -1), clipCount = b.getInt("clipCount"),
                inGap = b.getBoolean("inGap"), gapMs = b.getLong("gapMs"), positionMs = b.getLong("positionMs"),
                snapshotElapsedMs = b.getLong("snapshot"), error = b.getString("error"), errorLang = b.getString("errorLang"),
                pauseReason = b.getString("pauseReason") ?: "NONE", sleepDeadlineMs = b.getLong("sleepDeadline"),
                sleepEndOfIsland = b.getBoolean("sleepEnd"), mode = b.getString("mode") ?: "listen", order = b.getString("order"),
                englishOnly = b.getBoolean("englishOnly"), scope = b.getString("scope") ?: "all",
            )
        }

        fun wrap(view: PlayerView): Bundle = Bundle().apply { putBundle(EXTRA, view.toBundle()) }
    }
}
