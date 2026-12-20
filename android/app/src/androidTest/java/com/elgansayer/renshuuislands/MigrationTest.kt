package com.elgansayer.renshuuislands

import androidx.room.testing.MigrationTestHelper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.elgansayer.renshuuislands.data.UserDatabase
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Learner data written by schema v1 survives the upgrade to v2 unchanged. */
@RunWith(AndroidJUnit4::class)
class MigrationTest {
    private val name = "migration-test.db"

    @get:Rule
    val helper = MigrationTestHelper(InstrumentationRegistry.getInstrumentation(), UserDatabase::class.java)

    @Test
    fun v1ToV2KeepsLearnerData() {
        helper.createDatabase(name, 1).apply {
            execSQL("INSERT INTO sections(name, json) VALUES('top', '{\"activeIslandId\":\"n5-hello\"}')")
            execSQL("INSERT INTO records(id, json) VALUES('n5-hello-1', '{\"listens\":3}')")
            execSQL("INSERT INTO counters(kind, id, value) VALUES('passes', 'n5-hello-1', 3)")
            execSQL("INSERT INTO heard(instanceId, lineId, phase, atMs, day) VALUES('a/1', 'n5-hello-1', 'finish', 1, '2026-12-20')")
            close()
        }
        val db = helper.runMigrationsAndValidate(name, 2, true, UserDatabase.MIGRATION_1_2)
        db.query("SELECT json FROM sections WHERE name='top'").use { c -> c.moveToFirst(); assertEquals("{\"activeIslandId\":\"n5-hello\"}", c.getString(0)) }
        db.query("SELECT value FROM counters WHERE id='n5-hello-1'").use { c -> c.moveToFirst(); assertEquals(3, c.getInt(0)) }
        db.query("SELECT COUNT(*) FROM heard").use { c -> c.moveToFirst(); assertEquals(1, c.getInt(0)) }
        db.query("SELECT COUNT(*) FROM journal").use { c -> c.moveToFirst(); assertEquals(0, c.getInt(0)) }
    }

    @Test
    fun interruptedUpgradeRollsBackAndCanBeRetried() {
        // Simulate a crash in the middle of the upgrade: the migration runs inside a transaction
        // that never commits, so the file is still a valid v1 database with its data.
        helper.createDatabase(name, 1).apply {
            execSQL("INSERT INTO records(id, json) VALUES('n5-hello-1', '{\"listens\":1}')")
            beginTransaction()
            UserDatabase.MIGRATION_1_2.migrate(this)
            endTransaction()
            query("SELECT COUNT(*) FROM sqlite_master WHERE name='journal'").use { c -> c.moveToFirst(); assertEquals(0, c.getInt(0)) }
            close()
        }
        val db = helper.runMigrationsAndValidate(name, 2, true, UserDatabase.MIGRATION_1_2)
        db.query("SELECT COUNT(*) FROM records").use { c -> c.moveToFirst(); assertEquals(1, c.getInt(0)) }
        db.close()
    }
}
