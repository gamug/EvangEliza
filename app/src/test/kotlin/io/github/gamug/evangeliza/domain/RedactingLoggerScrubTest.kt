package io.github.gamug.evangeliza.domain

import io.github.gamug.evangeliza.testing.RecordingLogSink
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RedactingLoggerScrubTest {
    private val sink = RecordingLogSink()
    private val logger = RedactingLogger(sink) { listOf(Secret("sk-test-123")) }

    @Test
    fun scrubsKnownSecretInMessage() {
        logger.log(LogLevel.INFO, "T", "bad sk-test-123")
        assertEquals("bad ***", sink.entries.single().text)
    }

    @Test
    fun scrubsKnownSecretInFieldStringAndTag() {
        logger.log(LogLevel.INFO, "T-sk-test-123", "m", mapOf("raw" to "sk-test-123"))
        assertEquals("T-***", sink.entries.single().tag)
        assertEquals("m raw=***", sink.entries.single().text)
    }

    @Test
    fun scrubsKnownSecretInErrorMessageAndCause() {
        val failure = IllegalStateException("x", RuntimeException("sk-test-123"))
        logger.log(LogLevel.ERROR, "T", "m", error = failure)
        val text = sink.entries.single().text
        assertFalse(text.contains("sk-test-123"))
        assertTrue(text.contains("IllegalStateException"))
        assertTrue(text.contains("code=unknown"))
        // The cause is part of the stack trace, and its message is masked, not dropped.
        assertTrue(text.contains("Caused by: java.lang.RuntimeException: ***"))
    }

    @Test
    fun ignoresBlankSecrets() {
        val blankLogger = RedactingLogger(sink) { listOf(Secret(""), Secret("  ")) }
        blankLogger.log(LogLevel.INFO, "T", "m")
        assertEquals("m", sink.entries.single().text)
    }

    @Test
    fun masksLongestSecretFirst() {
        val longestLogger = RedactingLogger(sink) { listOf(Secret("abc"), Secret("abcdef")) }
        longestLogger.log(LogLevel.INFO, "T", "abcdef abc")
        assertEquals("*** ***", sink.entries.single().text)
    }

    @Test
    fun noKnownSecretsLeavesTextUnchanged() {
        RedactingLogger(sink).log(LogLevel.INFO, "T", "sk-test-123")
        assertEquals("sk-test-123", sink.entries.single().text)
    }
}
