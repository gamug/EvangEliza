package io.github.gamug.evangeliza.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class SecretTest {
    private data class Holder(val key: Secret)

    private val secret = Secret("sk-raw-1")

    @Test
    fun toStringIsMask() {
        assertEquals("***", secret.toString())
    }

    @Test
    fun stringTemplateIsMasked() {
        assertEquals("key=***", "key=$secret")
    }

    @Test
    fun collectionsAndDataClassesAreMasked() {
        assertEquals("[***]", listOf(secret).toString())
        assertEquals("Holder(key=***)", Holder(secret).toString())
    }

    @Test
    fun revealReturnsValue() {
        assertEquals("sk-raw-1", secret.reveal())
    }

    @Test
    fun maskConstantIsThreeAsterisks() {
        assertEquals("***", Secret.MASK)
    }
}
