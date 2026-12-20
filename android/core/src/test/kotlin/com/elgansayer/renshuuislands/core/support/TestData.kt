package com.elgansayer.renshuuislands.core.support

import com.elgansayer.renshuuislands.core.content.JsonCourseCatalog
import com.elgansayer.renshuuislands.core.content.RiJson
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.jsonObject
import java.io.File

/** Loads the supplied reference data from ../data (never a hand-made curriculum). */
object TestData {
    val dir: File = File(System.getProperty("ri.dataDir") ?: "../../data")
    fun json(name: String): JsonElement = RiJson.parseToJsonElement(File(dir, "$name.json").readText())
    val catalog: JsonCourseCatalog by lazy { JsonCourseCatalog(json("book").jsonObject, json("legacy").jsonObject) }
}
