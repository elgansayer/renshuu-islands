package com.elgansayer.renshuuislands.playback

import android.app.PendingIntent
import android.content.Intent
import android.os.Bundle
import android.os.SystemClock
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.CommandButton
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionError
import androidx.media3.session.SessionResult
import com.elgansayer.renshuuislands.MainActivity
import com.elgansayer.renshuuislands.R
import com.elgansayer.renshuuislands.core.playback.EngineState
import com.elgansayer.renshuuislands.core.walk.WalkScope
import com.elgansayer.renshuuislands.graph
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

/**
 * The single playback authority. Holds the lesson engine, its ExoPlayer timeline and the media
 * session. The UI, the lock screen, headsets and Bluetooth all control playback through the session.
 */
@OptIn(UnstableApi::class)
class PlaybackService : MediaSessionService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var sink: ExoAudioSink
    private lateinit var coordinator: LessonCoordinator
    private lateinit var player: LessonPlayer
    private var session: MediaSession? = null
    private var ready = false

    override fun onCreate() {
        super.onCreate()
        val g = graph
        sink = ExoAudioSink(this)
        coordinator = LessonCoordinator(scope, g.ready, g.prefs, g.native, g.renderer, sink, g.clock)
        player = LessonPlayer(mainLooper, coordinator) { g.native.value.lockScreenText == "private" }

        val open = PendingIntent.getActivity(
            this, 0,
            Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP).putExtra(MainActivity.EXTRA_OPEN_PLAYER, true),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        session = MediaSession.Builder(this, player)
            .setId("renshuu-islands")
            .setSessionActivity(open)
            .setCallback(Callback())
            .setMediaButtonPreferences(buttons())
            .build()

        setMediaNotificationProvider(
            DefaultMediaNotificationProvider.Builder(this).setChannelName(R.string.playback_channel).build().apply {
                setSmallIcon(R.drawable.ic_stat_island)
            },
        )

        scope.launch {
            coordinator.engine.state.collectLatest { e ->
                player.engineChanged()
                publish(e)
            }
        }
        scope.launch {
            g.native.collectLatest { player.engineChanged() }
        }
        coordinator.start {
            ready = true
            publish(coordinator.engine.state.value)
        }
    }

    private fun buttons(): List<CommandButton> = listOf(
        CommandButton.Builder(CommandButton.ICON_SKIP_BACK)
            .setDisplayName(getString(R.string.cmd_replay_line))
            .setSessionCommand(Cmd.command(Cmd.REPLAY))
            .setSlots(CommandButton.SLOT_OVERFLOW)
            .build(),
        CommandButton.Builder(CommandButton.ICON_SKIP_FORWARD)
            .setDisplayName(getString(R.string.cmd_next_island))
            .setSessionCommand(Cmd.command(Cmd.NEXT_ISLAND))
            .setSlots(CommandButton.SLOT_OVERFLOW)
            .build(),
    )

    private fun publish(e: EngineState) {
        val s = session ?: return
        val walk = coordinator.learner?.walk
        val route = coordinator.route
        val island = e.island
        val view = PlayerView(
            ready = ready,
            status = e.status.name,
            playWhenReady = e.playWhenReady,
            lineId = e.line?.id,
            islandId = island?.id,
            islandName = island?.name ?: "",
            level = island?.level ?: "",
            islandNumber = island?.number ?: 0,
            lineInIsland = e.lineInIsland,
            islandLineCount = e.islandLineCount,
            routeIndex = e.visibleIndex,
            routeSize = e.routeSize,
            islandIndex = route?.islands?.indexOfFirst { it.id == island?.id } ?: 0,
            islandCount = route?.islands?.size ?: 0,
            done = e.done,
            clipText = e.clip?.text,
            clipLang = e.clip?.lang?.tag,
            clipPhase = e.clip?.phase?.web,
            clipLabel = e.clip?.label,
            clipIndex = e.clipIndex,
            clipCount = e.clipCount,
            inGap = e.inGap,
            gapMs = e.gapMs,
            positionMs = if (e.inGap) sink.currentItemPositionMs() else 0,
            snapshotElapsedMs = SystemClock.elapsedRealtime(),
            error = e.error,
            errorLang = e.errorLang?.tag,
            pauseReason = e.pauseReason.name,
            sleepDeadlineMs = e.sleep.deadlineMs ?: 0,
            sleepEndOfIsland = e.sleep.endOfIsland,
            mode = walk?.mode?.web ?: "listen",
            order = walk?.order?.web,
            englishOnly = walk?.englishOnly ?: false,
            scope = walk?.scope?.web ?: "all",
        )
        // The full state (including sentence text) goes only to this app's own controllers, never
        // to other apps or the platform session, so the lock-screen privacy setting holds.
        val extras = PlayerView.wrap(view)
        lastExtras = extras
        s.connectedControllers.filter(::trusted).forEach { s.setSessionExtras(it, extras) }
    }

    private var lastExtras: Bundle = Bundle.EMPTY

    /** This app's own UI, or the media notification Media3 runs on our behalf. */
    private fun trusted(c: MediaSession.ControllerInfo): Boolean =
        c.packageName == packageName || session?.isMediaNotificationController(c) == true

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = session

    override fun onTaskRemoved(rootIntent: Intent?) {
        // Keep speaking when the app is swiped away during playback; otherwise stop the service.
        val e = coordinator.engine.state.value
        if (!e.playWhenReady) pauseAllPlayersAndStopSelf()
    }

    override fun onDestroy() {
        coordinator.engine.pause()
        session?.run { release() }
        session = null
        coordinator.release()
        sink.release()
        player.release()
        scope.cancel()
        super.onDestroy()
    }

    private inner class Callback : MediaSession.Callback {
        override fun onConnect(session: MediaSession, controller: MediaSession.ControllerInfo): MediaSession.ConnectionResult {
            // Other apps (Bluetooth, car, system controls) get transport plus the two buttons shown
            // with the notification; route-changing commands and state extras are for this app only.
            val ours = trusted(controller)
            val commands = MediaSession.ConnectionResult.DEFAULT_SESSION_COMMANDS.buildUpon()
            (if (ours) Cmd.ALL else listOf(Cmd.REPLAY, Cmd.NEXT_ISLAND)).forEach { commands.add(SessionCommand(it, Bundle.EMPTY)) }
            val result = MediaSession.ConnectionResult.AcceptedResultBuilder(session)
                .setAvailableSessionCommands(commands.build())
                .setMediaButtonPreferences(buttons())
            if (ours) result.setSessionExtras(lastExtras)
            return result.build()
        }

        override fun onCustomCommand(
            session: MediaSession,
            controller: MediaSession.ControllerInfo,
            customCommand: SessionCommand,
            args: Bundle,
        ): ListenableFuture<SessionResult> {
            val engine = coordinator.engine
            when (customCommand.customAction) {
                Cmd.START -> {
                    val line = args.getString(Cmd.ARG_LINE)
                    val scope = WalkScope.fromWeb(args.getString(Cmd.ARG_SCOPE))
                    val play = args.getBoolean(Cmd.ARG_PLAY, true)
                    if (play) player.activate()
                    coordinator.startFrom(line, scope, play)
                }
                Cmd.NEXT_ISLAND -> engine.nextIsland()
                Cmd.PREVIOUS_ISLAND -> engine.previousIsland()
                Cmd.RESTART_ISLAND -> engine.restartIsland()
                Cmd.REPLAY -> engine.replayLine()
                Cmd.SKIP_GAP -> engine.skipGap()
                Cmd.SLEEP -> coordinator.setSleep(args.getInt(Cmd.ARG_MINUTES, 0), args.getBoolean(Cmd.ARG_END_OF_ISLAND, false))
                Cmd.RETRY -> { graph.renderer.reset(); player.activate(); engine.retry() }
                Cmd.RESTART_ROUTE -> { player.activate(); engine.restartRoute() }
                Cmd.RELOAD -> coordinator.reloadFromBookmark()
                else -> return Futures.immediateFuture(SessionResult(SessionError.ERROR_NOT_SUPPORTED))
            }
            return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
        }
    }
}
