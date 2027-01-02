package io.github.gamug.evangeliza.data.graph

import android.database.sqlite.SQLiteDatabase
import java.io.File

/**
 * Builds a small invented `graph.sqlite` of schema 1.0 inside `<root>/<release>/`, so that a test can break one
 * thing at a time. The words are invented; no Bible text is here. The tables are those of adr-026.
 */
internal class InventedGraphFile(private val root: File, private val folder: String = RELEASE) {
    var meta: MutableMap<String, String> = validMeta()
    var missingTables: Set<String> = emptySet()
    var extraSql: List<String> = emptyList()

    /** Writes the file and returns it. */
    fun write(): File {
        val directory = File(root, folder).apply { mkdirs() }
        val file = File(directory, "graph.sqlite")
        val db = SQLiteDatabase.openOrCreateDatabase(file, null)
        try {
            TABLES.filterKeys { it !in missingTables }.values.forEach { db.execSQL(it) }
            if ("meta" !in missingTables) {
                meta.forEach { (key, value) ->
                    db.execSQL("INSERT INTO meta VALUES (?, ?)", arrayOf(key, value))
                }
            }
            extraSql.forEach { db.execSQL(it) }
        } finally {
            db.close()
        }
        return file
    }

    companion object {
        const val RELEASE = "release-one"

        fun validMeta(release: String = RELEASE): MutableMap<String, String> = mutableMapOf(
            "schema_version" to "1.0",
            "release" to release,
            "base_iri" to "https://example.org/invented/",
            "sqlite_version" to "3.0.0",
            "sources" to "invented"
        )

        val TABLES: Map<String, String> =
            linkedMapOf(
                "meta" to "CREATE TABLE meta (key TEXT NOT NULL PRIMARY KEY, value TEXT NOT NULL)",
                "source" to
                    "CREATE TABLE source (id INTEGER PRIMARY KEY, iri TEXT NOT NULL, " +
                    "label TEXT NOT NULL, licence TEXT NOT NULL, attribution TEXT NOT NULL, url TEXT)",
                "node" to
                    "CREATE TABLE node (id INTEGER PRIMARY KEY, kind TEXT NOT NULL, " +
                    "tail TEXT NOT NULL)",
                "passage" to
                    "CREATE TABLE passage (id INTEGER PRIMARY KEY, " +
                    "from_ordinal INTEGER NOT NULL, " +
                    "to_ordinal INTEGER NOT NULL)",
                "label" to
                    "CREATE TABLE label (node INTEGER NOT NULL, text TEXT NOT NULL, " +
                    "folded TEXT NOT NULL)",
                "claim" to
                    "CREATE TABLE claim (id INTEGER PRIMARY KEY, predicate INTEGER NOT NULL, " +
                    "subject INTEGER NOT NULL, object INTEGER NOT NULL, " +
                    "votes INTEGER, score REAL, " +
                    "source INTEGER NOT NULL)",
                "backing" to
                    "CREATE TABLE backing (claim INTEGER NOT NULL, passage INTEGER NOT NULL, " +
                    "PRIMARY KEY (claim, passage)) WITHOUT ROWID",
                "edge" to
                    "CREATE TABLE edge (subject INTEGER NOT NULL, predicate INTEGER NOT NULL, " +
                    "object INTEGER NOT NULL, PRIMARY KEY (subject, predicate, object)) " +
                    "WITHOUT ROWID",
                "name_match" to
                    "CREATE TABLE name_match (subject INTEGER NOT NULL, target INTEGER NOT NULL, " +
                    "method TEXT NOT NULL, ambiguous INTEGER NOT NULL, " +
                    "candidate_count INTEGER NOT NULL, source INTEGER NOT NULL)",
                "location" to
                    "CREATE TABLE location (node INTEGER PRIMARY KEY, latitude REAL NOT NULL, " +
                    "longitude REAL NOT NULL, confidence REAL, tipnr_tag TEXT, " +
                    "source INTEGER NOT NULL)",
                "place_match" to
                    "CREATE TABLE place_match (place INTEGER PRIMARY KEY, " +
                    "claims INTEGER NOT NULL, " +
                    "source INTEGER NOT NULL)",
                "place_match_location" to
                    "CREATE TABLE place_match_location (place INTEGER NOT NULL, " +
                    "location INTEGER NOT NULL, PRIMARY KEY (place, location)) WITHOUT ROWID",
                "describes" to
                    "CREATE TABLE describes (description INTEGER NOT NULL, " +
                    "node INTEGER NOT NULL, " +
                    "PRIMARY KEY (description, node)) WITHOUT ROWID"
            )
    }
}
