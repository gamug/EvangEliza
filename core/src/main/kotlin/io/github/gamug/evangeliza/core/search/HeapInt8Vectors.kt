package io.github.gamug.evangeliza.core.search

/** Int8 vectors held in one Java heap array. */
class HeapInt8Vectors(
    private val data: ByteArray,
    private val scales: FloatArray,
    override val dimension: Int
) : Int8Vectors {
    override val count: Int = scales.size

    init {
        checkScales(scales, dimension)
        require(data.size.toLong() == count.toLong() * dimension) {
            "data has ${data.size} bytes, expected $count x $dimension"
        }
    }

    override fun scale(index: Int): Float = scales[index]

    override fun dotAll(query: ByteArray, out: IntArray) {
        checkDotArguments(this, query, out)
        var offset = 0
        for (i in 0 until count) {
            out[i] = dot(data, offset, query)
            offset += dimension
        }
    }
}
