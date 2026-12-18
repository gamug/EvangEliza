package io.github.gamug.evangeliza.core.index

import java.nio.ByteBuffer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class IndexRejectionTest {
    private val good = IndexFixtures.bytes()

    private fun reasonOf(
        bytes: ByteArray,
        verify: Boolean = true,
        expected: IndexExpectation = IndexFixtures.expectation
    ) = assertThrows(IndexRejectedException::class.java) {
        IndexReader.read(ByteBuffer.wrap(bytes), expected, verify)
    }.reason

    private fun reasonOf(edit: ByteBuffer.() -> Unit, verify: Boolean = true) =
        reasonOf(IndexFixtures.mutate(good, edit), verify)

    private fun expectedWith(
        identity: IndexIdentity = IndexFixtures.identity,
        dimension: Int = 4,
        version: String = "rvg_2004"
    ) = IndexExpectation(identity, dimension, version)

    @Test
    fun theGoodFileIsAccepted() {
        IndexReader.read(ByteBuffer.wrap(good), IndexFixtures.expectation, verifyPayload = true)
    }

    @Test
    fun truncated() {
        assertEquals(IndexRejection.TRUNCATED, reasonOf(ByteArray(0)))
        assertEquals(IndexRejection.TRUNCATED, reasonOf(good.copyOf(4095)))
        assertEquals(IndexRejection.TRUNCATED, reasonOf(good.copyOf(good.size - 1)))
        assertEquals(IndexRejection.TRUNCATED, reasonOf(good.copyOf(4096)))
        assertEquals(
            IndexRejection.TRUNCATED,
            assertThrows(IndexRejectedException::class.java) {
                IndexReader.readHeader(ByteBuffer.wrap(good, 0, 100))
            }.reason
        )
    }

    @Test
    fun badMagic() {
        assertEquals(IndexRejection.BAD_MAGIC, reasonOf({ put(0, 0x46) }))
        assertEquals(
            IndexRejection.BAD_MAGIC,
            reasonOf({
                put(7, 0x0A.toByte())
                put(6, 0x20)
            })
        )
        // A text-mode transfer turns CR LF into LF, so a damaged magic must be caught.
        assertEquals(
            IndexRejection.BAD_MAGIC,
            reasonOf({
                put(6, 0x0A)
                put(7, 0x58)
            })
        )
    }

    @Test
    fun unsupportedVersion() {
        assertEquals(IndexRejection.UNSUPPORTED_VERSION, reasonOf({ putShort(8, 2) }))
        assertEquals(IndexRejection.UNSUPPORTED_VERSION, reasonOf({ putShort(8, 0) }))
    }

    @Test
    fun badHeaderFixedFields() {
        assertEquals(IndexRejection.BAD_HEADER, reasonOf({ putInt(12, 8192) }))
        assertEquals(IndexRejection.BAD_HEADER, reasonOf({ putInt(16, 1) }))
        assertEquals(IndexRejection.BAD_HEADER, reasonOf({ putShort(28, 2) }))
        assertEquals(IndexRejection.BAD_HEADER, reasonOf({ putShort(34, 2) }))
    }

    @Test
    fun badHeaderRanges() {
        assertEquals(IndexRejection.BAD_HEADER, reasonOf({ putInt(24, 0) }))
        assertEquals(IndexRejection.BAD_HEADER, reasonOf({ putInt(24, 100_001) }))
        assertEquals(IndexRejection.BAD_HEADER, reasonOf({ putInt(24, -1) }))
        assertEquals(IndexRejection.BAD_HEADER, reasonOf({ putInt(20, 0) }))
        assertEquals(IndexRejection.BAD_HEADER, reasonOf({ putInt(20, 4097) }))
    }

    @Test
    fun badHeaderOffsetsAndFileSize() {
        for (at in listOf(40, 48, 56, 64)) {
            assertEquals(
                "offset $at",
                IndexRejection.BAD_HEADER,
                reasonOf({
                    putLong(
                        at,
                        getLong(at) + 1
                    )
                })
            )
        }
        assertEquals(IndexRejection.BAD_HEADER, reasonOf({ putLong(56, 4096) }))
    }

    @Test
    fun badHeaderStringFields() {
        // Bytes after the first zero, and invalid UTF-8, in each string field.
        for ((at, size) in listOf(136 to 128, 264 to 32, 296 to 32, 328 to 32)) {
            assertEquals(
                "after zero $at",
                IndexRejection.BAD_HEADER,
                reasonOf({
                    put(at + size - 1, 1)
                })
            )
            assertEquals(
                "utf-8 $at",
                IndexRejection.BAD_HEADER,
                reasonOf({
                    put(at, 0xFF.toByte())
                })
            )
        }
    }

    @Test
    fun sizeMismatch() {
        assertEquals(IndexRejection.SIZE_MISMATCH, reasonOf(good + byteArrayOf(0)))
        assertEquals(IndexRejection.SIZE_MISMATCH, reasonOf(good + ByteArray(5000)))
    }

    @Test
    fun payloadHashMismatch() {
        assertEquals(IndexRejection.PAYLOAD_HASH_MISMATCH, reasonOf({ put(4096, 5) }))
        assertEquals(IndexRejection.PAYLOAD_HASH_MISMATCH, reasonOf({ put(good.size - 1, 5) }))
        assertEquals(IndexRejection.PAYLOAD_HASH_MISMATCH, reasonOf({ put(5000, 5) }))
        assertEquals(IndexRejection.PAYLOAD_HASH_MISMATCH, reasonOf({ put(72, 0) }))
    }

    @Test
    fun modelMismatch() {
        val other = IndexFixtures.identity
        assertEquals(
            IndexRejection.MODEL_MISMATCH,
            reasonOf(good, true, expectedWith(other.copy(modelId = "other/model@1")))
        )
        assertEquals(
            IndexRejection.MODEL_MISMATCH,
            reasonOf(good, true, expectedWith(other.copy(modelSha256 = "0".repeat(64))))
        )
        assertEquals(IndexRejection.MODEL_MISMATCH, reasonOf({ put(104, 0) }, verify = false))
        assertEquals(IndexRejection.MODEL_MISMATCH, reasonOf({ put(140, 0x7A) }, verify = false))
    }

    @Test
    fun preprocessingMismatch() {
        val other = IndexFixtures.identity
        assertEquals(IndexRejection.PREPROCESSING_MISMATCH, reasonOf({ putShort(30, 2) }))
        assertEquals(IndexRejection.PREPROCESSING_MISMATCH, reasonOf({ putShort(32, 1) }))
        assertEquals(
            IndexRejection.PREPROCESSING_MISMATCH,
            reasonOf(good, true, expectedWith(other.copy(passagePrefix = "p: ")))
        )
        assertEquals(
            IndexRejection.PREPROCESSING_MISMATCH,
            reasonOf(good, true, expectedWith(other.copy(queryPrefix = "q: ")))
        )
    }

    @Test
    fun dimensionMismatch() {
        assertEquals(
            IndexRejection.DIMENSION_MISMATCH,
            reasonOf(good, true, expectedWith(dimension = 8))
        )
    }

    @Test
    fun bibleVersionMismatch() {
        assertEquals(
            IndexRejection.BIBLE_VERSION_MISMATCH,
            reasonOf(good, true, expectedWith(version = "rv_1909"))
        )
    }

    @Test
    fun badVerseIds() {
        assertEquals(
            IndexRejection.BAD_VERSE_IDS,
            reasonOf({
                putInt(4096, 1001002)
            }, verify = false)
        )
        assertEquals(IndexRejection.BAD_VERSE_IDS, reasonOf({ putInt(4100, 0) }, verify = false))
        assertEquals(
            IndexRejection.BAD_VERSE_IDS,
            reasonOf({
                putInt(4104, 67001001)
            }, verify = false)
        )
        assertEquals(IndexRejection.BAD_VERSE_IDS, reasonOf({ putInt(4096, -5) }, verify = false))
    }

    @Test
    fun badScales() {
        assertEquals(
            IndexRejection.BAD_SCALES,
            reasonOf({
                putFloat(4108, Float.NaN)
            }, verify = false)
        )
        assertEquals(
            IndexRejection.BAD_SCALES,
            reasonOf({
                putFloat(4112, Float.POSITIVE_INFINITY)
            }, verify = false)
        )
        assertEquals(IndexRejection.BAD_SCALES, reasonOf({ putFloat(4116, -0.5f) }, verify = false))
    }

    @Test
    fun reasonsComeInTheDocumentedOrder() {
        // Magic before version before header structure.
        assertEquals(
            IndexRejection.BAD_MAGIC,
            reasonOf({
                put(0, 0)
                putShort(8, 2)
                putInt(16, 1)
            })
        )
        assertEquals(
            IndexRejection.UNSUPPORTED_VERSION,
            reasonOf({
                putShort(8, 2)
                putInt(16, 1)
            })
        )
        // Structure before size, size before payload hash, payload hash before identity, identity before ids.
        assertEquals(
            IndexRejection.BAD_HEADER,
            reasonOf(
                IndexFixtures.mutate(good) {
                    putInt(16, 1)
                } + byteArrayOf(0)
            )
        )
        assertEquals(
            IndexRejection.SIZE_MISMATCH,
            reasonOf(
                IndexFixtures.mutate(good) {
                    put(4096, 9)
                } + byteArrayOf(0)
            )
        )
        val wrongModel = expectedWith(version = "rv_1909", dimension = 8)
        assertEquals(
            IndexRejection.PAYLOAD_HASH_MISMATCH,
            reasonOf(
                IndexFixtures.mutate(good) {
                    put(4096, 9)
                },
                true,
                wrongModel
            )
        )
        // Identity before verse ids and scales: a bad id table is only reported when the identity matches.
        val brokenIds = IndexFixtures.mutate(good) { putInt(4096, 1001002) }
        assertEquals(
            IndexRejection.BIBLE_VERSION_MISMATCH,
            reasonOf(brokenIds, false, expectedWith(version = "rv_1909"))
        )
        val brokenBoth = IndexFixtures.mutate(good) {
            putInt(4096, 1001002)
            putFloat(4108, Float.NaN)
        }
        assertEquals(IndexRejection.BAD_VERSE_IDS, reasonOf(brokenBoth, false))
    }

    @Test
    fun exceptionCarriesReasonAndDetail() {
        val error =
            assertThrows(IndexRejectedException::class.java) {
                reject(IndexRejection.BAD_SCALES, "detail text")
            }
        assertEquals(IndexRejection.BAD_SCALES, error.reason)
        assertEquals("detail text", error.detail)
        assertEquals(true, error.message!!.contains("BAD_SCALES"))
    }
}
