package io.github.gamug.evangeliza.data.graph

import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteException
import io.github.gamug.evangeliza.domain.graph.GraphClaimQueries
import io.github.gamug.evangeliza.domain.graph.GraphNodeQueries
import io.github.gamug.evangeliza.domain.graph.GraphPlaceQueries
import io.github.gamug.evangeliza.domain.graph.GraphRejectedException
import io.github.gamug.evangeliza.domain.graph.GraphRejection
import io.github.gamug.evangeliza.domain.graph.GraphStore
import java.io.File

/**
 * The graph of `Pensamiento profundo` in `graph.sqlite` (adr-026): the platform SQLite opened read-only, outside
 * Room. Queries never use the network and never write. Opening checks the file and rejects it with exactly one
 * [GraphRejection]; a file that passes is open until [close].
 */
class SqliteGraphStore private constructor(private val query: GraphQuery) :
    GraphStore,
    GraphClaimQueries by SqliteClaimQueries(query),
    GraphNodeQueries by SqliteNodeQueries(query),
    GraphPlaceQueries by SqlitePlaceQueries(query) {
    override fun close() = query.close()

    companion object {
        /**
         * Opens [file], which must be `<release>/graph.sqlite`: the name of its folder is the release that the
         * file must name in `meta`. Throws [GraphRejectedException] when the file cannot be used.
         */
        fun open(file: File): SqliteGraphStore = open(file, GraphFileCheck::check)

        /** As [open], with the checks given, so that a test can make them fail in any way. */
        internal fun open(file: File, check: (SQLiteDatabase, String) -> Unit): SqliteGraphStore {
            val db =
                try {
                    SQLiteDatabase.openDatabase(file.path, null, SQLiteDatabase.OPEN_READONLY)
                } catch (error: SQLiteException) {
                    throw GraphRejectedException(GraphRejection.CANNOT_OPEN, error)
                }
            var passed = false
            try {
                check(db, file.absoluteFile.parentFile?.name.orEmpty())
                passed = true
            } finally {
                if (!passed) db.close()
            }
            return SqliteGraphStore(GraphQuery(db))
        }
    }
}
