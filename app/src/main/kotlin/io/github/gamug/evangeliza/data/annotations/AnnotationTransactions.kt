package io.github.gamug.evangeliza.data.annotations

import androidx.room.immediateTransaction
import androidx.room.useWriterConnection
import io.github.gamug.evangeliza.data.db.EvangelizaDatabase
import io.github.gamug.evangeliza.data.db.limitedQuery
import io.github.gamug.evangeliza.domain.reading.ChapterRef

/** Runs [block] in one transaction: all of its writes are kept, or none. */
internal suspend fun <T> EvangelizaDatabase.writeAtomically(block: suspend () -> T): T =
    limitedQuery {
        useWriterConnection { connection -> connection.immediateTransaction { block() } }
    }

/**
 * The range of verse ids of a chapter, from (inclusive) and until (exclusive). '.' follows '-', so
 * chapter 1 never matches chapter 10.
 */
internal fun chapterBounds(ref: ChapterRef): Pair<String, String> {
    val chapter = "${ref.book}-${ref.chapter}"
    return "$chapter-" to "$chapter."
}
