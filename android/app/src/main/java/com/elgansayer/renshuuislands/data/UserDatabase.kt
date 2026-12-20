package com.elgansayer.renshuuislands.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.withTransaction
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/** One normalised section of the learner state, stored as web-format JSON. */
@Entity(tableName = "sections")
data class SectionEntity(@PrimaryKey val name: String, val json: String)

/** A progress record in compact web form (only fields with evidence). */
@Entity(tableName = "records")
data class RecordEntity(@PrimaryKey val id: String, val json: String)

/** passes, comprehension and speaking counters. */
@Entity(tableName = "counters", primaryKeys = ["kind", "id"])
data class CounterEntity(val kind: String, val id: String, val value: Int)

@Entity(tableName = "activity")
data class ActivityEntity(@PrimaryKey val day: String, val json: String)

/** Every credited Japanese clip, keyed by its unique play instance (duplicates are ignored). */
@Entity(tableName = "heard")
data class HeardEntity(@PrimaryKey val instanceId: String, val lineId: String, val phase: String, val atMs: Long, val day: String)

/** Audit trail of imports, resets and restores (no learner content). */
@Entity(tableName = "journal")
data class JournalEntity(@PrimaryKey(autoGenerate = true) val id: Long = 0, val atMs: Long, val kind: String, val detail: String)

@Dao
interface UserDao {
    @Query("SELECT * FROM sections") suspend fun sections(): List<SectionEntity>
    @Query("SELECT * FROM records") suspend fun records(): List<RecordEntity>
    @Query("SELECT * FROM counters") suspend fun counters(): List<CounterEntity>
    @Query("SELECT * FROM activity") suspend fun activity(): List<ActivityEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun putSections(rows: List<SectionEntity>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun putRecords(rows: List<RecordEntity>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun putCounters(rows: List<CounterEntity>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun putActivity(rows: List<ActivityEntity>)
    @Insert(onConflict = OnConflictStrategy.IGNORE) suspend fun putHeard(row: HeardEntity): Long
    @Insert suspend fun journal(row: JournalEntity)

    @Query("DELETE FROM records WHERE id IN (:ids)") suspend fun deleteRecords(ids: List<String>)
    @Query("DELETE FROM counters WHERE kind = :kind AND id IN (:ids)") suspend fun deleteCounters(kind: String, ids: List<String>)
    @Query("DELETE FROM activity WHERE day IN (:days)") suspend fun deleteActivity(days: List<String>)
    @Query("DELETE FROM sections") suspend fun clearSections()
    @Query("DELETE FROM records") suspend fun clearRecords()
    @Query("DELETE FROM counters") suspend fun clearCounters()
    @Query("DELETE FROM activity") suspend fun clearActivity()
    @Query("DELETE FROM heard") suspend fun clearHeard()
    @Query("SELECT COUNT(*) FROM heard") suspend fun heardCount(): Int
    @Query("DELETE FROM heard WHERE atMs < :beforeMs") suspend fun pruneHeard(beforeMs: Long): Int
    @Query("SELECT * FROM journal ORDER BY id DESC LIMIT 50") suspend fun recentJournal(): List<JournalEntity>
}

@Database(
    entities = [SectionEntity::class, RecordEntity::class, CounterEntity::class, ActivityEntity::class, HeardEntity::class, JournalEntity::class],
    version = 2,
    exportSchema = true,
)
abstract class UserDatabase : RoomDatabase() {
    abstract fun dao(): UserDao

    /** Runs [block] atomically: any failure rolls back every write. */
    suspend fun <T> atomically(block: suspend () -> T): T = withTransaction { block() }

    companion object {
        const val NAME = "learner.db"

        /** v1 had no journal table. Kept as an explicit, tested migration. */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS `journal` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `atMs` INTEGER NOT NULL, `kind` TEXT NOT NULL, `detail` TEXT NOT NULL)")
            }
        }

        fun build(context: Context, name: String? = NAME): UserDatabase {
            val builder = if (name == null) Room.inMemoryDatabaseBuilder(context, UserDatabase::class.java)
            else Room.databaseBuilder(context, UserDatabase::class.java, name)
            return builder.addMigrations(MIGRATION_1_2).build()
        }
    }
}

