package io.github.gamug.evangeliza.testing

import androidx.room.useWriterConnection
import io.github.gamug.evangeliza.data.db.EvangelizaDatabase

/**
 * Test helper: forbids the database to grow, so that a large write fails with a full storage. The
 * limit is set on the writer connection, the one that writes.
 */
suspend fun EvangelizaDatabase.capAtCurrentSize() {
    useWriterConnection { connection ->
        val pages = connection.usePrepared("PRAGMA page_count") {
            it.step()
            it.getLong(0)
        }
        connection.usePrepared("PRAGMA max_page_count = $pages") { it.step() }
    }
}
