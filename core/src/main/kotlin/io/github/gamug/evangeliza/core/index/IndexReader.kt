package io.github.gamug.evangeliza.core.index

import io.github.gamug.evangeliza.core.hash.Sha256
import io.github.gamug.evangeliza.core.search.BufferInt8Vectors
import java.nio.ByteBuffer
import java.nio.ByteOrder

/** Reads and checks a format-1 index (adr-019). It never moves the caller's buffer position or limit. */
object IndexReader {
    /**
     * Decodes and structurally checks the header of the file that starts at [file]'s position. The reasons come in
     * the order TRUNCATED (under 4096 bytes), BAD_MAGIC, UNSUPPORTED_VERSION, BAD_HEADER. The file-size checks are
     * in [read].
     */
    fun readHeader(file: ByteBuffer): IndexHeader {
        val base = file.slice().order(ByteOrder.LITTLE_ENDIAN)
        if (base.remaining() <
            HEADER_SIZE
        ) {
            reject(IndexRejection.TRUNCATED, "only ${base.remaining()} bytes")
        }
        return HeaderCodec.decode(base)
    }

    /**
     * Reads the index that starts at [file]'s position and checks it against [expected]. With [verifyPayload] the
     * payload SHA-256 is checked too, which reads the whole file. Throws [IndexRejectedException] with one reason.
     */
    fun read(file: ByteBuffer, expected: IndexExpectation, verifyPayload: Boolean): LoadedIndex {
        val base = file.slice().order(ByteOrder.LITTLE_ENDIAN)
        val header = readHeader(base)
        val layout = header.layout
        checkSize(base.remaining().toLong(), layout.fileSize)
        val size = layout.fileSize.toInt()
        if (verifyPayload) checkPayload(base.region(HEADER_SIZE, size), header)
        checkIdentity(header, expected)
        val ids =
            IntArray(header.count) {
                base.getInt(layout.verseIdsOffset.toInt() + it * Int.SIZE_BYTES)
            }
        if (!VerseIdTable.isCanonical(
                ids
            )
        ) {
            reject(IndexRejection.BAD_VERSE_IDS, "invalid or unordered verse ids")
        }
        val scales =
            FloatArray(header.count) {
                base.getFloat(layout.scalesOffset.toInt() + it * Float.SIZE_BYTES)
            }
        if (!scales.all {
                it.isFinite() && it >= 0f
            }
        ) {
            reject(IndexRejection.BAD_SCALES, "scale not finite or negative")
        }
        val vectors = base.region(layout.vectorsOffset.toInt(), size).asReadOnlyBuffer()
        return LoadedIndex(header, ids, BufferInt8Vectors(vectors, scales, header.dimension))
    }

    private fun checkSize(available: Long, fileSize: Long) {
        if (available <
            fileSize
        ) {
            reject(IndexRejection.TRUNCATED, "$available bytes, file size $fileSize")
        }
        if (available >
            fileSize
        ) {
            reject(
                IndexRejection.SIZE_MISMATCH,
                "${available - fileSize} bytes after the file size"
            )
        }
    }

    private fun checkPayload(payload: ByteBuffer, header: IndexHeader) {
        if (Sha256.hex(Sha256.digest(payload)) != header.payloadSha256) {
            reject(IndexRejection.PAYLOAD_HASH_MISMATCH, "payload SHA-256 differs")
        }
    }

    private fun checkIdentity(header: IndexHeader, expected: IndexExpectation) {
        val got = header.identity
        val want = expected.identity
        if (got.modelId != want.modelId || got.modelSha256 != want.modelSha256) {
            reject(IndexRejection.MODEL_MISMATCH, "model identity differs")
        }
        if (got.copy(modelId = want.modelId, modelSha256 = want.modelSha256) != want) {
            reject(IndexRejection.PREPROCESSING_MISMATCH, "preprocessing differs")
        }
        if (header.dimension != expected.dimension) {
            reject(
                IndexRejection.DIMENSION_MISMATCH,
                "dimension ${header.dimension}, expected ${expected.dimension}"
            )
        }
        if (header.bibleVersion != expected.bibleVersion) {
            reject(
                IndexRejection.BIBLE_VERSION_MISMATCH,
                "version ${header.bibleVersion}, expected ${expected.bibleVersion}"
            )
        }
    }
}
