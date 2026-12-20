package com.elgansayer.renshuuislands.core.walk

import com.elgansayer.renshuuislands.core.content.Island
import com.elgansayer.renshuuislands.core.content.Sentence

/** Read-only view of the bundled course that the route planner needs. */
interface CourseCatalog {
    /** Level order, e.g. N5, N4, N3, N2. */
    val levels: List<String>
    /** The 620 course units in book order. */
    val courseIslands: List<Island>
    /** Predefined legacy islands that are not course units (RI_DATA.islands minus core). */
    val predefinedIslands: List<Island>
    /** Built-in lines for an island in authored order (course or legacy). */
    fun builtinLines(islandId: String): List<Sentence>
    fun builtinSentence(id: String): Sentence?
}

/** The learner-specific inputs to `RIWalk.path`. */
data class RouteInputs(
    val customIslands: List<Island> = emptyList(),
    val customSentences: List<Sentence> = emptyList(),
    /** S.course.links: personal island ID -> parent course island ID. */
    val links: Map<String, String> = emptyMap(),
    /** S.course.retired: island IDs set aside. */
    val retired: Set<String> = emptySet(),
    /** S.course.level: the learner's current level. */
    val courseLevel: String = "N5",
    /** True when the progress record for a line is parked. */
    val isParked: (String) -> Boolean = { false },
)

data class IslandSection(
    val island: Island,
    /** All lines of the island (including excluded ones), as in the web `meta.lines`. */
    val lines: List<Sentence>,
    /** Ordinal of this island within the route. */
    val number: Int,
    /** Index of the island's first playable line within [Route.lines]. */
    val first: Int,
    val firstLine: Sentence,
)

data class Route(
    val lines: List<Sentence>,
    val islands: List<Island>,
    val sections: Map<String, IslandSection>,
    /** Index of the starting line in [lines], or -1 if the start was excluded and nothing follows. */
    val at: Int,
    val root: Island?,
) {
    fun sectionFor(line: Sentence): IslandSection? = sections[line.islandId]
    fun indexOf(lineId: String): Int = lines.indexOfFirst { it.id == lineId }
}

/** Exact port of `RIWalk.path(S, from)` and `RIWalk.find`. */
class RoutePlanner(private val catalog: CourseCatalog) {

    fun find(inputs: RouteInputs, id: String?): Sentence? =
        id?.let { catalog.builtinSentence(it) ?: inputs.customSentences.firstOrNull { s -> s.id == it } }

    fun path(walk: WalkSettings, inputs: RouteInputs, from: String?): Route {
        val start = find(inputs, from)
        val custom = LinkedHashMap<String, MutableList<Sentence>>()
        inputs.customIslands.forEach { custom[it.id] = mutableListOf() }
        for (s in inputs.customSentences) custom.getOrPut(s.islandId) { mutableListOf() }.add(s)
        val manual = inputs.customIslands
        val predefined = catalog.predefinedIslands
        val origin = (manual + predefined).firstOrNull { it.id == start?.islandId }
        val order: List<Island> = when {
            origin != null && (!walk.mix || manual.none { it.id == origin.id }) ->
                (manual + predefined).filter { it.track == origin.track }
            walk.mix && manual.isNotEmpty() -> buildList {
                val parents = manual.associate { it.id to inputs.links[it.id] }
                for (level in catalog.levels) {
                    for (u in catalog.courseIslands) if (u.level == level) {
                        add(u)
                        addAll(manual.filter { parents[it.id] == u.id })
                    }
                    addAll(manual.filter { parents[it.id].isNullOrEmpty() && it.level == level })
                }
                addAll(manual.filter { parents[it.id].isNullOrEmpty() && it.level !in catalog.levels })
            }
            else -> catalog.courseIslands
        }
        val root = order.firstOrNull { it.id == start?.islandId }
            ?: order.firstOrNull { it.level == inputs.courseLevel }
            ?: order.firstOrNull()
        val ids = ArrayList<Sentence>()
        val islands = ArrayList<Island>()
        val meta = LinkedHashMap<String, IslandSection>()
        var at = -1
        var passedStart = start == null
        for (u in order) {
            if (walk.scope == WalkScope.ISLAND && root?.id != u.id) continue
            if (walk.scope == WalkScope.LEVEL && root?.level != u.level) continue
            val lines = catalog.builtinLines(u.id) + (custom[u.id] ?: emptyList())
            for (s in lines) {
                if (start != null && s === start) passedStart = true
                if (u.id in inputs.retired || inputs.isParked(s.id)) continue
                if (at == -1 && passedStart) at = ids.size
                if (u.id !in meta) {
                    meta[u.id] = IslandSection(u, lines, islands.size, ids.size, s)
                    islands += u
                }
                ids += s
            }
        }
        return Route(ids, islands, meta, at, root)
    }
}
