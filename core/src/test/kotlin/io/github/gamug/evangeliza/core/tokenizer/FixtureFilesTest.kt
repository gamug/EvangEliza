package io.github.gamug.evangeliza.core.tokenizer

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** CI-safe consistency checks of the fixture files; the comparison with the real tokenizer is TokenizerFixtureTest. */
class FixtureFilesTest {
    private val manifest = FixtureData.manifest()
    private val bosId = (manifest["bos_id"] as JsonNumber).literal.toInt()
    private val eosId = (manifest["eos_id"] as JsonNumber).literal.toInt()
    private val maxLength = (manifest["max_length"] as JsonNumber).literal.toInt()

    @Test
    fun inputHashMatchesTheManifest() {
        assertEquals(manifest["input_sha256"], FixtureData.sha256(FixtureData.bytes("input.txt")))
    }

    @Test
    fun mainFixtureHasOneArrayPerInputLine() {
        assertEquals(17, FixtureData.lines("input.txt").size)
        assertEquals(17, FixtureData.expected("expected.jsonl").size)
        assertEquals(JsonNumber("17"), manifest["lines"])
    }

    @Test
    fun mainFixtureArraysAreWellFormed() {
        assertWellFormed(FixtureData.expected("expected.jsonl"))
    }

    @Test
    fun theTruncatedLineHasExactlyTheMaximumLength() {
        val expected = FixtureData.expected("expected.jsonl")
        val truncated = (manifest["truncated_lines"] as List<*>).map {
            (it as JsonNumber).literal.toInt()
        }
        assertEquals(listOf(17), truncated)
        for (number in truncated) assertEquals(maxLength, expected[number - 1].size)
    }

    @Test
    fun edgeFixtureHasOneWellFormedArrayPerInputLine() {
        val lines = FixtureData.lines("edge-input.txt")
        val expected = FixtureData.expected("edge-expected.jsonl")
        assertTrue(lines.isNotEmpty())
        assertEquals(lines.size, expected.size)
        assertWellFormed(expected)
    }

    private fun assertWellFormed(arrays: List<IntArray>) {
        for ((index, ids) in arrays.withIndex()) {
            assertEquals("line ${index + 1} start", bosId, ids.first())
            assertEquals("line ${index + 1} end", eosId, ids.last())
            assertTrue("line ${index + 1} length ${ids.size}", ids.size <= maxLength)
        }
    }
}
