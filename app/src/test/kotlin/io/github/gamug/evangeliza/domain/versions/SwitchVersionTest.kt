package io.github.gamug.evangeliza.domain.versions

import io.github.gamug.evangeliza.domain.ErrorCode
import io.github.gamug.evangeliza.domain.LogLevel
import io.github.gamug.evangeliza.domain.RedactingLogger
import io.github.gamug.evangeliza.domain.settings.ActiveVersion
import io.github.gamug.evangeliza.testing.FakeReadingRepository
import io.github.gamug.evangeliza.testing.FakeSettingsRepository
import io.github.gamug.evangeliza.testing.RecordingLogSink
import io.github.gamug.evangeliza.testing.bookInfo
import io.github.gamug.evangeliza.testing.fakeVersion
import io.github.gamug.evangeliza.testing.versionInfo
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SwitchVersionTest {
    private val settings = FakeSettingsRepository()
    private val sink = RecordingLogSink()
    private val logger = RedactingLogger(sink)
    private val active = ActiveVersion(settings, logger)
    private val repository = FakeReadingRepository(
        fakeVersion("rvg_2004", listOf(bookInfo(1, 2))),
        fakeVersion("rv_1909", listOf(bookInfo(1, 2))),
        fakeVersion("rv_1858", emptyList())
    )
    private val switch = switchOver(repository)

    private fun switchOver(reading: FakeReadingRepository) =
        SwitchVersion(reading, active, CheckVersionData(reading), logger)

    @Test
    fun savesTheVersionAndEmitsIt() = runTest {
        val emitted = mutableListOf<String>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            active.changes.toList(emitted)
        }

        val result = switch("rv_1909")

        assertEquals(SwitchResult.Switched(versionInfo("rv_1909")), result)
        assertEquals("rv_1909", settings.stored["reading.version"])
        assertEquals(listOf("rv_1909"), emitted)
    }

    @Test
    fun aVersionThatIsNotInstalledFails() = runTest {
        val result = switchOver(FakeReadingRepository())("rv_1909")

        assertEquals(SwitchResult.Failed(ErrorCode.DATA_DAMAGED), result)
        assertEquals(0, settings.writes)
        assertTrue(
            sink.entries.any { it.level == LogLevel.ERROR && "code=DATA_DAMAGED" in it.text }
        )
    }

    @Test
    fun aVersionWithoutBooksFails() = runTest {
        val result = switch("rv_1858")

        assertEquals(SwitchResult.Failed(ErrorCode.DATA_DAMAGED), result)
        assertEquals(0, settings.writes)
    }

    @Test
    fun damagedDataKeepsThePreviousVersionAndRetrySucceedsOnceRepaired() = runTest {
        repository.damaged.add("rv_1909")

        val result = switch("rv_1909")

        assertEquals(SwitchResult.Failed(ErrorCode.DATA_DAMAGED), result)
        assertNull(active.selected.value)
        assertEquals(0, settings.writes)
        assertTrue(
            sink.entries.any { it.level == LogLevel.ERROR && "code=DATA_DAMAGED" in it.text }
        )

        repository.damaged.clear()
        val retried = switch("rv_1909")

        assertEquals(SwitchResult.Switched(versionInfo("rv_1909")), retried)
        assertEquals("rv_1909", settings.stored["reading.version"])
    }

    @Test
    fun aFailedWriteIsAStorageFailure() = runTest {
        settings.failWrites = true

        val result = switch("rv_1909")

        assertEquals(SwitchResult.Failed(ErrorCode.STORAGE), result)
        assertNull(active.selected.value)
    }
}
