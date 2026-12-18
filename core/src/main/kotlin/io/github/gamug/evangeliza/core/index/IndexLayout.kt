package io.github.gamug.evangeliza.core.index

/** Size of the header, which always starts the file. */
const val HEADER_SIZE = 4096

/** The vector block starts at a multiple of this, so it maps on 4 KB and 16 KB page devices. */
const val VECTOR_ALIGNMENT = 16384L

/** Smallest and largest vector count and dimension that format 1 accepts. */
const val MIN_COUNT = 1
const val MAX_COUNT = 100_000
const val MIN_DIMENSION = 1
const val MAX_DIMENSION = 4096

private const val INT_BYTES = 4L

/** Where each block sits in a format-1 file of [count] vectors of [dimension] values. Offsets are file-relative. */
class IndexLayout private constructor(val count: Int, val dimension: Int) {
    val verseIdsOffset: Long = HEADER_SIZE.toLong()
    val scalesOffset: Long = verseIdsOffset + INT_BYTES * count
    val vectorsOffset: Long = alignUp(scalesOffset + INT_BYTES * count)
    val fileSize: Long = vectorsOffset + count.toLong() * dimension

    companion object {
        fun isValid(count: Long, dimension: Long): Boolean =
            count in MIN_COUNT..MAX_COUNT && dimension in MIN_DIMENSION..MAX_DIMENSION

        /** Throws [IllegalArgumentException] when [count] or [dimension] is outside the format limits. */
        fun of(count: Int, dimension: Int): IndexLayout {
            require(isValid(count.toLong(), dimension.toLong())) {
                "count $count or dimension $dimension out of range"
            }
            return IndexLayout(count, dimension)
        }

        private fun alignUp(value: Long): Long =
            (value + VECTOR_ALIGNMENT - 1) / VECTOR_ALIGNMENT * VECTOR_ALIGNMENT
    }
}
