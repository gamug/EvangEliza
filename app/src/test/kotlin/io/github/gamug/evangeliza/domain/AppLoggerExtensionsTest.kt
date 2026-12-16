package io.github.gamug.evangeliza.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Test

class AppLoggerExtensionsTest {
    private data class Call(
        val level: LogLevel,
        val tag: String,
        val message: String,
        val fields: Map<String, Any?>,
        val error: Throwable?
    )

    private class RecordingAppLogger : AppLogger {
        val calls = mutableListOf<Call>()

        override fun log(
            level: LogLevel,
            tag: String,
            message: String,
            fields: Map<String, Any?>,
            error: Throwable?
        ) {
            calls.add(Call(level, tag, message, fields, error))
        }
    }

    private val logger = RecordingAppLogger()

    @Test
    fun debugUsesDebugLevel() {
        logger.debug("T", "m", mapOf("a" to 1))
        assertEquals(Call(LogLevel.DEBUG, "T", "m", mapOf("a" to 1), null), logger.calls.single())
    }

    @Test
    fun infoUsesInfoLevel() {
        logger.info("T", "m")
        assertEquals(Call(LogLevel.INFO, "T", "m", emptyMap(), null), logger.calls.single())
    }

    @Test
    fun warnPassesError() {
        val failure = IllegalStateException("w")
        logger.warn("T", "m", error = failure)
        assertEquals(LogLevel.WARN, logger.calls.single().level)
        assertSame(failure, logger.calls.single().error)
    }

    @Test
    fun errorPassesError() {
        val failure = IllegalStateException("e")
        logger.error("T", "m", error = failure)
        assertEquals(LogLevel.ERROR, logger.calls.single().level)
        assertSame(failure, logger.calls.single().error)
    }

    @Test
    fun logDefaultsToNoFieldsAndNoError() {
        logger.log(LogLevel.INFO, "T", "m")
        assertEquals(emptyMap<String, Any?>(), logger.calls.single().fields)
        assertNull(logger.calls.single().error)
    }
}
