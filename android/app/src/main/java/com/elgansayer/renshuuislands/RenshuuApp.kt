package com.elgansayer.renshuuislands

import android.app.Application
import android.content.Context
import com.elgansayer.renshuuislands.core.ai.GeminiText
import com.elgansayer.renshuuislands.core.playback.Clock
import com.elgansayer.renshuuislands.data.ContentStore
import com.elgansayer.renshuuislands.data.NativePrefs
import com.elgansayer.renshuuislands.data.NativeSettings
import com.elgansayer.renshuuislands.data.SecretStore
import com.elgansayer.renshuuislands.data.StateRepository
import com.elgansayer.renshuuislands.data.UserDatabase
import com.elgansayer.renshuuislands.tts.ClipCache
import com.elgansayer.renshuuislands.core.backup.UserState
import com.elgansayer.renshuuislands.tts.DeviceSpeechRenderer
import com.elgansayer.renshuuislands.tts.providers.ProviderPrefs
import com.elgansayer.renshuuislands.tts.providers.ProviderSpeechRenderer
import com.elgansayer.renshuuislands.tts.providers.RoutedSpeechRenderer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.io.File

class RenshuuApp : Application() {
    val graph: AppGraph by lazy { AppGraph(this) }

    override fun onCreate() {
        super.onCreate()
        // Re-arms the optional daily reminder (after a restore, or if Android dropped the alarm).
        graph.scope.launch { com.elgansayer.renshuuislands.notify.Reminders.scheduleDaily(this@RenshuuApp, graph.prefs.current()) }
    }
}

val Context.graph: AppGraph get() = (applicationContext as RenshuuApp).graph

/** Loaded content and learner state. Available once [AppGraph.ready] completes. */
class Ready(val content: ContentStore, val repo: StateRepository)

/**
 * Process-wide objects. Content (read-only, bundled) and learner data (Room) are separate stores.
 * Nothing here talks to the network unless the learner consents to an optional voice provider
 * (More, Online voices) and saves their own key; device voices are the default.
 */
class AppGraph(private val app: Application) {
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    val clock = Clock { System.currentTimeMillis() }
    val prefs = NativePrefs(app)
    val secrets by lazy { SecretStore(app) }
    val db: UserDatabase by lazy { UserDatabase.build(app) }

    private val _native = MutableStateFlow(NativeSettings())
    /** Native-only settings; starts with defaults and follows DataStore. */
    val native: StateFlow<NativeSettings> = _native
    @Volatile private var nativeLoaded = false
    /** True once DataStore has delivered the stored native settings (avoids an onboarding flash). */
    val nativeReady = MutableStateFlow(false)

    val cache = ClipCache(File(app.noBackupFilesDir, "speech")) { _native.value.cacheCapMb.toLong() * 1024 * 1024 }
    val providerPrefs = ProviderPrefs(app)
    private val deviceRenderer = DeviceSpeechRenderer(app, cache) { _native.value }
    private val providerRenderer = ProviderSpeechRenderer(cache, providerPrefs, secrets,
        learner = { runCatching { ready.getCompleted().repo.state.value }.getOrDefault(UserState()) })
    /** Device voices unless the learner chose a consented provider; never falls back silently. */
    val renderer = RoutedSpeechRenderer(deviceRenderer, providerRenderer)

    /**
     * Gemini text client for the Coach and Lab. Instrumented tests point it at a loopback mock
     * server; [GeminiText] refuses any non-HTTPS endpoint that is not loopback.
     */
    @Volatile var ai: GeminiText = GeminiText()

    /** Opens the content database (copied and verified on first run) and loads learner state. */
    val ready: Deferred<Ready> = scope.async(Dispatchers.IO) {
        val content = ContentStore.open(app)
        val repo = StateRepository(db, { content.contentIds }, clock)
        repo.load()
        launch { runCatching { repo.pruneHeard() } }
        Ready(content, repo)
    }

    init {
        scope.launch { prefs.settings.collect { _native.value = it; nativeLoaded = true; nativeReady.value = true } }
    }

    suspend fun nativeSettings(): NativeSettings = if (nativeLoaded) _native.value else prefs.current()
}
