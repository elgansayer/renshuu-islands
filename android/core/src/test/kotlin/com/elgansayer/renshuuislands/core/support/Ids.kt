package com.elgansayer.renshuuislands.core.support

import com.elgansayer.renshuuislands.core.backup.ContentIds
import com.elgansayer.renshuuislands.core.backup.ContentIdsBuilder
import com.elgansayer.renshuuislands.core.content.Island
import com.elgansayer.renshuuislands.core.content.objects
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject

object Ids {
    val ids: ContentIds by lazy {
        val c = TestData.catalog
        val legacy = TestData.json("legacy").jsonObject
        ContentIdsBuilder.build(
            c.courseIslands, legacy["islands"]!!.objects().map { Island.from(it) }, c.allSentences,
            TestData.json("book").jsonObject["sentences"]!!.objects().map { it["id"].toString().trim('"') }.toSet(),
            legacy["monologues"]!!.jsonArray, TestData.json("characters").jsonObject.keys,
            TestData.json("words").jsonArray, TestData.json("papers").jsonObject,
        )
    }
}
