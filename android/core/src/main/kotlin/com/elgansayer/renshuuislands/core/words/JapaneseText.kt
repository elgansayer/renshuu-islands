package com.elgansayer.renshuuislands.core.words

import java.text.Normalizer

/** Text helpers shared by the vocabulary and kanji rules (dictionary.js / kanji.js). */
object JapaneseText {
    /** JavaScript's `\s` set, so folding and alignment treat spaces exactly as the web app does. */
    fun isSpace(c: Char): Boolean = c == ' ' || c in '\t'..'\r' || c == '\u00a0' || c == '\u1680' ||
        c in '\u2000'..'\u200a' || c == '\u2028' || c == '\u2029' || c == '\u202f' || c == '\u205f' ||
        c == '\u3000' || c == '\ufeff'

    fun isSpace(s: String): Boolean = s.isNotEmpty() && s.all(::isSpace)

    /** `fold`: NFKC, lower case, katakana ァ-ヶ to hiragana, every space removed. */
    fun fold(v: String): String {
        val n = Normalizer.normalize(v, Normalizer.Form.NFKC).lowercase()
        val out = StringBuilder(n.length)
        for (c in n) {
            if (isSpace(c)) continue
            out.append(if (c in 'ァ'..'ヶ') c - 0x60 else c)
        }
        return out.toString()
    }

    /** `\p{Script=Han}` for one code point (includes 々). */
    fun isHan(cp: Int): Boolean = Character.UnicodeScript.of(cp) == Character.UnicodeScript.HAN

    fun hasHan(s: String): Boolean = s.codePoints().anyMatch(::isHan)

    /** `[...s]`: the string split into code points. */
    fun codePoints(s: String): List<String> = s.codePoints().toArray().map { String(Character.toChars(it)) }

    /** Unique Han characters in order of first appearance (exam.js `han`). */
    fun han(text: String): String = codePoints(text).filter { isHan(it.codePointAt(0)) }.distinct().joinToString("")
}
