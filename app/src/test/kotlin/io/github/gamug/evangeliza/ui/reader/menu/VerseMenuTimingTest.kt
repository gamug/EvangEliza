package io.github.gamug.evangeliza.ui.reader.menu

import io.github.gamug.evangeliza.domain.RedactingLogger
import io.github.gamug.evangeliza.testing.RecordingLogSink
import kotlin.time.Duration.Companion.milliseconds
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VerseMenuTimingTest {
    private val sink = RecordingLogSink()

    @Test
    fun logsTheElapsedTimeInDebugBuilds() {
        VerseMenuTiming(enabled = true, logger = RedactingLogger(sink)).report(90.milliseconds)

        assertEquals("VerseMenuTiming", sink.entries.single().tag)
        assertTrue(sink.entries.single().text.contains("elapsed_ms=90"))
    }

    @Test
    fun logsNothingOutsideDebugBuilds() {
        VerseMenuTiming(enabled = false, logger = RedactingLogger(sink)).report(90.milliseconds)

        assertTrue(sink.entries.isEmpty())
    }
}
