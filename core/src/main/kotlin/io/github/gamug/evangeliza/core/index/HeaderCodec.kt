package io.github.gamug.evangeliza.core.index

import io.github.gamug.evangeliza.core.hash.Sha256
import java.nio.ByteBuffer
import java.nio.ByteOrder

private const val USHORT_MAX = 0xFFFF

/** Encodes and structurally decodes the 4096-byte header (adr-019). Identity checks are the reader's job. */
internal object HeaderCodec {
    /** The header bytes for [header], minor version as given. Throws [IllegalArgumentException] on bad input. */
    fun encode(header: IndexHeader): ByteArray {
        val layout = header.layout
        val id = header.identity
        require(header.formatMinor in 0..USHORT_MAX) { "minor version out of range" }
        require(
            id.preprocessingVersion in 0..USHORT_MAX && id.normalizationVersion in 0..USHORT_MAX
        ) {
            "version out of range"
        }
        val buf = ByteBuffer.allocate(HEADER_SIZE).order(ByteOrder.LITTLE_ENDIAN)
        for (i in HeaderFields.MAGIC.indices) buf.put(i, HeaderFields.MAGIC[i])
        buf.putShort(HeaderFields.MAJOR, HeaderFields.FORMAT_MAJOR.toShort())
        buf.putShort(HeaderFields.MINOR, header.formatMinor.toShort())
        buf.putInt(HeaderFields.HEADER_SIZE_AT, HEADER_SIZE)
        buf.putInt(HeaderFields.DIMENSION, header.dimension)
        buf.putInt(HeaderFields.COUNT, header.count)
        buf.putShort(HeaderFields.QUANTIZATION, HeaderFields.QUANTIZATION_INT8.toShort())
        buf.putShort(HeaderFields.PREPROCESSING, id.preprocessingVersion.toShort())
        buf.putShort(HeaderFields.NORMALIZATION, id.normalizationVersion.toShort())
        buf.putShort(HeaderFields.VERSE_ID_ENCODING, HeaderFields.VERSE_ID_PACKED.toShort())
        buf.putLong(HeaderFields.VERSE_IDS_OFFSET, layout.verseIdsOffset)
        buf.putLong(HeaderFields.SCALES_OFFSET, layout.scalesOffset)
        buf.putLong(HeaderFields.VECTORS_OFFSET, layout.vectorsOffset)
        buf.putLong(HeaderFields.FILE_SIZE, layout.fileSize)
        putBytes(buf, HeaderFields.PAYLOAD_SHA256, Sha256.fromHex(header.payloadSha256))
        putBytes(buf, HeaderFields.MODEL_SHA256, Sha256.fromHex(id.modelSha256))
        HeaderFields.putString(buf, HeaderFields.MODEL_ID, HeaderFields.MODEL_ID_SIZE, id.modelId)
        HeaderFields.putString(
            buf,
            HeaderFields.BIBLE_VERSION,
            HeaderFields.PREFIX_SIZE,
            header.bibleVersion
        )
        HeaderFields.putString(
            buf,
            HeaderFields.PASSAGE_PREFIX,
            HeaderFields.PREFIX_SIZE,
            id.passagePrefix
        )
        HeaderFields.putString(
            buf,
            HeaderFields.QUERY_PREFIX,
            HeaderFields.PREFIX_SIZE,
            id.queryPrefix
        )
        return buf.array()
    }

    /**
     * Decodes a header from [buf], a little-endian view whose index 0 is the file start with at least 4096 bytes
     * remaining. Raises BAD_MAGIC, UNSUPPORTED_VERSION or BAD_HEADER, in that order. Never moves the position.
     */
    fun decode(buf: ByteBuffer): IndexHeader {
        for (i in HeaderFields.MAGIC.indices) {
            if (buf.get(i) !=
                HeaderFields.MAGIC[i]
            ) {
                reject(IndexRejection.BAD_MAGIC, "magic bytes differ")
            }
        }
        val major = HeaderFields.ushort(buf, HeaderFields.MAJOR)
        if (major !=
            HeaderFields.FORMAT_MAJOR
        ) {
            reject(IndexRejection.UNSUPPORTED_VERSION, "format major $major")
        }
        return decodeFields(buf)
    }

    private fun decodeFields(buf: ByteBuffer): IndexHeader {
        checkFixedFields(buf)
        val dimension = HeaderFields.uint(buf, HeaderFields.DIMENSION)
        val count = HeaderFields.uint(buf, HeaderFields.COUNT)
        if (!IndexLayout.isValid(count, dimension)) {
            badHeader("count $count or dimension $dimension out of range")
        }
        val layout = IndexLayout.of(count.toInt(), dimension.toInt())
        checkOffsets(buf, layout)
        val identity =
            IndexIdentity(
                modelId = text(buf, HeaderFields.MODEL_ID, HeaderFields.MODEL_ID_SIZE),
                modelSha256 = Sha256.hex(bytes(buf, HeaderFields.MODEL_SHA256)),
                preprocessingVersion = HeaderFields.ushort(buf, HeaderFields.PREPROCESSING),
                normalizationVersion = HeaderFields.ushort(buf, HeaderFields.NORMALIZATION),
                passagePrefix = text(buf, HeaderFields.PASSAGE_PREFIX, HeaderFields.PREFIX_SIZE),
                queryPrefix = text(buf, HeaderFields.QUERY_PREFIX, HeaderFields.PREFIX_SIZE)
            )
        return IndexHeader(
            formatMinor = HeaderFields.ushort(buf, HeaderFields.MINOR),
            identity = identity,
            bibleVersion = text(buf, HeaderFields.BIBLE_VERSION, HeaderFields.PREFIX_SIZE),
            dimension = layout.dimension,
            count = layout.count,
            payloadSha256 = Sha256.hex(bytes(buf, HeaderFields.PAYLOAD_SHA256))
        )
    }

    private fun checkFixedFields(buf: ByteBuffer) {
        if (HeaderFields.uint(buf, HeaderFields.HEADER_SIZE_AT) !=
            HEADER_SIZE.toLong()
        ) {
            badHeader("header size")
        }
        if (HeaderFields.uint(buf, HeaderFields.FLAGS) != 0L) badHeader("flags not zero")
        if (HeaderFields.ushort(buf, HeaderFields.QUANTIZATION) != HeaderFields.QUANTIZATION_INT8) {
            badHeader("unknown quantization")
        }
        if (HeaderFields.ushort(buf, HeaderFields.VERSE_ID_ENCODING) !=
            HeaderFields.VERSE_ID_PACKED
        ) {
            badHeader("unknown verse-id encoding")
        }
    }

    private fun checkOffsets(buf: ByteBuffer, layout: IndexLayout) {
        if (buf.getLong(HeaderFields.VERSE_IDS_OFFSET) !=
            layout.verseIdsOffset
        ) {
            badHeader("verse-id table offset")
        }
        if (buf.getLong(HeaderFields.SCALES_OFFSET) !=
            layout.scalesOffset
        ) {
            badHeader("scales offset")
        }
        if (buf.getLong(HeaderFields.VECTORS_OFFSET) !=
            layout.vectorsOffset
        ) {
            badHeader("vectors offset")
        }
        if (buf.getLong(HeaderFields.FILE_SIZE) != layout.fileSize) badHeader("file size")
    }

    private fun text(buf: ByteBuffer, at: Int, size: Int): String =
        HeaderFields.string(buf, at, size) ?: badHeader("malformed string field at $at")

    private fun bytes(buf: ByteBuffer, at: Int): ByteArray = ByteArray(Sha256.SIZE_BYTES) {
        buf.get(at + it)
    }

    private fun putBytes(buf: ByteBuffer, at: Int, value: ByteArray) {
        for (i in value.indices) buf.put(at + i, value[i])
    }

    private fun badHeader(detail: String): Nothing = reject(IndexRejection.BAD_HEADER, detail)
}
