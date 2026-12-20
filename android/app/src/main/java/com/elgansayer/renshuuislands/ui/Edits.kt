package com.elgansayer.renshuuislands.ui

import com.elgansayer.renshuuislands.core.backup.UserState
import com.elgansayer.renshuuislands.core.content.Island
import com.elgansayer.renshuuislands.core.content.Sentence
import com.elgansayer.renshuuislands.data.ContentStore
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

fun UserState.withSetting(key: String, value: Any): UserState {
    val v = when (value) {
        is Boolean -> JsonPrimitive(value)
        is Int -> JsonPrimitive(value)
        is Long -> JsonPrimitive(value)
        is Double -> com.elgansayer.renshuuislands.core.backup.WebNormaliser.num(value)
        is Float -> com.elgansayer.renshuuislands.core.backup.WebNormaliser.num(value.toDouble())
        else -> JsonPrimitive(value.toString())
    }
    return copy(settings = JsonObject(settings + (key to v)))
}

fun UserState.withCourse(key: String, value: kotlinx.serialization.json.JsonElement): UserState = copy(course = JsonObject(course + (key to value)))

/** Built-in or personal line by ID. */
fun ContentStore.line(s: UserState, id: String?): Sentence? =
    id?.let { builtinSentence(it) ?: s.sentences.firstOrNull { x -> x.id == it } }

fun ContentStore.islandOf(s: UserState, id: String?): Island? = id?.let { island(it) ?: s.islands.firstOrNull { x -> x.id == it } }

/** Lines of an island: built-in lines followed by personal lines added to it. */
fun ContentStore.linesOf(s: UserState, islandId: String): List<Sentence> =
    builtinLines(islandId) + s.sentences.filter { it.islandId == islandId }

fun UserState.isParked(id: String) = progress.records[id]?.parked == true
fun UserState.isFavourite(id: String) = id in favorites
fun UserState.toggleFavourite(id: String) = copy(favorites = if (id in favorites) favorites - id else favorites + id)

fun UserState.retire(islandId: String, on: Boolean): UserState {
    val cur = retired
    val next = if (on) cur + islandId else cur - islandId
    return withCourse("retired", JsonArray(next.map(::JsonPrimitive)))
}

/** Japanese for display: the written form, or kana when the learner hides kanji. */
fun Sentence.display(kanaOnly: Boolean): String = if (kanaOnly) kana else ttsText
