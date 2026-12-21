package io.github.gamug.evangeliza.core.index

import org.junit.Assert.assertEquals
import org.junit.Test

class PinnedIndexIdentityTest {
    @Test
    fun matchesTheAdr012Pins() {
        val identity = PinnedIndexIdentity.V1
        assertEquals(
            "hotchpotch/vespa-onnx-intfloat-multilingual-e5-small@fae64dd042f95db0eaafb81a7ee69b23357a9095",
            identity.modelId
        )
        assertEquals(
            "4a9854ba406d98231645c4b8df1525f6e21f03a2e13d56ffaea6d9e44b5e3d38",
            identity.modelSha256
        )
        assertEquals(1, identity.preprocessingVersion)
        assertEquals(0, identity.normalizationVersion)
        assertEquals("passage: ", identity.passagePrefix)
        assertEquals("query: ", identity.queryPrefix)
        assertEquals(384, PinnedIndexIdentity.DIMENSION)
    }
}
