package com.elgansayer.renshuuislands.core.ai

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement

/** A small valid island reply in the shape engine.js `islandSchema` asks for. */
object AiFixtures {
    fun islandJson(
        islandKana: String = "しゅうまつ の しま",
        firstTokenKana: String = "わたし",
        blankIndex: String = "1",
        distractors: String = """["を","に","が"]""",
        level: String = "N4",
    ): String = """
        {"name":"A weekend away","kana":"$islandKana","description":"Plans for a short trip.","sentences":[
          {"english":"I will go to Tokyo.","level":"$level","ttsText":"私は東京に行きます。","blankIndex":$blankIndex,"distractors":$distractors,
           "patternNote":"に marks the destination.","tokens":[
             {"kana":"$firstTokenKana","romaji":"watashi","pos":"pronoun","meaning":"I","tts":"私"},
             {"kana":"は","romaji":"wa","pos":"particle","meaning":"topic","tts":"は"},
             {"kana":"とうきょう","romaji":"toukyou","pos":"noun","meaning":"Tokyo","tts":"東京"},
             {"kana":"に","romaji":"ni","pos":"particle","meaning":"to","tts":"に"},
             {"kana":"いきます","romaji":"ikimasu","pos":"verb","meaning":"go","tts":"行きます"}]},
          {"english":"Let's eat together.","level":"N9","ttsText":"一緒に食べましょう。","blankIndex":1,"distractors":["のみましょう","みましょう","ねましょう"],
           "patternNote":"ましょう makes an invitation.","tokens":[
             {"kana":"いっしょに","romaji":"issho ni","pos":"adverb","meaning":"together","tts":"一緒に"},
             {"kana":"たべましょう","romaji":"tabemashou","pos":"verb","meaning":"let's eat","tts":"食べましょう"}]}
        ]}
    """.trimIndent()

    fun island(json: String = islandJson()): JsonElement = Json.parseToJsonElement(json)
}
