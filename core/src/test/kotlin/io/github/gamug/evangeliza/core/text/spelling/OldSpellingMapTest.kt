package io.github.gamug.evangeliza.core.text.spelling

import io.github.gamug.evangeliza.core.text.TextNormalizer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

private const val MINIMUM_REVIEWED_ENTRIES = 100

class OldSpellingMapTest {
    @Test
    fun theResourceLoadsAndPassesTheInvariants() {
        val path = "/io/github/gamug/evangeliza/core/text/spelling/old-spelling-map.tsv"
        val stream = checkNotNull(OldSpellingMap::class.java.getResourceAsStream(path))
        val text = stream.use { it.readBytes().toString(Charsets.UTF_8) }

        assertEquals(OldSpellingMapParser.parse(text), OldSpellingMap.entries)
    }

    @Test
    fun anUnknownWordComesBackUnchanged() {
        assertEquals("qqzzxx", OldSpellingMap.modernFormOf("qqzzxx"))
    }

    @Test
    fun theMapIsIdempotentOnItsKeysAndValues() {
        for ((key, value) in OldSpellingMap.entries) {
            for (word in listOf(key, value)) {
                val once = OldSpellingMap.modernFormOf(TextNormalizer.normalize(word))
                assertEquals(once, OldSpellingMap.modernFormOf(once))
            }
        }
    }

    @Test
    fun theReviewedMapIsNotEmpty() {
        assertTrue(OldSpellingMap.entries.size > MINIMUM_REVIEWED_ENTRIES)
    }
}
