package io.github.gamug.evangeliza.domain.search.semantic

import io.github.gamug.evangeliza.testing.TestIndexes
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class SemanticEngineTest {
    @Test
    fun returnsTheClosestVerseFirst() = runTest {
        val encoder = FakeQueryEncoder(axis = 1)
        val engine = SemanticEngine("rvg_2004", encoder, TestIndexes.loaded())

        val hits = engine.search("any words", k = 2)

        assertEquals(listOf("any words"), encoder.queries)
        assertEquals(2, hits.size)
        assertEquals(TestIndexes.verseIds[1], hits.first().id)
    }

    @Test
    fun knowsItsVersion() {
        val engine = SemanticEngine("rv_1909", FakeQueryEncoder(), TestIndexes.loaded())

        assertEquals("rv_1909", engine.versionCode)
    }
}
