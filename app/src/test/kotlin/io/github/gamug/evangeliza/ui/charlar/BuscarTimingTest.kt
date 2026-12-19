package io.github.gamug.evangeliza.ui.charlar

import io.github.gamug.evangeliza.domain.RedactingLogger
import io.github.gamug.evangeliza.testing.RecordingLogSink
import kotlin.time.Duration.Companion.milliseconds
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BuscarTimingTest {
    private val sink = RecordingLogSink()

    @Test
    fun logsTheElapsedTimeInDebugBuilds() {
        BuscarTiming(enabled = true, logger = RedactingLogger(sink)).report(120.milliseconds)

        assertEquals("BuscarTiming", sink.entries.single().tag)
        assertTrue(sink.entries.single().text.contains("elapsed_ms=120"))
    }

    @Test
    fun logsNothingOutsideDebugBuilds() {
        BuscarTiming(enabled = false, logger = RedactingLogger(sink)).report(120.milliseconds)

        assertTrue(sink.entries.isEmpty())
    }
}
