package com.elgansayer.renshuuislands.data

import android.util.Log
import com.elgansayer.renshuuislands.core.backup.BackupException
import com.elgansayer.renshuuislands.core.backup.ContentIds
import com.elgansayer.renshuuislands.core.backup.UserState
import com.elgansayer.renshuuislands.core.backup.WebNormaliser
import com.elgansayer.renshuuislands.core.content.RiJson
import com.elgansayer.renshuuislands.core.playback.Clock
import com.elgansayer.renshuuislands.core.progress.DayActivity
import com.elgansayer.renshuuislands.core.progress.ProgressRecord
import com.elgansayer.renshuuislands.core.time.Days
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.put
import java.time.ZoneId

/**
 * Owns the learner state. Like the web app, stored data is validated by the same normaliser used
 * for imports on every load. Updates are serialised and persisted atomically; only changed rows
 * are written.
 */
class StateRepository(
    private val db: UserDatabase,
    private val ids: () -> ContentIds,
    private val clock: Clock,
    private val zone: () -> ZoneId = { ZoneId.systemDefault() },
) {
    private val dao = db.dao()
    private val mutex = Mutex()
    private val _state = MutableStateFlow(UserState())
    val state: StateFlow<UserState> = _state.asStateFlow()

    /** Raw stored data that failed validation; saving is blocked until the learner resolves it. */
    @Volatile var recoveryRaw: String? = null
        private set
    @Volatile var loaded = false
        private set

    private var written = Snapshot()

    private data class Snapshot(
        val sections: Map<String, String> = emptyMap(),
        val records: Map<String, ProgressRecord> = emptyMap(),
        val counters: Map<String, Map<String, Int>> = emptyMap(),
        val activity: Map<String, DayActivity> = emptyMap(),
    )

    fun today(): String = Days.of(clock.nowMs(), zone())

    suspend fun load(): UserState = mutex.withLock {
        val sections = dao.sections().associate { it.name to it.json }
        val fresh = sections.isEmpty()
        val raw: JsonObject = if (fresh) JsonObject(emptyMap()) else assemble(sections)
        val result = if (fresh) UserState() else try {
            WebNormaliser.normalise(raw, ids()).state
        } catch (e: BackupException) {
            Log.w(TAG, "stored state failed validation; entering recovery mode")
            recoveryRaw = raw.toString()
            UserState()
        }
        _state.value = result
        written = if (fresh) Snapshot() else snapshot(result)
        if (fresh) persist(result)
        loaded = true
        result
    }

    private suspend fun assemble(sections: Map<String, String>): JsonObject {
        val records = dao.records().associate { it.id to RiJson.parseToJsonElement(it.json) }
        val counters = dao.counters().groupBy { it.kind }.mapValues { (_, rows) -> JsonObject(rows.associate { it.id to JsonPrimitive(it.value) }) }
        val activity = JsonObject(dao.activity().associate { it.day to RiJson.parseToJsonElement(it.json) })
        val top = sections["top"]?.let { RiJson.parseToJsonElement(it).jsonObject } ?: JsonObject(emptyMap())
        val progressMeta = sections["progressMeta"]?.let { RiJson.parseToJsonElement(it).jsonObject } ?: JsonObject(emptyMap())
        val out = LinkedHashMap<String, JsonElement>()
        out.putAll(top)
        for (k in SECTION_KEYS) sections[k]?.let { out[k] = RiJson.parseToJsonElement(it) }
        for (k in COUNTER_KINDS) out[k] = counters[k] ?: JsonObject(emptyMap())
        out["activity"] = activity
        out["progress"] = JsonObject(progressMeta + ("records" to JsonObject(records)))
        sections["retained"]?.let { r -> RiJson.parseToJsonElement(r).jsonObject.forEach { (k, v) -> out.putIfAbsent(k, v) } }
        out["version"] = JsonPrimitive(1)
        return JsonObject(out)
    }

    /** Applies a pure update and persists the changed parts in one transaction. */
    suspend fun update(change: (UserState) -> UserState): UserState = mutex.withLock {
        val before = _state.value
        val after = change(before)
        if (after === before) return@withLock before
        _state.value = after
        if (recoveryRaw == null) persist(after)
        after
    }

    /** Replaces everything (import, restore, reset) atomically; rolls back on any failure. */
    suspend fun replaceAll(next: UserState, journal: String) = mutex.withLock {
        db.atomically {
            dao.clearSections(); dao.clearRecords(); dao.clearCounters(); dao.clearActivity()
            written = Snapshot()
            writeDiff(next)
            dao.journal(JournalEntity(atMs = clock.nowMs(), kind = "replace", detail = journal))
        }
        recoveryRaw = null
        _state.value = next
    }

    /** Records a heard clip once; returns false for a duplicate instance. */
    suspend fun recordHeardOnce(instanceId: String, lineId: String, phase: String, atMs: Long): Boolean =
        dao.putHeard(HeardEntity(instanceId, lineId, phase, atMs, Days.of(atMs, zone()))) != -1L

    /** Drops duplicate-suppression rows older than [days] days (credits themselves live in progress). */
    suspend fun pruneHeard(days: Int = 14) = dao.pruneHeard(clock.nowMs() - days * 86_400_000L)

    suspend fun journal(kind: String, detail: String) = dao.journal(JournalEntity(atMs = clock.nowMs(), kind = kind, detail = detail))
    suspend fun recentJournal() = dao.recentJournal()

    private suspend fun persist(s: UserState) {
        val stamped = s
        db.atomically { writeDiff(stamped) }
    }

    private fun sectionsOf(s: UserState): Map<String, String> {
        val web = WebNormaliser.toWebJson(s, null)
        val m = LinkedHashMap<String, String>()
        for (k in SECTION_KEYS) m[k] = web[k].toString()
        m["top"] = buildJsonObject {
            put("activeIslandId", s.activeIslandId); put("tab", s.tab)
            s.savedAt?.let { put("savedAt", it) }
        }.toString()
        m["progressMeta"] = buildJsonObject {
            put("sessions", s.progress.sessions)
            s.progress.lastBackupAt?.let { put("lastBackupAt", it) }
            s.progress.resume?.let { put("resume", it) }
        }.toString()
        m["retained"] = s.retained.toString()
        return m
    }

    private fun countersOf(s: UserState) = mapOf("comprehension" to s.comprehension, "speaking" to s.speaking, "passes" to s.passes)

    private fun snapshot(s: UserState) = Snapshot(sectionsOf(s), s.progress.records, countersOf(s), s.activity)

    private suspend fun writeDiff(s: UserState) {
        val sections = sectionsOf(s)
        val changed = sections.filter { (k, v) -> written.sections[k] != v }.map { SectionEntity(it.key, it.value) }
        if (changed.isNotEmpty()) dao.putSections(changed)

        val recs = s.progress.records
        if (recs !== written.records) {
            val put = recs.filter { (id, r) -> written.records[id] != r || !written.records.containsKey(id) }
                .map { RecordEntity(it.key, it.value.compactJson().toString()) }
            if (put.isNotEmpty()) dao.putRecords(put)
            val gone = written.records.keys.filter { it !in recs }
            if (gone.isNotEmpty()) gone.chunked(500).forEach { dao.deleteRecords(it) }
        }
        val counters = countersOf(s)
        for ((kind, map) in counters) {
            val old = written.counters[kind] ?: emptyMap()
            if (map === old) continue
            val put = map.filter { (id, v) -> old[id] != v }.map { CounterEntity(kind, it.key, it.value) }
            if (put.isNotEmpty()) dao.putCounters(put)
            val gone = old.keys.filter { it !in map }
            if (gone.isNotEmpty()) gone.chunked(500).forEach { dao.deleteCounters(kind, it) }
        }
        if (s.activity !== written.activity) {
            val json = WebNormaliser.activityJson(s.activity)
            val put = s.activity.filter { (d, a) -> written.activity[d] != a }.map { ActivityEntity(it.key, json[it.key].toString()) }
            if (put.isNotEmpty()) dao.putActivity(put)
            val gone = written.activity.keys.filter { it !in s.activity }
            if (gone.isNotEmpty()) dao.deleteActivity(gone)
        }
        written = Snapshot(sections, recs, counters, s.activity)
    }

    companion object {
        private const val TAG = "StateRepository"
        val SECTION_KEYS = listOf(
            "settings", "favorites", "mnemonics", "vocabMissed", "customIslands", "customSentences",
            "storyProgress", "course", "exams", "dictionary", "walk", "kanji", "listening",
        )
        val COUNTER_KINDS = listOf("comprehension", "speaking", "passes")
    }
}
