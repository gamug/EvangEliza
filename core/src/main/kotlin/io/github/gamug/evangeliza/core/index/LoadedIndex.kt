package io.github.gamug.evangeliza.core.index

import io.github.gamug.evangeliza.core.bible.VerseId
import io.github.gamug.evangeliza.core.search.Int8Vectors
import io.github.gamug.evangeliza.core.search.SearchHit

/** An index that passed every check: its header, its verse list and its vectors (row i is verse i). */
class LoadedIndex(
    val header: IndexHeader,
    private val packedIds: IntArray,
    val vectors: Int8Vectors
) {
    init {
        require(packedIds.size == vectors.count) { "verse list and vectors differ in length" }
    }

    val count: Int get() = packedIds.size

    /** The verse of vector [row]. */
    fun verseIdOf(row: Int): VerseId =
        requireNotNull(VerseIdTable.unpack(packedIds[row])) { "row $row holds an invalid verse id" }

    /** The verse of a search hit (a hit's index is a row index). */
    fun verseIdOf(hit: SearchHit): VerseId = verseIdOf(hit.index)
}
