package com.elgansayer.renshuuislands.core.content

/**
 * Schema of the prepackaged, read-only content database (assets/content/content.db).
 * Generated at build time by :contentgen from the JSON files in ../data; user records live elsewhere.
 * Bump [VERSION] whenever the table layout changes.
 */
object ContentSchema {
    const val VERSION = 1
    const val ASSET_PATH = "content/content.db"

    val CREATE = listOf(
        "CREATE TABLE meta (key TEXT PRIMARY KEY NOT NULL, value TEXT NOT NULL)",
        // source: 'book' (course compiler output) or 'legacy' (RI_DATA original material)
        "CREATE TABLE units (id TEXT PRIMARY KEY NOT NULL, ord INTEGER NOT NULL, source TEXT NOT NULL, level TEXT NOT NULL, track TEXT NOT NULL, number INTEGER, name TEXT NOT NULL, kana TEXT NOT NULL, description TEXT NOT NULL, color TEXT NOT NULL, icon TEXT NOT NULL, topic TEXT, grammar TEXT, json TEXT NOT NULL)",
        "CREATE TABLE sentences (id TEXT PRIMARY KEY NOT NULL, ord INTEGER NOT NULL, source TEXT NOT NULL, island_id TEXT NOT NULL REFERENCES units(id), level TEXT NOT NULL, tts_text TEXT NOT NULL, english TEXT NOT NULL, kana TEXT NOT NULL, romaji TEXT NOT NULL, json TEXT NOT NULL)",
        "CREATE INDEX sentences_island ON sentences(island_id, ord)",
        "CREATE TABLE words (ord INTEGER PRIMARY KEY NOT NULL, source TEXT NOT NULL, json TEXT NOT NULL)",
        "CREATE TABLE characters (key TEXT PRIMARY KEY NOT NULL, json TEXT NOT NULL)",
        "CREATE TABLE papers (level TEXT NOT NULL, idx INTEGER NOT NULL, json TEXT NOT NULL, PRIMARY KEY(level, idx))",
        // whole documents that are small and read as a unit: legacy extras, syllabary, course exams
        "CREATE TABLE documents (name TEXT PRIMARY KEY NOT NULL, json TEXT NOT NULL)",
    )

    /** Reference counts that the bundled data must satisfy (data/counts.json). */
    object Expected {
        const val ISLANDS = 620
        const val LINES = 9300
        const val LINES_PER_ISLAND = 15
        const val QUESTIONS = 1240
        const val LATER = 1240
        const val CONTEXT = 96
        const val PAPERS = 20
        const val PAPER_ITEMS = 1770
        const val WORDS = 5602
        const val CHARACTERS = 1488
        const val EXTRA_WORDS = 63
        val ISLANDS_PER_LEVEL = mapOf("N5" to 80, "N4" to 120, "N3" to 180, "N2" to 240)
    }
}
