package io.github.gamug.evangeliza.data.graph

import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import io.github.gamug.evangeliza.domain.graph.GraphPredicate

/**
 * The read-only database and the few ways that the queries of the store read it. Every value is a bound
 * parameter; no SQL is built from a value. Platform SQLite binds parameters as text, and SQLite converts the
 * text of an integer column back to an integer before it compares (column affinity), so ids, ordinals and
 * limits are passed as their digits.
 */
internal class GraphQuery(private val db: SQLiteDatabase) {
    /** The rows of the query, read by [read]. */
    fun <T> list(sql: String, args: List<Any> = emptyList(), read: (Row) -> T): List<T> =
        db.rawQuery(sql, args.map { it.toString() }.toTypedArray()).use { cursor ->
            buildList { while (cursor.moveToNext()) add(read(Row(cursor))) }
        }

    fun close() = db.close()
}

/** The SQL marks for [count] bound values: `?,?,?`. */
internal fun marks(count: Int): String = List(count) { "?" }.joinToString(",")

/** The codes of the predicates, each once, in ascending order. */
internal fun codes(predicates: Collection<GraphPredicate>): List<Int> =
    predicates.map { it.code }.distinct().sorted()

/** The predicate with this code; a code outside schema 1.0 cannot be in a file that passed the open checks. */
internal fun predicateOf(code: Int): GraphPredicate =
    checkNotNull(GraphPredicate.fromCode(code)) { "predicate code $code" }

/** The limit as P clamps it: at least 1 and at most [maximum]. */
internal fun clamped(limit: Int, maximum: Int): Int = limit.coerceIn(1, maximum)

/** The columns of the current row, read in order from the first one. */
internal class Row(private val cursor: Cursor) {
    private var next = 0

    fun long(): Long = cursor.getLong(next++)

    fun int(): Int = cursor.getInt(next++)

    fun double(): Double = cursor.getDouble(next++)

    fun string(): String = cursor.getString(next++)

    fun intOrNull(): Int? = cursor.getInt(next).takeUnless { cursor.isNull(next++) }

    fun doubleOrNull(): Double? = cursor.getDouble(next).takeUnless { cursor.isNull(next++) }

    fun stringOrNull(): String? = cursor.getString(next).takeUnless { cursor.isNull(next++) }
}
