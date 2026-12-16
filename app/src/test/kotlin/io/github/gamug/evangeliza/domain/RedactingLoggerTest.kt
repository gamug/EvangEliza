package io.github.gamug.evangeliza.domain

import io.github.gamug.evangeliza.testing.Entry
import io.github.gamug.evangeliza.testing.RecordingLogSink
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RedactingLoggerTest {
    private val sink = RecordingLogSink()
    private val logger = RedactingLogger(sink)

    @Test
    fun passesLevelTagAndMessage() {
        logger.log(LogLevel.WARN, "T", "hello")
        assertEquals(listOf(Entry(LogLevel.WARN, "T", "hello")), sink.entries)
    }

    @Test
    fun appendsFieldsInOrder() {
        logger.log(LogLevel.INFO, "T", "m", mapOf("a" to 1, "b" to null))
        assertEquals("m a=1 b=null", sink.entries.single().text)
    }

    @Test
    fun masksSecretFieldValue() {
        logger.log(LogLevel.INFO, "T", "m", mapOf("apiKey" to Secret("sk-raw-1")))
        assertEquals("m apiKey=***", sink.entries.single().text)
        assertFalse(sink.entries.single().text.contains("sk-raw-1"))
    }

    @Test
    fun masksInterpolatedSecretInMessage() {
        val secret = Secret("sk-raw-1")
        logger.log(LogLevel.INFO, "T", "key $secret")
        assertEquals("key ***", sink.entries.single().text)
    }

    @Test
    fun domainErrorAddsItsCode() {
        val failure = DomainException(ErrorCode.STORAGE, "disk")
        logger.log(LogLevel.ERROR, "T", "m", error = failure)
        val text = sink.entries.single().text
        assertEquals("m code=storage", text.lines().first())
        assertTrue(text.contains("DomainException"))
    }

    @Test
    fun otherErrorAddsUnknownCode() {
        logger.log(LogLevel.ERROR, "T", "m", error = IllegalStateException("boom"))
        val text = sink.entries.single().text
        assertEquals("m code=unknown", text.lines().first())
        assertTrue(text.contains("boom"))
    }
}
