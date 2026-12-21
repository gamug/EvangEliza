package io.github.gamug.evangeliza.domain.annotations

import io.github.gamug.evangeliza.domain.DomainException
import io.github.gamug.evangeliza.domain.ErrorCode
import io.github.gamug.evangeliza.domain.LogLevel
import io.github.gamug.evangeliza.domain.RedactingLogger
import io.github.gamug.evangeliza.testing.RecordingLogSink
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AnnotationWritesTest {
    private val sink = RecordingLogSink()
    private val writes = AnnotationWrites(RedactingLogger(sink)) { 42L }

    @Test
    fun aSaveReturnsTheValueAndGetsTheTime() = runTest {
        val result = writes.save("op", emptyMap()) { at -> at + 1 }

        assertEquals(SaveResult.Saved(43L), result)
        assertTrue(sink.entries.isEmpty())
    }

    @Test
    fun aDomainFailureIsReturnedAndLoggedWithItsCodeAndCounts() = runTest {
        val codes = listOf(ErrorCode.STORAGE_FULL, ErrorCode.STORAGE, ErrorCode.TIMEOUT)

        codes.forEach { code ->
            val result = writes.save<Unit>("op", mapOf("ids" to 3)) {
                throw DomainException(code, "injected")
            }

            assertEquals(SaveResult.SaveFailed(code), result)
            val entry = sink.entries.last()
            assertEquals(LogLevel.ERROR, entry.level)
            assertTrue(entry.text.contains("operation=op"))
            assertTrue(entry.text.contains("code=${code.name}"))
            assertTrue(entry.text.contains("ids=3"))
        }
        assertEquals(codes.size, sink.entries.size)
    }

    @Test
    fun otherFailuresAreNotCaught() {
        assertThrows(IllegalStateException::class.java) {
            runTest { writes.save<Unit>("op", emptyMap()) { error("bug") } }
        }
    }

    @Test
    fun aRejectionIsAValidationFailureLoggedAsAWarning() {
        assertEquals(SaveResult.SaveFailed(ErrorCode.VALIDATION), writes.rejected("op"))

        val entry = sink.entries.single()
        assertEquals(LogLevel.WARN, entry.level)
        assertTrue(entry.text.contains("operation=op"))
        assertTrue(entry.text.contains("code=VALIDATION"))
    }

    @Test
    fun savesRunOneAtATime() = runTest {
        val steps = mutableListOf<String>()

        listOf("a", "b").forEach { name ->
            launch {
                writes.save("op", emptyMap()) {
                    steps.add("start $name")
                    delay(10)
                    steps.add("end $name")
                }
            }
        }
        testScheduler.advanceUntilIdle()

        assertEquals(listOf("start a", "end a", "start b", "end b"), steps)
    }

    @Test
    fun aSaveCompletesAfterTheCallerIsCancelled() = runTest {
        var done = false
        val caller = launch {
            writes.save("op", emptyMap()) {
                delay(10)
                done = true
            }
        }
        runCurrent()

        caller.cancel()
        caller.join()

        assertTrue(done)
    }
}
