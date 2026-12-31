package io.github.gamug.evangeliza.data.download

import io.github.gamug.evangeliza.domain.download.DownloadState
import io.github.gamug.evangeliza.domain.download.FailureReason
import io.github.gamug.evangeliza.domain.download.InterruptReason
import io.github.gamug.evangeliza.testing.RecordingAppLogger
import java.util.concurrent.CopyOnWriteArrayList
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

private const val TIMEOUT_MILLIS = 20_000L
private const val OTHER_CODE = "rv_1858"

@RunWith(RobolectricTestRunner::class)
class DefaultVectorDownloadsTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val fixture by lazy { DownloadFixture(folder.root) }
    private val server get() = fixture.server
    private val total get() = fixture.content.size.toLong()

    private val downloads by lazy {
        val entries = mapOf(
            TEST_CODE to fixture.entry,
            OTHER_CODE to fixture.entry.copy(versionCode = OTHER_CODE)
        )
        DefaultVectorDownloads(
            entries,
            fixture.downloader(),
            fixture.layout,
            scope,
            RecordingAppLogger()
        )
    }

    @After
    fun stop() {
        scope.cancel()
        server.stop()
    }

    private fun await(flow: StateFlow<DownloadState>, accept: (DownloadState) -> Boolean) =
        runBlocking {
            withTimeout(TIMEOUT_MILLIS) { flow.first(accept) }
        }

    private fun awaitPartial() {
        val deadline = System.currentTimeMillis() + TIMEOUT_MILLIS
        while (fixture.part.length() == 0L &&
            System.currentTimeMillis() < deadline
        ) {
            Thread.sleep(POLL_MILLIS)
        }
        assertTrue(fixture.part.length() > 0)
    }

    private fun slowFirstRequest() {
        server.script = { index, request ->
            if (index == 0) server.slow(server.honour(request)) else server.honour(request)
        }
    }

    @Test
    fun theInitialStateComesFromTheFiles() {
        fixture.leftover(PARTIAL)
        fixture.layout.finalFile(OTHER_CODE).writeBytes(byteArrayOf(1))

        assertEquals(
            DownloadState.Interrupted(InterruptReason.APP_CLOSED, PARTIAL.toLong(), total),
            downloads.state(TEST_CODE).value
        )
        assertEquals(DownloadState.Installed, downloads.state(OTHER_CODE).value)
    }

    @Test
    fun anUntouchedVersionIsIdle() {
        assertEquals(DownloadState.Idle(total), downloads.state(TEST_CODE).value)
    }

    @Test
    fun bundledAndUnknownVersionsAreNotDownloadable() {
        assertEquals(DownloadState.NotDownloadable, downloads.state("rvg_2004").value)
        assertEquals(DownloadState.NotDownloadable, downloads.state("unknown").value)
        assertFalse(downloads.start("rvg_2004"))
    }

    @Test
    fun aDownloadGoesThroughDownloadingAndVerifyingToInstalled() {
        val seen = CopyOnWriteArrayList<DownloadState>()
        scope.launch(Dispatchers.Unconfined) { downloads.state(TEST_CODE).collect { seen.add(it) } }

        assertTrue(downloads.start(TEST_CODE))
        await(downloads.state(TEST_CODE)) { it == DownloadState.Installed }

        assertTrue(seen.any { it is DownloadState.Downloading })
        assertTrue(seen.contains(DownloadState.Verifying))
        assertTrue(fixture.final.isFile)
    }

    @Test
    fun aSecondStartOfTheSameVersionIsRefused() {
        slowFirstRequest()

        assertTrue(downloads.start(TEST_CODE))
        assertFalse(downloads.start(TEST_CODE))
        assertFalse(downloads.start(OTHER_CODE))
        await(downloads.state(TEST_CODE)) { it == DownloadState.Installed }
    }

    @Test
    fun startOnAnInstalledVersionIsRefused() {
        downloads.start(TEST_CODE)
        await(downloads.state(TEST_CODE)) { it == DownloadState.Installed }

        assertFalse(downloads.start(TEST_CODE))
    }

    @Test
    fun pauseKeepsThePartAndStartResumesIt() {
        slowFirstRequest()
        downloads.start(TEST_CODE)
        awaitPartial()

        downloads.pause(TEST_CODE)
        val paused = await(downloads.state(TEST_CODE)) {
            it is DownloadState.Paused
        } as DownloadState.Paused

        assertEquals(fixture.part.length(), paused.bytesDone)
        assertTrue(paused.bytesDone in 1 until total)
        assertTrue(downloads.start(TEST_CODE))
        await(downloads.state(TEST_CODE)) { it == DownloadState.Installed }
        assertEquals("bytes=${paused.bytesDone}-", server.requests[1].getHeader("Range"))
    }

    @Test
    fun cancelWhileRunningDeletesThePart() {
        slowFirstRequest()
        downloads.start(TEST_CODE)
        awaitPartial()

        downloads.cancel(TEST_CODE)

        await(downloads.state(TEST_CODE)) { it == DownloadState.Idle(total) }
        assertFalse(fixture.part.exists())
    }

    @Test
    fun cancelWhilePausedReturnsToIdle() {
        slowFirstRequest()
        downloads.start(TEST_CODE)
        awaitPartial()
        downloads.pause(TEST_CODE)
        await(downloads.state(TEST_CODE)) { it is DownloadState.Paused }

        downloads.cancel(TEST_CODE)

        assertEquals(DownloadState.Idle(total), downloads.state(TEST_CODE).value)
        assertFalse(fixture.part.exists())
    }

    @Test
    fun pauseDoesNothingWhenNothingRuns() {
        downloads.pause(TEST_CODE)

        assertEquals(DownloadState.Idle(total), downloads.state(TEST_CODE).value)
    }

    @Test
    fun aFailureIsReportedAndARestartBeginsFromZero() {
        downloads.start(TEST_CODE)
        await(downloads.state(TEST_CODE)) { it == DownloadState.Installed }
        downloads.discard(TEST_CODE)
        assertEquals(
            DownloadState.Failed(FailureReason.CHECK_FAILED),
            downloads.state(TEST_CODE).value
        )
        assertFalse(fixture.final.exists())
        fixture.leftover(PARTIAL)

        assertTrue(downloads.start(TEST_CODE))
        await(downloads.state(TEST_CODE)) { it == DownloadState.Installed }

        assertNull(server.requests[1].getHeader("Range"))
    }

    @Test
    fun aServerFailureEndsAsFailed() {
        server.script = { _, _ -> server.status(NOT_FOUND) }

        downloads.start(TEST_CODE)

        assertEquals(
            DownloadState.Failed(FailureReason.SERVER),
            await(downloads.state(TEST_CODE)) { it is DownloadState.Failed }
        )
    }

    @Test
    fun aLostConnectionEndsAsInterruptedWithItsPart() {
        fixture.leftover(PARTIAL)
        server.script = { _, _ -> server.disconnect() }

        downloads.start(TEST_CODE)

        assertEquals(
            DownloadState.Interrupted(InterruptReason.CONNECTION_LOST, PARTIAL.toLong(), total),
            await(downloads.state(TEST_CODE)) {
                it is DownloadState.Interrupted &&
                    it.reason == InterruptReason.CONNECTION_LOST
            }
        )
    }

    private companion object {
        const val PARTIAL = 100
        const val NOT_FOUND = 404
        const val POLL_MILLIS = 20L
    }

    @Test
    fun aDiscardedVersionStaysFailedWhileAnotherDownloadRuns() {
        slowFirstRequest()
        assertTrue(downloads.start(OTHER_CODE))
        downloads.discard(TEST_CODE)

        assertFalse(downloads.start(TEST_CODE))

        assertEquals(
            DownloadState.Failed(FailureReason.CHECK_FAILED),
            downloads.state(TEST_CODE).value
        )
        downloads.cancel(OTHER_CODE)
    }
}
