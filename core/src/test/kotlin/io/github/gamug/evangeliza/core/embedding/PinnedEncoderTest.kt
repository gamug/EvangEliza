package io.github.gamug.evangeliza.core.embedding

import io.github.gamug.evangeliza.core.index.PinnedIndexIdentity
import org.junit.Assert.assertEquals
import org.junit.Test

class PinnedEncoderTest {
    @Test
    fun matchesTheBaseExport() {
        assertEquals(setOf("input_ids", "attention_mask"), PinnedEncoder.INPUT_NAMES)
        assertEquals("last_hidden_state", PinnedEncoder.OUTPUT)
        assertEquals(768, PinnedEncoder.DIMENSION)
        assertEquals(PinnedEncoder.DIMENSION, PinnedIndexIdentity.DIMENSION)
    }
}
