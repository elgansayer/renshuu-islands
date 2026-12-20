package com.elgansayer.renshuuislands

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.elgansayer.renshuuislands.ui.AppModel
import com.elgansayer.renshuuislands.ui.AppRoot

class MainActivity : ComponentActivity() {
    private val model: AppModel by viewModels()
    private var openPlayer by mutableIntStateOf(0)
    /** A screen to open from a reminder notification, with a counter so repeats still navigate. */
    private var openRoute by mutableStateOf<Pair<String, Int>?>(null)

    /**
     * Opens the screen a notification asked for, once: the extras are removed after use, and a
     * relaunch from Recents or a recreation (rotation, restored process) does not open it again.
     */
    private fun handle(intent: Intent?) {
        if (intent == null || intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0) return
        if (intent.getBooleanExtra(EXTRA_OPEN_PLAYER, false)) openPlayer++
        intent.getStringExtra(EXTRA_OPEN_ROUTE)?.takeIf { it in OPENABLE }?.let { openRoute = it to ((openRoute?.second ?: 0) + 1) }
        intent.removeExtra(EXTRA_OPEN_PLAYER)
        intent.removeExtra(EXTRA_OPEN_ROUTE)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) handle(intent)
        setContent { AppRoot(model, openPlayer, openRoute) }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handle(intent)
    }

    override fun onStart() {
        super.onStart()
        model.player.connect()
    }

    override fun onStop() {
        // Release the controller so the service can stop when nothing plays (Media3 guidance).
        model.player.release()
        model.preview.stop()
        super.onStop()
    }

    companion object {
        const val EXTRA_OPEN_PLAYER = "open_player"
        const val EXTRA_OPEN_ROUTE = "open_route"
        /** Screens a notification may open. */
        private val OPENABLE = setOf("listening")
    }
}
