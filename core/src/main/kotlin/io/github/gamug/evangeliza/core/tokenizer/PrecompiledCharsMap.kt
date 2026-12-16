package io.github.gamug.evangeliza.core.tokenizer

import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.charset.CharacterCodingException
import java.nio.charset.CodingErrorAction
import java.util.Base64

private const val SIZE_FIELD_BYTES = 4
private const val UNIT_BYTES = 4

/**
 * The sentencepiece precompiled charsmap of the Precompiled normalizer: a double-array trie from
 * source strings to replacement strings. Build it with [fromBase64].
 */
internal class PrecompiledCharsMap private constructor(
    private val trie: DoubleArrayTrie,
    private val normalized: ByteArray
) {
    /**
     * Returns the replacement for [text], or null when no rule applies. The rule is the one of the
     * shortest key that is a prefix of [text]; an empty string means that the text is deleted.
     */
    fun transform(text: String): String? {
        val index = trie.firstPrefixValue(text.toByteArray(Charsets.UTF_8))
        if (index == NO_MATCH) return null
        if (index >=
            normalized.size
        ) {
            tokenizerFormatError("the charsmap points to byte $index of ${normalized.size}")
        }
        var end = index
        while (end < normalized.size && normalized[end] != 0.toByte()) end++
        return String(normalized, index, end - index, Charsets.UTF_8)
    }

    companion object {
        /** Parses the base64 text of `precompiled_charsmap`. Malformed data throws [TokenizerFormatException]. */
        fun fromBase64(encoded: String): PrecompiledCharsMap {
            val data =
                try {
                    Base64.getDecoder().decode(encoded)
                } catch (e: IllegalArgumentException) {
                    tokenizerFormatError("the charsmap is not valid base64", e)
                }
            if (data.size <
                SIZE_FIELD_BYTES
            ) {
                tokenizerFormatError("the charsmap has ${data.size} bytes, fewer than 4")
            }
            val buffer = ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN)
            val trieSize = buffer.getInt(0)
            val validSize =
                trieSize in UNIT_BYTES..(data.size - SIZE_FIELD_BYTES) && trieSize % UNIT_BYTES == 0
            if (!validSize) {
                tokenizerFormatError(
                    "the charsmap trie size $trieSize does not fit its ${data.size} bytes"
                )
            }
            val units =
                IntArray(trieSize / UNIT_BYTES) {
                    buffer.getInt(SIZE_FIELD_BYTES + it * UNIT_BYTES)
                }
            val blob = data.copyOfRange(SIZE_FIELD_BYTES + trieSize, data.size)
            requireUtf8(blob)
            return PrecompiledCharsMap(DoubleArrayTrie(units), blob)
        }

        private fun requireUtf8(blob: ByteArray) {
            val decoder =
                Charsets.UTF_8.newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
            try {
                decoder.decode(ByteBuffer.wrap(blob))
            } catch (e: CharacterCodingException) {
                tokenizerFormatError("the charsmap replacement data is not valid UTF-8", e)
            }
        }
    }
}
