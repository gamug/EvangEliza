package io.github.gamug.evangeliza.domain.bible

import io.github.gamug.evangeliza.domain.DomainException
import io.github.gamug.evangeliza.domain.ErrorCode
import io.github.gamug.evangeliza.domain.RedactingLogger
import io.github.gamug.evangeliza.testing.FakeBibleSource
import io.github.gamug.evangeliza.testing.FakeBibleStore
import io.github.gamug.evangeliza.testing.RecordingLogSink
import io.github.gamug.evangeliza.testing.bibleCsv
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

private const val CODE = "rv_1858"

@OptIn(ExperimentalCoroutinesApi::class)
class DefaultBibleImportTest {
    private val store = FakeBibleStore()

    private fun TestScope.bibleImport(
        files: Map<String, ByteArray> = mapOf(CODE to bibleCsv(40..66))
    ): DefaultBibleImport {
        val logger = RedactingLogger(RecordingLogSink())
        return DefaultBibleImport(BibleImporter(FakeBibleSource(files), store, logger), this)
    }

    @Test
    fun goesFromCheckingThroughRunningToDone() = runTest {
        val release = CompletableDeferred<Unit>()
        store.beforeVerses = { release.await() }
        val subject = bibleImport()
        assertEquals(FirstRunState.Checking, subject.state.value)

        subject.start()
        runCurrent()
        assertEquals(FirstRunState.Running(ImportProgress.Copying(0)), subject.state.value)
        release.complete(Unit)
        runCurrent()

        assertEquals(FirstRunState.Done, subject.state.value)
    }

    @Test
    fun isNotNeededWhenNothingIsPending() = runTest {
        val subject = bibleImport(emptyMap())

        subject.start()
        runCurrent()

        assertEquals(FirstRunState.NotNeeded, subject.state.value)
    }

    @Test
    fun startingAgainWhileRunningOrAfterSuccessDoesNothing() = runTest {
        var writes = 0
        store.beforeVerses = { writes++ }
        val subject = bibleImport()

        subject.start()
        subject.start()
        runCurrent()
        subject.start()
        subject.retry()
        runCurrent()

        assertEquals(1, writes)
        assertEquals(FirstRunState.Done, subject.state.value)
    }

    @Test
    fun retryRunsAgainAfterAFailure() = runTest {
        var fail = true
        store.beforeVerses = {
            if (fail) throw DomainException(ErrorCode.STORAGE_FULL, "no space")
        }
        val subject = bibleImport()

        subject.start()
        runCurrent()
        assertEquals(FirstRunState.Failed(ErrorCode.STORAGE_FULL), subject.state.value)
        fail = false
        subject.retry()
        runCurrent()

        assertEquals(FirstRunState.Done, subject.state.value)
        assertTrue(CODE in store.stored)
    }
}
