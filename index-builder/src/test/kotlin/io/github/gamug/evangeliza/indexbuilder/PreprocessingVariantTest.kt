package io.github.gamug.evangeliza.indexbuilder

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class PreprocessingVariantTest {
    @Test
    fun fromIdRoundTrips() {
        for (variant in PreprocessingVariant.entries) {
            assertEquals(variant, PreprocessingVariant.fromId(variant.id))
        }
    }

    @Test
    fun unknownIdThrowsAndListsTheKnownOnes() {
        val e =
            assertThrows(IllegalArgumentException::class.java) {
                PreprocessingVariant.fromId("nope")
            }
        assertTrue(e.message.orEmpty().contains("unknown variant nope; known: v1, v1-float"))
    }

    @Test
    fun idsAreUnique() {
        val ids = PreprocessingVariant.entries.map { it.id }
        assertEquals(ids.size, ids.toSet().size)
    }

    @Test
    fun defaultsAreTheFirstSix() {
        assertEquals(
            listOf(
                "v1",
                "v1-float",
                "query-as-passage",
                "both-query",
                "normalized",
                "context-1"
            ),
            PreprocessingVariant.DEFAULT_EXPERIMENT_VARIANTS.map { it.id }
        )
    }

    @Test
    fun v1IsTheProductionRecipe() {
        val v1 = PreprocessingVariant.V1
        assertEquals(PassageFormat.RAW, v1.passage)
        assertEquals(QueryFormat.QUERY_PREFIX, v1.query)
        assertEquals(VectorScoring.INT8, v1.scoring)
    }
}
