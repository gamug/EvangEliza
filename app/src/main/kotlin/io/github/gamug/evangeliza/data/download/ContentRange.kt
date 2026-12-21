package io.github.gamug.evangeliza.data.download

private val PATTERN = Regex("""^bytes (\d+)-(\d+)/(\d+)$""")

/** Data layer: a `Content-Range: bytes start-end/total` header of a 206 answer. */
internal data class ContentRange(val start: Long, val endInclusive: Long, val total: Long) {
    companion object {
        /** Null for a missing or malformed header, including the `*` forms. */
        fun parse(header: String?): ContentRange? {
            val groups = header?.let { PATTERN.matchEntire(it.trim()) }?.groupValues ?: return null
            val numbers = groups.drop(1).map { it.toLongOrNull() }
            return if (numbers.any { it == null }) {
                null
            } else {
                ContentRange(numbers[0] ?: 0, numbers[1] ?: 0, numbers[2] ?: 0)
            }
        }
    }
}
