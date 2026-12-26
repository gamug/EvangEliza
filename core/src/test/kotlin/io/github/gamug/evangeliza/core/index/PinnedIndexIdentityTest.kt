package io.github.gamug.evangeliza.core.index

import org.junit.Assert.assertEquals
import org.junit.Test

class PinnedIndexIdentityTest {
    @Test
    fun matchesTheAdr020Pins() {
        val identity = PinnedIndexIdentity.V1
        assertEquals(
            "Xenova/multilingual-e5-base@1ec9243030a27d1a115d5c340572074c125b58b2",
            identity.modelId
        )
        assertEquals(
            "df7a9a29309e3ad491e1783adf8baee710262cc06079c7cbab63c630277fac94",
            identity.modelSha256
        )
        assertEquals(1, identity.preprocessingVersion)
        assertEquals(0, identity.normalizationVersion)
        assertEquals("passage: ", identity.passagePrefix)
        assertEquals("query: ", identity.queryPrefix)
        assertEquals(768, PinnedIndexIdentity.DIMENSION)
    }
}
