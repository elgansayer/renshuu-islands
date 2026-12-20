package com.elgansayer.renshuuislands.core.course

/**
 * atlas.js:2 `RIReadingGuide`: readings for grammar labels and explanatory prose when the learner
 * studies in kana. Lesson lines have their own authored kana and never pass through here.
 */
object ReadingGuide {
    private val TOKENS = """
        国くに 人ひと 本ほん 場所ばしょ 前まえ 隣となり 中なか 曜日ようび 今日きょう 明日あした 月がつ 日にち 何日なんにち 時じ 半はん 一ひと 大おお 二ふた 欲ほ 好す 嫌きら 上手じょうず
        下手へた 得意とくい 苦手にがて 分わ 少すこ 全然ぜんぜん 形容詞けいようし 名詞めいし 一番いちばん 何なに 行い 来き 乗の 物もの 歩ある 電車でんしゃ 図書館としょかん 読よ 一人ひとり
        五段動詞ごだんどうし 買か 一段動詞いちだんどうし 食た 見み 帰かえ 勉強べんきょう 一緒いっしょ 辞書形じしょけい 形けい 飲の 話はな 待ま 撮と 遊あそ 死し 聞き 泳およ 願ねが
        毎日まいにち 写真しゃしん 後あと 書か 結婚けっこん 間あいだ 寝ね 釣つ 予定よてい 意向形いこうけい 思おも 可能形かのうけい 窓まど 開あ 禁止きんし 条件じょうけん 言い 伝聞でんぶん
        様子ようす 疑問詞ぎもんし 受身形うけみけい 迷惑めいわく 受身うけみ 雨あめ 降ふ 使役形しえきけい 使役受身しえきうけみ 尊敬語そんけいご 覧らん 召め 上うえ 自動詞じどうし 他動詞たどうし
        慣な 無理むり 価値かち 始はじ 続つづ 限かぎ 時間じかん 許ゆる 楽たの 決き 迷まよ 場合ばあい 万一まんいち 可能性かのうせい 高たか 低ひく 困こま 一方いっぽう 必かなら 関かん 向む
        意見いけん 確たし 評判ひょうばん 点てん 対たい 頼たの 必要ひつよう 忘わす 最中さいちゅう 途中とちゅう 際さい 次第しだい 直後ちょくご 初はじ 伴ともな 見込みこ 傾向けいこう 結果けっか
        比くら 違ちが 本当ほんとう 込こ 問と 有無うむ 対象たいしょう 中心ちゅうしん 先立さきだ 当あ 通つう 応おう 以上いじょう 超こ 満み 得え 越こ 基もと 沿そ 踏ふ 抜ぬ 加くわ 別べつ
        反はん 契機けいき 切き 相違そうい 起お 反面はんめん 以来いらい 折おり 末すえ 幸さいわ 拝見はいけん 存ぞん 伺うかが 訪たず 申もう 直なお 気味ぎみ
    """.trimIndent()

    private val SPECIAL = listOf(
        "来る" to "くる", "来ない" to "こない", "上がる" to "あがる", "上げ" to "あげ", "通して" to "とおして",
        "応えて" to "こたえて", "応える" to "こたえる", "得る" to "うる", "気味" to "ぎみ",
    )

    /** Kanji run to kana; a later token overrides an earlier one, as in the web table. */
    private val TABLE: Map<String, String> = LinkedHashMap<String, String>().apply {
        for (token in TOKENS.split(Regex("\\s+"))) {
            if (token.isEmpty()) continue
            val cps = token.codePoints().toArray()
            var i = 0
            while (i < cps.size && Character.UnicodeScript.of(cps[i]) == Character.UnicodeScript.HAN) i++
            if (i == 0 || i == cps.size) continue
            put(String(cps, 0, i), String(cps, i, cps.size - i))
        }
    }

    /** `RIReadingGuide(value)`: fixed phrases first, then each whole Han run from the table. */
    fun apply(value: String): String {
        var v = value
        for ((k, r) in SPECIAL) v = v.replace(k, r)
        val cps = v.codePoints().toArray()
        val out = StringBuilder(v.length)
        var i = 0
        while (i < cps.size) {
            if (Character.UnicodeScript.of(cps[i]) != Character.UnicodeScript.HAN) { out.appendCodePoint(cps[i]); i++; continue }
            var j = i
            while (j < cps.size && Character.UnicodeScript.of(cps[j]) == Character.UnicodeScript.HAN) j++
            val run = String(cps, i, j - i)
            out.append(TABLE[run] ?: run)
            i = j
        }
        return out.toString()
    }

    val size: Int get() = TABLE.size
}
