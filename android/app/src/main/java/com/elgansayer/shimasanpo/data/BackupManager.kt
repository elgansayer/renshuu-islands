package com.elgansayer.shimasanpo.data

import android.content.Context
import android.net.Uri
import com.elgansayer.shimasanpo.BuildConfig
import com.elgansayer.shimasanpo.Ready
import com.elgansayer.shimasanpo.graph
import com.elgansayer.shimasanpo.core.backup.BackupException
import com.elgansayer.shimasanpo.core.backup.BackupFile
import com.elgansayer.shimasanpo.core.backup.UserState
import com.elgansayer.shimasanpo.core.backup.WebNormaliser
import com.elgansayer.shimasanpo.core.interop.IslandPack
import com.elgansayer.shimasanpo.core.playback.Clock
import com.elgansayer.shimasanpo.core.time.Days
import kotlinx.serialization.json.JsonObject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Import, export, restore and reset. Imports are staged (read, validated, previewed) without
 * touching saved data; committing first writes a local safety backup, then replaces learner data
 * in one database transaction. The source file is only ever read.
 */
class BackupManager(private val context: Context, private val ready: Ready, private val prefs: NativePrefs, private val clock: Clock) {

    data class Staged(val result: WebNormaliser.Result, val preview: BackupFile.Preview, val native: NativeSettings?, val isNative: Boolean, val label: String)

    private val dir: File get() = File(context.filesDir, "backups").apply { mkdirs() }

    /** Reads at most [BackupFile.MAX_BYTES] + 1 bytes so an oversized file is rejected without loading it all. */
    private fun readBounded(tooLarge: String = BackupFile.TOO_LARGE, open: () -> java.io.InputStream?): ByteArray {
        val input = open() ?: throw BackupException(BackupFile.UNREADABLE)
        input.use { s ->
            val out = ByteArrayOutputStream()
            val buf = ByteArray(64 * 1024)
            var total = 0L
            while (true) {
                val n = s.read(buf)
                if (n < 0) break
                total += n
                if (total > BackupFile.MAX_BYTES) throw BackupException(tooLarge)
                out.write(buf, 0, n)
            }
            return out.toByteArray()
        }
    }

    suspend fun stage(uri: Uri, label: String): Staged = withContext(Dispatchers.IO) {
        stageBytes(readBounded { context.contentResolver.openInputStream(uri) }, label)
    }

    /** Reads and checks an island pack (spec/island-pack). Nothing is changed until the caller merges it. */
    suspend fun readPack(uri: Uri): JsonObject = withContext(Dispatchers.IO) {
        IslandPack.parse(readBounded(IslandPack.TOO_LARGE) { context.contentResolver.openInputStream(uri) })
    }

    suspend fun stageFile(file: File): Staged = withContext(Dispatchers.IO) { stageBytes(readBounded { file.inputStream() }, file.name) }

    private suspend fun stageBytes(bytes: ByteArray, label: String): Staged {
        val parsed = BackupFile.parse(bytes)
        val result = WebNormaliser.normalise(parsed.web, ready.content.contentIds)
        val current = prefs.current()
        val native = parsed.native?.let { runCatching { NativeSettings.fromJson(it, current) }.getOrNull() }
        return Staged(result, BackupFile.preview(result), native, parsed.isNative, label)
    }

    /** Commits a staged import. Returns the safety backup of what was there before. */
    suspend fun commit(staged: Staged): File {
        val safety = writeLocal("pre-import")
        val keepVoices = prefs.current()
        // Learner data first, in one transaction; Android settings only once that has succeeded,
        // so a failed import leaves both exactly as they were.
        ready.repo.replaceAll(staged.result.state, "import ${staged.label} (${if (staged.isNative) "android" else "web"}), ${staged.preview.records} records")
        staged.native?.let { n ->
            // Voice choices are device-specific; keep this device's voices, take the rest.
            prefs.update { n.copy(onboardingDone = true, jaEngine = keepVoices.jaEngine, jaVoice = keepVoices.jaVoice, enEngine = keepVoices.enEngine, enVoice = keepVoices.enVoice) }
            // The backup may turn the daily reminder on or change its time.
            com.elgansayer.shimasanpo.notify.Reminders.scheduleDaily(context, prefs.current())
        }
        prefs.saveCheckpoint(null)
        return safety
    }

    /** Writes a native backup of the current state into app storage (atomic rename). */
    suspend fun writeLocal(reason: String): File = withContext(Dispatchers.IO) {
        val stamp = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.ROOT).format(Date(clock.nowMs()))
        val target = File(dir, "$reason-$stamp.json")
        val tmp = File(dir, target.name + ".tmp")
        tmp.writeText(nativeJson(), Charsets.UTF_8)
        if (!tmp.renameTo(target)) { tmp.delete(); throw BackupException("The safety backup could not be written. Nothing was changed.") }
        // Keep the 10 most recent safety backups.
        dir.listFiles { f -> f.name.endsWith(".json") }?.sortedByDescending { it.lastModified() }?.drop(10)?.forEach { it.delete() }
        target
    }

    fun localBackups(): List<File> = dir.listFiles { f -> f.name.endsWith(".json") }?.sortedByDescending { it.lastModified() } ?: emptyList()

    /** Deletes every safety backup, so that after a reset none of the learner's progress is left on the phone. */
    fun deleteLocalBackups() { localBackups().forEach { it.delete() } }

    private suspend fun nativeJson(): String =
        BackupFile.nativeExport(ready.repo.state.value, prefs.current().toJson(), clock.nowMs(), BuildConfig.VERSION_NAME)

    suspend fun exportWeb(uri: Uri) = export(uri) { BackupFile.webExport(it, clock.nowMs()) }

    suspend fun exportNative(uri: Uri) = export(uri) { nativeJson() }

    private suspend fun export(uri: Uri, body: suspend (UserState) -> String) {
        val text = body(ready.repo.state.value)
        withContext(Dispatchers.IO) {
            context.contentResolver.openOutputStream(uri, "wt")?.use { it.write(text.toByteArray(Charsets.UTF_8)) }
                ?: throw BackupException("The file could not be written.")
        }
        val iso = Days.isoNow(clock.nowMs())
        ready.repo.update { s -> s.copy(progress = s.progress.copy(lastBackupAt = iso)) }
    }

    /** Replaces learner data with a fresh start after writing a safety backup. Voices are kept. */
    suspend fun reset(): File {
        val safety = writeLocal("pre-reset")
        ready.repo.replaceAll(UserState(), "reset")
        prefs.saveCheckpoint(null)
        // A fresh start also withdraws online voice and AI consent and deletes saved keys. Keys are
        // never in backups, so a later Restore does not bring them back.
        com.elgansayer.shimasanpo.ai.AiPrefs(context).clear()
        com.elgansayer.shimasanpo.tts.providers.ProviderPrefs(context).clear()
        context.graph.secrets.clear()
        // Voice recordings live only in the cache; a fresh start removes them too.
        listOf("recording.m4a", "retell.m4a").forEach { java.io.File(context.cacheDir, it).delete() }
        return safety
    }

    /** Saves the raw data that failed validation so nothing is lost while the learner decides. */
    suspend fun exportRecovery(uri: Uri) {
        val raw = ready.repo.recoveryRaw ?: return
        withContext(Dispatchers.IO) { context.contentResolver.openOutputStream(uri, "wt")?.use { it.write(raw.toByteArray(Charsets.UTF_8)) } }
    }
}
