package io.github.gamug.evangeliza.data.db

import android.database.sqlite.SQLiteConstraintException
import android.database.sqlite.SQLiteException
import android.database.sqlite.SQLiteFullException
import io.github.gamug.evangeliza.domain.DomainException
import io.github.gamug.evangeliza.domain.ErrorCode
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withTimeout

private const val QUERY_TIMEOUT_MILLIS = 5_000L

/** Runs a database query with a time limit; failures leave as [DomainException]. */
internal suspend fun <T> limitedQuery(block: suspend () -> T): T = try {
    mappedSqlite { withTimeout(QUERY_TIMEOUT_MILLIS) { block() } }
} catch (e: TimeoutCancellationException) {
    throw DomainException(ErrorCode.TIMEOUT, "database query timed out", e)
}

/** Runs database work; SQLite failures leave as [DomainException]. */
internal suspend fun <T> mappedSqlite(block: suspend () -> T): T = try {
    block()
} catch (e: SQLiteException) {
    val code = when (e) {
        is SQLiteFullException -> ErrorCode.STORAGE_FULL
        is SQLiteConstraintException -> ErrorCode.DATA_DAMAGED
        else -> ErrorCode.STORAGE
    }
    throw DomainException(code, "database operation failed", e)
}
