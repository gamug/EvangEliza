package io.github.gamug.evangeliza.core.index

import io.github.gamug.evangeliza.core.bible.VerseId
import io.github.gamug.evangeliza.core.hash.Sha256
import io.github.gamug.evangeliza.core.search.QuantizedVector
import java.nio.ByteBuffer
import java.nio.ByteOrder

/** One row of an index: a verse and its quantized vector. */
class IndexRow(val verseId: VerseId, val vector: QuantizedVector)

/** Everything that goes into one index file. [rows] must be in canonical verse order. */
class IndexContent(
    val identity: IndexIdentity,
    val bibleVersion: String,
    val dimension: Int,
    val rows: List<IndexRow>
)

/** Writes a format-1 index (adr-019). The output is a pure function of the content, so builds are reproducible. */
object IndexWriter {
    /** Returns the file bytes. Throws [IllegalArgumentException] for content that no reader would accept. */
    fun encode(content: IndexContent): ByteArray {
        val layout = IndexLayout.of(content.rows.size, content.dimension)
        val ids = IntArray(layout.count) { VerseIdTable.pack(content.rows[it].verseId) }
        require(VerseIdTable.isCanonical(ids)) { "verse ids must be valid and strictly increasing" }
        val out = ByteArray(layout.fileSize.toInt())
        val body = ByteBuffer.wrap(out).order(ByteOrder.LITTLE_ENDIAN)
        for ((i, row) in content.rows.withIndex()) {
            require(row.vector.values.size == layout.dimension) {
                "row $i has ${row.vector.values.size} values"
            }
            require(row.vector.scale.isFinite() && row.vector.scale >= 0f) {
                "row $i has a bad scale"
            }
            body.putInt(layout.verseIdsOffset.toInt() + i * Int.SIZE_BYTES, ids[i])
            body.putFloat(layout.scalesOffset.toInt() + i * Float.SIZE_BYTES, row.vector.scale)
            row.vector.values.copyInto(out, layout.vectorsOffset.toInt() + i * layout.dimension)
        }
        val payloadHash = Sha256.digest(body.region(HEADER_SIZE, out.size))
        val header =
            IndexHeader(
                formatMinor = 0,
                identity = content.identity,
                bibleVersion = content.bibleVersion,
                dimension = layout.dimension,
                count = layout.count,
                payloadSha256 = Sha256.hex(payloadHash)
            )
        HeaderCodec.encode(header).copyInto(out)
        return out
    }
}
