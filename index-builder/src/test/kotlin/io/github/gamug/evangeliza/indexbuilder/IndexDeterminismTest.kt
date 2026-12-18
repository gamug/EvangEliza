package io.github.gamug.evangeliza.indexbuilder

import io.github.gamug.evangeliza.core.hash.Sha256
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

/**
 * Hermetic determinism check (adr-019, RSK-004): the fake encoder is exact integer arithmetic, so the stored hash is
 * the same on every machine. The real-model variant is [RealModelDeterminismTest].
 */
class IndexDeterminismTest {
    private val storedHash =
        requireNotNull(
            IndexDeterminismTest::class.java.getResourceAsStream("/determinism/excerpt-fake.sha256")
        )
            .use { it.readBytes().toString(Charsets.UTF_8).trim() }

    private fun build(tokenizer: PassageTokenizer = FakeTokenizer()) =
        buildExcerpt(tokenizer, FakeEncoderSession())

    @Test
    fun twoBuildsAreByteIdentical() {
        assertArrayEquals(build(), build())
    }

    @Test
    fun theBuildMatchesTheStoredHash() {
        assertEquals(storedHash, Sha256.hex(Sha256.digest(build())))
    }

    @Test
    fun aDifferentTokenizationChangesTheHash() {
        val other = PassageTokenizer { text -> FakeTokenizer().encode(text.uppercase()) }
        assertNotEquals(storedHash, Sha256.hex(Sha256.digest(build(other))))
    }
}
