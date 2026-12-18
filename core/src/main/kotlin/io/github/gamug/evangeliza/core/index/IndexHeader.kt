package io.github.gamug.evangeliza.core.index

/** The decoded 4096-byte header of a format-1 index file (adr-019). */
data class IndexHeader(
    val formatMinor: Int,
    val identity: IndexIdentity,
    val bibleVersion: String,
    val dimension: Int,
    val count: Int,
    /** Lower-case hex SHA-256 of the payload, bytes [4096, file size). */
    val payloadSha256: String
) {
    val layout: IndexLayout get() = IndexLayout.of(count, dimension)
}
