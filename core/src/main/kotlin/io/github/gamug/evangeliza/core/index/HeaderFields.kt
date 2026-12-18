package io.github.gamug.evangeliza.core.index

import java.nio.ByteBuffer
import java.nio.charset.CharacterCodingException
import java.nio.charset.CodingErrorAction

/** Field offsets and sizes of the header (adr-019). */
internal object HeaderFields {
    val MAGIC: ByteArray = "EVZIDX\r\n".toByteArray(Charsets.US_ASCII)
    const val FORMAT_MAJOR = 1
    const val QUANTIZATION_INT8 = 1
    const val VERSE_ID_PACKED = 1

    const val MAJOR = 8
    const val MINOR = 10
    const val HEADER_SIZE_AT = 12
    const val FLAGS = 16
    const val DIMENSION = 20
    const val COUNT = 24
    const val QUANTIZATION = 28
    const val PREPROCESSING = 30
    const val NORMALIZATION = 32
    const val VERSE_ID_ENCODING = 34
    const val VERSE_IDS_OFFSET = 40
    const val SCALES_OFFSET = 48
    const val VECTORS_OFFSET = 56
    const val FILE_SIZE = 64
    const val PAYLOAD_SHA256 = 72
    const val MODEL_SHA256 = 104
    const val MODEL_ID = 136
    const val MODEL_ID_SIZE = 128
    const val BIBLE_VERSION = 264
    const val PREFIX_SIZE = 32
    const val PASSAGE_PREFIX = 296
    const val QUERY_PREFIX = 328

    private const val USHORT_MASK = 0xFFFF
    private const val UINT_MASK = 0xFFFFFFFFL

    fun ushort(buf: ByteBuffer, at: Int): Int = buf.getShort(at).toInt() and USHORT_MASK

    fun uint(buf: ByteBuffer, at: Int): Long = buf.getInt(at).toLong() and UINT_MASK

    /** Decodes a zero-padded UTF-8 field. Returns null when bytes follow the first zero or the bytes are not UTF-8. */
    fun string(buf: ByteBuffer, at: Int, size: Int): String? {
        val bytes = ByteArray(size) { buf.get(at + it) }
        val end = bytes.indexOf(0).let { if (it < 0) size else it }
        if (bytes.drop(end).any { it != 0.toByte() }) return null
        val decoder =
            Charsets.UTF_8.newDecoder()
                .onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT)
        return try {
            decoder.decode(ByteBuffer.wrap(bytes, 0, end)).toString()
        } catch (_: CharacterCodingException) {
            null
        }
    }

    /** Writes [value] as UTF-8 at [at], zero-padded to [size]. */
    fun putString(buf: ByteBuffer, at: Int, size: Int, value: String) {
        val bytes = value.toByteArray(Charsets.UTF_8)
        require(
            bytes.size <= size && bytes.none {
                it == 0.toByte()
            }
        ) { "string does not fit its field: $value" }
        for (i in bytes.indices) buf.put(at + i, bytes[i])
    }
}
