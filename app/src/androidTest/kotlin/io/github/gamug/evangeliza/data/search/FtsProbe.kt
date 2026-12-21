package io.github.gamug.evangeliza.data.search

import android.database.sqlite.SQLiteDatabase

/** The FTS4 side of the benchmark, on the throwaway benchmark database only; the app schema is not touched. */
internal class FtsProbe(private val database: SQLiteDatabase) {
    /** Creates the external-content index and fills it. */
    fun build() {
        database.execSQL(
            "CREATE VIRTUAL TABLE verse_fts USING fts4(content=\"verse\", normalized_text, tokenize=simple)"
        )
        database.execSQL("INSERT INTO verse_fts(verse_fts) VALUES('rebuild')")
        database.rawQuery("PRAGMA wal_checkpoint(TRUNCATE)", null).use { it.moveToFirst() }
    }

    /** Rows found by [words] in [versionCode], at most [limit]. */
    fun count(versionCode: String, words: List<String>, limit: Int): Int =
        database.rawQuery(sql(limit), arrayOf(words.joinToString(" "), versionCode)).use { cursor ->
            var rows = 0
            while (cursor.moveToNext()) {
                cursor.getString(TEXT_COLUMN)
                rows++
            }
            rows
        }

    /** The SQLite query plan lines of the FTS query. */
    fun plan(limit: Int): List<String> =
        database.rawQuery("EXPLAIN QUERY PLAN " + sql(limit), arrayOf("x", "x")).use { cursor ->
            val lines = ArrayList<String>()
            while (cursor.moveToNext()) lines.add(cursor.getString(PLAN_COLUMN))
            lines
        }

    private fun sql(limit: Int) = "SELECT v.book, v.chapter, v.verse, v.text FROM verse_fts " +
        "JOIN verse v ON v.rowid = verse_fts.docid " +
        "WHERE verse_fts MATCH ? AND v.version_code = ? " +
        "ORDER BY v.book, v.chapter, v.verse LIMIT $limit"

    private companion object {
        const val TEXT_COLUMN = 3
        const val PLAN_COLUMN = 3
    }
}
