package com.elgansayer.renshuuislands.core.backup

import com.elgansayer.renshuuislands.core.content.RiJson
import com.elgansayer.renshuuislands.core.progress.Progress
import com.elgansayer.renshuuislands.core.time.Days
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.put
import java.nio.ByteBuffer
import java.nio.charset.CharacterCodingException
import java.nio.charset.CodingErrorAction

/**
 * Reading and writing backup files. Accepts the website's `Renshuu-Islands-backup.json` (optional
 * UTF-8 BOM, version 1) and the app's native backup, which wraps the same web object plus
 * native-only preferences.
 */
object BackupFile {
    /** The web app checks 24 MiB (its message says 8 MB); the larger, executable limit is kept. */
    const val MAX_BYTES = 24 * 1024 * 1024
    const val WEB_FILE_NAME = "Renshuu-Islands-backup.json"
    const val NATIVE_FORMAT = "renshuu-islands-android"
    const val NATIVE_VERSION = 1
    const val TOO_LARGE = "That backup is too large. Choose a file smaller than 24 MB."
    const val UNREADABLE = "This file could not be imported. Your current progress is unchanged."

    @OptIn(ExperimentalSerializationApi::class)
    private val pretty = Json { prettyPrint = true; prettyPrintIndent = "  " }

    data class Parsed(val web: JsonObject, val native: JsonObject?, val isNative: Boolean)

    /** Size, encoding and JSON checks. Never modifies the source bytes. */
    fun parse(bytes: ByteArray): Parsed {
        if (bytes.size > MAX_BYTES) throw BackupException(TOO_LARGE)
        val text = try {
            Charsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT).onUnmappableCharacter(CodingErrorAction.REPORT)
                .decode(ByteBuffer.wrap(bytes)).toString()
        } catch (_: CharacterCodingException) {
            throw BackupException(UNREADABLE)
        }
        val body = text.removePrefix("\uFEFF")
        val root = try { RiJson.parseToJsonElement(body) } catch (_: Exception) { throw BackupException(UNREADABLE) }
        val o = root as? JsonObject ?: throw BackupException(WebNormaliser.NOT_SUPPORTED)
        val format = (o["format"] as? JsonPrimitive)?.contentOrNull
        if (format == NATIVE_FORMAT) {
            val v = (o["formatVersion"] as? JsonPrimitive)?.contentOrNull?.toIntOrNull()
            if (v == null || v > NATIVE_VERSION) throw BackupException("This backup was made by a newer version of Renshuu Islands.")
            val web = o["web"] as? JsonObject ?: throw BackupException(WebNormaliser.NOT_SUPPORTED)
            return Parsed(web, o["native"] as? JsonObject, true)
        }
        return Parsed(o, null, false)
    }

    /** Counts and warnings shown before the learner confirms an import. */
    data class Preview(
        val customIslands: Int,
        val customSentences: Int,
        val records: Int,
        val knownLines: Int,
        val favorites: Int,
        val activityDays: Int,
        val examsFinished: Int,
        val kanjiRecords: Int,
        val dictionaryWords: Int,
        val bookmarkLineId: String?,
        val bookmarkDone: Boolean,
        val activeIslandId: String,
        val savedAt: String?,
        val warnings: List<String>,
        val unsupported: List<String>,
        val webVoiceToMap: String?,
        val provider: String,
    )

    fun preview(result: WebNormaliser.Result): Preview {
        val s = result.state
        return Preview(
            customIslands = s.customIslands.size,
            customSentences = s.customSentences.size,
            records = s.progress.records.count { !it.value.isDefault },
            knownLines = s.progress.records.count { Progress.status(it.value).known },
            favorites = s.favorites.size,
            activityDays = s.activity.size,
            examsFinished = (s.exams["history"] as? kotlinx.serialization.json.JsonArray)?.size ?: 0,
            kanjiRecords = (s.kanji["records"] as? JsonObject)?.size ?: 0,
            dictionaryWords = s.dictionary.size,
            bookmarkLineId = s.walk.id,
            bookmarkDone = s.walk.done,
            activeIslandId = s.activeIslandId,
            savedAt = s.savedAt,
            warnings = result.report.warnings,
            unsupported = result.report.unsupported,
            webVoiceToMap = s.settingString("browserVoiceURI").takeIf { it.isNotEmpty() },
            provider = s.settingString("provider"),
        )
    }

    /** Website-compatible export: BOM, two-space JSON, compact progress, version 1. */
    fun webExport(state: UserState, nowMs: Long): String {
        val stamped = state.copy(progress = state.progress.copy(lastBackupAt = Days.isoNow(nowMs)))
        return "\uFEFF" + pretty.encodeToString(JsonObject.serializer(), WebNormaliser.toWebJson(stamped, Days.isoNow(nowMs)))
    }

    /** Native backup: the web object plus native preferences and retained unknown fields. Never secrets. */
    fun nativeExport(state: UserState, native: JsonObject, nowMs: Long, appVersion: String): String {
        val stamped = state.copy(progress = state.progress.copy(lastBackupAt = Days.isoNow(nowMs)))
        val o = buildJsonObject {
            put("format", NATIVE_FORMAT)
            put("formatVersion", NATIVE_VERSION)
            put("appVersion", appVersion)
            put("exportedAt", Days.isoNow(nowMs))
            put("web", WebNormaliser.toWebJson(stamped, Days.isoNow(nowMs)))
            put("native", native)
            put("retained", state.retained)
        }
        return "\uFEFF" + pretty.encodeToString(JsonObject.serializer(), o)
    }
}
