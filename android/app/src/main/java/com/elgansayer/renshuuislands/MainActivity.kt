package com.elgansayer.renshuuislands

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import com.elgansayer.renshuuislands.ui.AppModel
import com.elgansayer.renshuuislands.ui.AppRoot

class MainActivity : ComponentActivity() {
    private val model: AppModel by viewModels()
    private var openPlayer by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        if (intent?.getBooleanExtra(EXTRA_OPEN_PLAYER, false) == true) openPlayer++
        setContent { AppRoot(model, openPlayer) }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.getBooleanExtra(EXTRA_OPEN_PLAYER, false)) openPlayer++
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
    }
}
