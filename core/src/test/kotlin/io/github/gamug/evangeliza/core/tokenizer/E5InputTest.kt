package io.github.gamug.evangeliza.core.tokenizer

import org.junit.Assert.assertEquals
import org.junit.Test

class E5InputTest {
    @Test
    fun queryInputAddsTheQueryPrefix() {
        assertEquals("query: ¿Quién es mi pastor?", queryInput("¿Quién es mi pastor?"))
    }

    @Test
    fun passageInputAddsThePassagePrefix() {
        assertEquals(
            "passage: En el principio creó Dios los cielos y la tierra.",
            passageInput("En el principio creó Dios los cielos y la tierra.")
        )
    }
}
