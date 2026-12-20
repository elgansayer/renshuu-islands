package com.elgansayer.renshuuislands

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.elgansayer.renshuuislands.core.backup.BackupException
import com.elgansayer.renshuuislands.core.backup.BackupFile
import com.elgansayer.renshuuislands.core.backup.UserState
import com.elgansayer.renshuuislands.core.builder.IslandBuilder
import com.elgansayer.renshuuislands.core.progress.Progress
import com.elgansayer.renshuuislands.data.BackupManager
import com.elgansayer.renshuuislands.data.ContentStore
import com.elgansayer.renshuuislands.data.StateRepository
import com.elgansayer.renshuuislands.data.UserDatabase
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/**
 * Imports a synthetic website backup (never a real learner's file) through the same code the
 * Backup screen uses, into an in-memory learner database.
 */
@RunWith(AndroidJUnit4::class)
class BackupImportTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val graph get() = (context.applicationContext as RenshuuApp).graph

    private fun rig(): Pair<BackupManager, StateRepository> = runBlocking {
        val content = ContentStore.open(context)
        val repo = StateRepository(UserDatabase.build(context, null), { content.contentIds }, graph.clock)
        repo.load()
        BackupManager(context, Ready(content, repo), graph.prefs, graph.clock) to repo
    }

    private fun syntheticBackup(content: ContentStore): ByteArray {
        val built = IslandBuilder.create("My commute", "N4", "I walk. | あるきます。\nLet’s go. | いきましょう。 | Suggest a plan", emptyList(), emptyList(), "fixture")
        val line = content.builtinLines(content.courseIslands[3].id)[5]
        var s = UserState(customIslands = listOf(built.island), customSentences = built.sentences)
        s = s.copy(walk = s.walk.copy(id = line.id), favorites = listOf(line.id))
        s = s.copy(progress = Progress.recordCheck(s.progress, line.id, true, "2026-12-01", "meaning", false))
        return BackupFile.webExport(s, 1_766_000_000_000).toByteArray(Charsets.UTF_8)
    }

    @Test
    fun previewCommitAndReimportAreIdempotent(): Unit = runBlocking {
        val (manager, repo) = rig()
        val content = ContentStore.open(context)
        val file = File(context.cacheDir, "Renshuu-Islands-backup.json").apply { writeBytes(syntheticBackup(content)) }
        val before = file.readBytes()

        val staged = manager.stageFile(file)
        assertEquals(1, staged.preview.customIslands)
        assertEquals(2, staged.preview.customSentences)
        assertEquals(content.builtinLines(content.courseIslands[3].id)[5].id, staged.preview.bookmarkLineId)

        val safety = manager.commit(staged)
        assertTrue(safety.exists())
        val first = repo.state.value
        val line = content.builtinLines(content.courseIslands[3].id)[5]
        assertEquals(1, first.customIslands.size)
        assertEquals(2, first.customSentences.size)
        assertEquals(staged.preview.bookmarkLineId, first.walk.id)
        assertEquals(listOf(line.id), first.favorites)
        assertTrue("the imported result is kept", first.progress.records.containsKey(line.id))

        manager.commit(manager.stageFile(file))
        assertEquals(first, repo.state.value)
        assertTrue("source file must be untouched", before.contentEquals(file.readBytes()))
    }

    @Test
    fun resetKeepsASafetyBackupThenClearsLearnerDataKeysAndRecordings(): Unit = runBlocking {
        val (manager, repo) = rig()
        val content = ContentStore.open(context)
        val file = File(context.cacheDir, "Renshuu-Islands-backup.json").apply { writeBytes(syntheticBackup(content)) }
        manager.commit(manager.stageFile(file))
        assertEquals(1, repo.state.value.customIslands.size)
        graph.secrets.put("test-key", "synthetic-secret")
        val recording = File(context.cacheDir, "recording.m4a").apply { writeBytes(byteArrayOf(1, 2, 3)) }

        val safety = manager.reset()

        // The safety backup is written first, holds the data that was there, and is listed.
        assertTrue(safety.exists())
        assertTrue(manager.localBackups().contains(safety))
        assertTrue("safety backup keeps the custom island", safety.readText().contains("My commute"))
        assertTrue("safety backup never holds keys", !safety.readText().contains("synthetic-secret"))
        // Then the learner data, keys and recordings are gone.
        assertEquals(UserState().customIslands, repo.state.value.customIslands)
        assertEquals(UserState().walk.id, repo.state.value.walk.id)
        assertEquals(null, graph.secrets.get("test-key"))
        assertTrue("recording deleted", !recording.exists())
    }

    @Test
    fun damagedBackupLeavesDataUnchanged(): Unit = runBlocking {
        val (manager, repo) = rig()
        val before = repo.state.value
        val file = File(context.cacheDir, "broken.json").apply { writeText("{\"version\":1,\"customIslands\":[{\"id\":\"<bad>\"}],\"customSentences\":[]}") }
        try { manager.stageFile(file); fail("expected rejection") } catch (e: BackupException) {
            assertEquals("The backup has duplicate or invalid islands.", e.message)
        }
        assertEquals(before, repo.state.value)
    }
}
