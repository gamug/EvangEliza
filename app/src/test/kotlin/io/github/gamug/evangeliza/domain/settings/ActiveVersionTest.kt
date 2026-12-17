package io.github.gamug.evangeliza.domain.settings

import io.github.gamug.evangeliza.domain.LogLevel
import io.github.gamug.evangeliza.domain.RedactingLogger
import io.github.gamug.evangeliza.testing.FakeSettingsRepository
import io.github.gamug.evangeliza.testing.RecordingLogSink
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ActiveVersionTest {
    private val settings = FakeSettingsRepository()
    private val sink = RecordingLogSink()
    private val active = ActiveVersion(settings, RedactingLogger(sink))

    @Test
    fun theChoiceIsUnknownBeforeTheLoad() {
        assertNull(active.selected.value)
    }

    @Test
    fun loadsTheStoredChoice() = runTest {
        settings.stored["reading.version"] = "rv_1909"

        assertEquals("rv_1909", active.current())
    }

    @Test
    fun anUnknownStoredCodeIsNoChoice() = runTest {
        settings.stored["reading.version"] = "rv_9999"

        assertNull(active.current())
    }

    @Test
    fun readsTheStoreOnlyOnce() = runTest {
        active.load()
        active.current()
        active.load()

        assertEquals(1, settings.reads)
    }

    @Test
    fun aFailedReadGivesNoChoiceAndAWarning() = runTest {
        settings.failReads = true

        assertNull(active.current())
        assertTrue(sink.entries.any { it.level == LogLevel.WARN && "code=STORAGE" in it.text })
    }

    @Test
    fun selectSavesUpdatesAndEmits() = runTest {
        val emitted = mutableListOf<String>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            active.changes.toList(emitted)
        }

        assertTrue(active.select("rv_1909"))

        assertEquals("rv_1909", settings.stored["reading.version"])
        assertEquals("rv_1909", active.selected.value)
        assertEquals(listOf("rv_1909"), emitted)
    }

    @Test
    fun aFailedWriteKeepsThePreviousChoiceAndEmitsNothing() = runTest {
        settings.stored["reading.version"] = "rvg_2004"
        active.load()
        val emitted = mutableListOf<String>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            active.changes.toList(emitted)
        }
        settings.failWrites = true

        assertFalse(active.select("rv_1909"))

        assertEquals("rvg_2004", active.selected.value)
        assertTrue(emitted.isEmpty())
        assertTrue(sink.entries.any { it.level == LogLevel.WARN && "code=STORAGE" in it.text })
    }
}
