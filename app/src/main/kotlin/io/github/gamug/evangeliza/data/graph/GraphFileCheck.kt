package io.github.gamug.evangeliza.data.graph

import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteException
import io.github.gamug.evangeliza.domain.graph.GraphRejectedException
import io.github.gamug.evangeliza.domain.graph.GraphRejection

/**
 * The checks that run when `graph.sqlite` is opened, in the order of adr-026, point 1. The first one that fails
 * decides the single reason. An SQLite error while the checks run is `CANNOT_OPEN`.
 */
internal object GraphFileCheck {
    private const val SUPPORTED_MAJOR = 1
    private val SCHEMA_VERSION = Regex("^(\\d{1,9})\\.(\\d{1,9})$")
    private val REQUIRED_KEYS = listOf("release", "base_iri", "sqlite_version", "sources")

    /** The tables of schema 1.0. */
    val TABLES =
        listOf(
            "meta", "node", "passage", "label", "claim", "backing", "edge", "name_match", "source",
            "location", "place_match", "place_match_location", "describes"
        )

    /** Throws [GraphRejectedException] when the database is not a graph that this app can use. */
    fun check(db: SQLiteDatabase, folderName: String) {
        try {
            verify(GraphQuery(db), folderName)
        } catch (error: SQLiteException) {
            throw GraphRejectedException(GraphRejection.CANNOT_OPEN, error)
        }
    }

    private fun verify(query: GraphQuery, folderName: String) {
        val tables = query.list("SELECT name FROM sqlite_master WHERE type = 'table'") {
            it.string()
        }.toSet()
        val meta =
            if ("meta" in tables) {
                query.list("SELECT key, value FROM meta") {
                    it.string() to it.string()
                }.toMap()
            } else {
                emptyMap()
            }
        if (!hasSupportedSchema(meta["schema_version"])) reject(GraphRejection.UNSUPPORTED_SCHEMA)
        if (REQUIRED_KEYS.any { meta[it].isNullOrEmpty() }) reject(GraphRejection.MISSING_META)
        if (meta["release"] != folderName) reject(GraphRejection.RELEASE_MISMATCH)
        if (!tables.containsAll(TABLES)) reject(GraphRejection.MISSING_TABLE)
    }

    private fun hasSupportedSchema(version: String?): Boolean = version != null &&
        SCHEMA_VERSION.matchEntire(version)?.groupValues?.get(1)?.toInt() == SUPPORTED_MAJOR

    private fun reject(reason: GraphRejection): Nothing = throw GraphRejectedException(reason)
}
