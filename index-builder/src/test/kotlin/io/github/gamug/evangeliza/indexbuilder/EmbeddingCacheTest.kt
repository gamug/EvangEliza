package io.github.gamug.evangeliza.indexbuilder

import java.io.File
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class EmbeddingCacheTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val key = EmbeddingKey(PassageFormat.RAW, "rv_1858", "aa", "bb")
    private val passages = EmbeddedPassages(2, 3, floatArrayOf(1f, 2f, 3f, -4f, 5.5f, 0f))

    private fun cache() = EmbeddingCache(File(folder.root, "cache"))

    private fun dataFile() = File(folder.root, "cache/raw/rv_1858.f32")

    @Test
    fun roundTrips() {
        val cache = cache()
        cache.store(key, passages)
        val loaded = requireNotNull(cache.load(key))
        assertEquals(2, loaded.count)
        assertEquals(3, loaded.dimension)
        assertArrayEquals(passages.values, loaded.values, 0f)
        assertArrayEquals(floatArrayOf(-4f, 5.5f, 0f), loaded.row(1), 0f)
    }

    @Test
    fun missingFilesGiveNull() {
        assertNull(cache().load(key))
    }

    @Test
    fun aDifferentKeyGivesNull() {
        val cache = cache()
        cache.store(key, passages)
        assertNull(cache.load(key.copy(csvSha256 = "cc")))
        assertNull(cache.load(key.copy(modelSha256 = "cc")))
        assertNull(cache.load(key.copy(passage = PassageFormat.NORMALIZED)))
        assertNotNull(cache.load(key))
    }

    @Test
    fun aBadMagicGivesNull() {
        val cache = cache()
        cache.store(key, passages)
        val bytes = dataFile().readBytes()
        bytes[0] = 'X'.code.toByte()
        dataFile().writeBytes(bytes)
        assertNull(cache.load(key))
    }

    @Test
    fun aTruncatedFileGivesNull() {
        val cache = cache()
        cache.store(key, passages)
        dataFile().writeBytes(dataFile().readBytes().copyOf(dataFile().length().toInt() - 1))
        assertNull(cache.load(key))
        dataFile().writeBytes(ByteArray(3))
        assertNull(cache.load(key))
    }

    @Test
    fun aZeroCountGivesNull() {
        val cache = cache()
        cache.store(key, passages)
        val bytes = dataFile().readBytes().copyOf(16)
        bytes[8] = 0
        dataFile().writeBytes(bytes)
        assertNull(cache.load(key))
    }

    @Test
    fun dataWithoutAKeyGivesNull() {
        val cache = cache()
        cache.store(key, passages)
        File(folder.root, "cache/raw/rv_1858.key").delete()
        assertNull(cache.load(key))
    }

    @Test
    fun storingTwiceOverwrites() {
        val cache = cache()
        cache.store(key, passages)
        val other = EmbeddedPassages(1, 2, floatArrayOf(7f, 8f))
        cache.store(key, other)
        val loaded = requireNotNull(cache.load(key))
        assertEquals(1, loaded.count)
        assertArrayEquals(other.values, loaded.values, 0f)
    }

    @Test
    fun theKeyTextNamesEveryPart() {
        assertEquals(
            "cache=1\npassage=raw\nversion=rv_1858\ncsvSha256=aa\nmodelSha256=bb\ndimension=768\n",
            key.text()
        )
    }

    @Test
    fun aSizeMismatchIsRejected() {
        assertThrows(IllegalArgumentException::class.java) {
            EmbeddedPassages(2, 3, FloatArray(5))
        }
        assertThrows(IllegalArgumentException::class.java) { EmbeddedPassages(0, 3, FloatArray(0)) }
        assertThrows(IllegalArgumentException::class.java) { EmbeddedPassages(1, 0, FloatArray(0)) }
    }
}
