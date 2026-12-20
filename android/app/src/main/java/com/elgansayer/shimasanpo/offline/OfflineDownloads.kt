package com.elgansayer.shimasanpo.offline

import android.content.Context
import androidx.core.content.ContextCompat
import com.elgansayer.shimasanpo.AppGraph
import com.elgansayer.shimasanpo.core.backup.UserState
import com.elgansayer.shimasanpo.core.exams.PaperBank
import com.elgansayer.shimasanpo.core.offline.OfflineAudio
import com.elgansayer.shimasanpo.core.offline.OfflineCatalog
import com.elgansayer.shimasanpo.core.offline.OfflineDownloader
import com.elgansayer.shimasanpo.core.offline.OfflineSize
import com.elgansayer.shimasanpo.core.offline.SpeechItem
import com.elgansayer.shimasanpo.core.playback.RenderRequest
import com.elgansayer.shimasanpo.core.walk.Lang
import com.elgansayer.shimasanpo.data.ContentStore
import com.elgansayer.shimasanpo.ui.course.CourseData
import com.elgansayer.shimasanpo.ui.islandOf
import com.elgansayer.shimasanpo.ui.words.WordsData
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap

/** What the Offline downloads screen and the download notification show. */
sealed interface DownloadState {
    data object Idle : DownloadState
    data class Running(val title: String, val done: Int, val total: Int) : DownloadState
    data class Finished(val title: String, val total: Int) : DownloadState
    data class Stopped(val title: String, val message: String, val done: Int, val total: Int) : DownloadState
}

/** A download as the learner sees it: [ready] of [total] clips are on the phone for the current voice and speed. */
data class PackStatus(val id: String, val title: String, val total: Int, val ready: Int, val missingBytes: Long, val missingCloudChars: Long)

/**
 * Downloads spoken audio for offline use: every level (N5 to N2), the learner's personal islands,
 * or one island. Clips are rendered with the voice and speed in use, through the same renderer
 * and cache as playback, and kept out of cache eviction. The work runs in
 * [OfflineDownloadService] so it carries on with the screen off.
 */
class OfflineDownloads(private val graph: AppGraph) {
    private val _state = MutableStateFlow<DownloadState>(DownloadState.Idle)
    val state: StateFlow<DownloadState> = _state

    private val downloader = OfflineDownloader(object : OfflineAudio {
        override suspend fun keys(lang: Lang, speed: Float) = graph.renderer.keys(lang, speed)
        override fun has(key: String) = graph.cache.has(key)
        override fun keep(key: String) = graph.cache.keep(key)
        override suspend fun render(request: RenderRequest) = graph.renderer.render(request)
    })

    @Volatile private var built: Pair<ContentStore, OfflineCatalog>? = null
    /** Level clip lists, built once per content database (the bundled content never changes). */
    private val levelItems = ConcurrentHashMap<String, List<SpeechItem>>()

    private suspend fun content(): ContentStore = graph.ready.await().content
    private suspend fun learner(): UserState = graph.ready.await().repo.state.value

    private suspend fun catalog(): OfflineCatalog {
        val content = content()
        built?.takeIf { it.first === content }?.let { return it.second }
        return withContext(Dispatchers.IO) {
            val words = WordsData.of(content)
            OfflineCatalog(CourseData.journey(content).book, content::fullLines, words.kanji.words, words.kanji, PaperBank.of(content.papers))
                .also { built = content to it; levelItems.clear() }
        }
    }

    /** The downloads offered: each level, then personal islands when the learner has any. */
    suspend fun packs(): List<Pair<String, String>> {
        val s = learner()
        return catalog().levels.map { it to it } + (if (s.customIslands.isNotEmpty() || s.customSentences.isNotEmpty()) listOf(MINE to "Your islands") else emptyList())
    }

    /** Every clip of download [id]: a level, [MINE], or [island] plus an island ID. */
    suspend fun items(id: String): List<SpeechItem> = withContext(Dispatchers.IO) {
        val catalog = catalog()
        when {
            id == MINE -> learner().let { catalog.personal(it.islands, it.sentences) }
            id.startsWith(ISLAND) -> {
                val s = learner()
                val islandId = id.removePrefix(ISLAND)
                val island = content().islandOf(s, islandId) ?: return@withContext emptyList()
                catalog.island(island, content().fullLines(islandId) + s.sentences.filter { it.islandId == islandId })
            }
            else -> levelItems.getOrPut(id) { catalog.level(id) }
        }
    }

    /** How much of [id] is on the phone, and what the rest would cost. Throws when the voice cannot be used. */
    suspend fun status(id: String, title: String): PackStatus = withContext(Dispatchers.IO) {
        val items = items(id)
        val speed = learner().speed
        val keys = Lang.entries.associateWith { lang -> if (items.any { it.lang == lang }) graph.renderer.keys(lang, speed) else null }
        val missing = items.filterNot { graph.cache.has(keys.getValue(it.lang)!!(it.text)) }
        val cloud = Lang.entries.filter { graph.renderer.routeFor(it)?.cloud == true }.toSet()
        PackStatus(id, title, items.size, items.size - missing.size, OfflineSize.bytes(missing, speed), OfflineSize.characters(missing, cloud))
    }

    /** Starts downloading [ids] in the foreground service; [title] names it in the notification. */
    fun start(context: Context, ids: List<String>, title: String) {
        if (_state.value is DownloadState.Running) return
        _state.value = DownloadState.Running(title, 0, 0)
        try {
            ContextCompat.startForegroundService(context, OfflineDownloadService.startIntent(context, ids, title))
        } catch (e: RuntimeException) {
            // Android refuses a foreground service started from the background; the screen is open, so this is rare.
            _state.value = DownloadState.Stopped(title, "Android did not allow the download to start. Open the app and try again.", 0, 0)
        }
    }

    fun cancel(context: Context) {
        if (_state.value is DownloadState.Running) context.startService(OfflineDownloadService.cancelIntent(context))
    }

    /** Why the running download is being stopped; shown instead of [CANCELLED]. */
    @Volatile private var stopReason: String? = null

    /** Records why [OfflineDownloadService] is about to cancel the running download. */
    internal fun stopping(reason: String) { stopReason = reason }

    /** Runs one download to the end. Called only by [OfflineDownloadService]. */
    internal suspend fun run(ids: List<String>, title: String) {
        var last = DownloadState.Running(title, 0, 0)
        stopReason = null
        _state.value = last
        try {
            val items = ids.flatMap { items(it) }.distinct()
            var shown = 0L
            downloader.download(items, learner().speed) { p ->
                last = DownloadState.Running(title, p.done, p.total)
                // A fast voice finishes many clips a second; the screen needs a few updates a second.
                val now = System.nanoTime()
                if (now - shown >= SHOW_EVERY_NS || p.done == p.total) { shown = now; _state.value = last }
            }
            _state.value = DownloadState.Finished(title, items.size)
        } catch (e: CancellationException) {
            _state.value = DownloadState.Stopped(title, stopReason ?: CANCELLED, last.done, last.total)
            throw e
        } catch (e: Exception) {
            _state.value = DownloadState.Stopped(title, e.message ?: "The download stopped.", last.done, last.total)
        }
    }

    /** Marks a stopped or finished download as seen, so the screen shows the choices again. */
    fun dismiss() { if (_state.value !is DownloadState.Running) _state.value = DownloadState.Idle }

    companion object {
        const val MINE = "mine"
        const val ISLAND = "island:"
        const val CANCELLED = "Download cancelled. The clips already downloaded are kept."
        private const val SHOW_EVERY_NS = 250_000_000L
    }
}
