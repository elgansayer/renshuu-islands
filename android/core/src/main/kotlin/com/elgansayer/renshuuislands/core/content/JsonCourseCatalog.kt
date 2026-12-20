package com.elgansayer.renshuuislands.core.content

import com.elgansayer.renshuuislands.core.walk.CourseCatalog
import kotlinx.serialization.json.JsonObject

/** A catalogue built from parsed book.json and legacy.json (tests and build tools). */
class JsonCourseCatalog(book: JsonObject, legacy: JsonObject) : CourseCatalog {
    override val levels: List<String> = book.arr("levels")?.mapNotNull { it.asStringOrNull() } ?: emptyList()
    override val courseIslands: List<Island> = book.arr("units")!!.objects().map { Island.from(it) }
    override val predefinedIslands: List<Island>
    private val byIsland = LinkedHashMap<String, MutableList<Sentence>>()
    private val byId = HashMap<String, Sentence>()

    init {
        val core = courseIslands.map { it.id }.toSet()
        predefinedIslands = (legacy.arr("islands")?.objects() ?: emptyList()).map { Island.from(it) }.filter { it.id !in core }
        val lines = (legacy.arr("sentences")?.objects() ?: emptyList()) + book.arr("sentences")!!.objects()
        for (o in lines) {
            val s = Sentence.from(o)
            byIsland.getOrPut(s.islandId) { mutableListOf() }.add(s)
            byId.putIfAbsent(s.id, s)
        }
    }

    override fun builtinLines(islandId: String): List<Sentence> = byIsland[islandId] ?: emptyList()
    override fun builtinSentence(id: String): Sentence? = byId[id]
    val allSentences: Collection<Sentence> get() = byId.values
}
