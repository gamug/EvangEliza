package io.github.gamug.evangeliza.domain.search

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EffortModeTest {
    @Test
    fun theModesComeInTheOrderOfTheList() {
        assertEquals(
            listOf(
                EffortMode.BUSCAR,
                EffortMode.BUSCAR_EN_DETALLE,
                EffortMode.PENSAMIENTO_PROFUNDO
            ),
            EffortMode.entries
        )
    }

    @Test
    fun onlyDeepThinkingIsNotSelectable() {
        assertTrue(EffortMode.BUSCAR.selectable)
        assertTrue(EffortMode.BUSCAR_EN_DETALLE.selectable)
        assertFalse(EffortMode.PENSAMIENTO_PROFUNDO.selectable)
    }
}
