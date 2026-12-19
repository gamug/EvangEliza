package io.github.gamug.evangeliza.data.download

import io.github.gamug.evangeliza.core.hash.Sha256
import io.github.gamug.evangeliza.domain.download.FailureReason
import io.github.gamug.evangeliza.domain.download.InterruptReason
import io.github.gamug.evangeliza.testing.TestIndexes
import okhttp3.mockwebserver.RecordedRequest
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

private const val LEFTOVER = 100
private const val ATTEMPTS = 4

@RunWith(RobolectricTestRunner::class)
class VectorDownloaderTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val fixture by lazy { DownloadFixture(folder.root) }
    private val server get() = fixture.server

    @After
    fun stop() {
        server.stop()
    }

    private fun range(request: RecordedRequest): String? = request.getHeader("Range")

    private fun assertNoFiles() {
        assertFalse(fixture.part.exists())
        assertFalse(fixture.final.exists())
    }

    @Test
    fun aCompleteDownloadIsInstalled() {
        assertEquals(RunOutcome.Installed, fixture.run())

        assertArrayEquals(fixture.content, fixture.final.readBytes())
        assertFalse(fixture.part.exists())
        assertNull(range(server.requests.single()))
    }

    @Test
    fun aCutDownloadResumesFromWhereItStopped() {
        server.script =
            { index, request -> if (index == 0) server.cut() else server.honour(request) }

        assertEquals(RunOutcome.Installed, fixture.run())

        val resumedFrom = requireNotNull(server.rangeStart(server.requests[1]))
        assertTrue(resumedFrom > 0)
        assertArrayEquals(fixture.content, fixture.final.readBytes())
        assertEquals(listOf(1_000L), fixture.delays)
    }

    @Test
    fun aLeftoverPartIsResumedWithARangeRequest() {
        fixture.leftover(LEFTOVER)

        assertEquals(RunOutcome.Installed, fixture.run())

        assertEquals("bytes=$LEFTOVER-", range(server.requests.single()))
        assertArrayEquals(fixture.content, fixture.final.readBytes())
    }

    @Test
    fun aServerThatIgnoresRangeRestartsFromZero() {
        fixture.leftover(LEFTOVER)
        server.script = { _, _ -> server.ignore() }

        assertEquals(RunOutcome.Installed, fixture.run())

        assertArrayEquals(fixture.content, fixture.final.readBytes())
    }

    @Test
    fun aWrongContentRangeRestartsFromZero() {
        fixture.leftover(LEFTOVER)
        server.script = { _, request -> server.wrongStart(request) }

        assertEquals(RunOutcome.Installed, fixture.run())

        assertEquals(listOf("bytes=$LEFTOVER-", null), server.requests.map(::range))
        assertArrayEquals(fixture.content, fixture.final.readBytes())
    }

    @Test
    fun aRangeNotSatisfiableRestartsFromZero() {
        fixture.leftover(LEFTOVER)
        server.script = { _, request ->
            if (range(request) != null) server.status(RANGE_NOT_SATISFIABLE) else server.ignore()
        }

        assertEquals(RunOutcome.Installed, fixture.run())

        assertEquals(2, server.requests.size)
    }

    @Test
    fun aRangeProblemFromZeroDoesNotSpin() {
        server.script = { _, _ -> server.status(RANGE_NOT_SATISFIABLE) }

        assertEquals(RunOutcome.Failed(FailureReason.SERVER), fixture.run())

        assertEquals(1, server.requests.size)
    }

    @Test
    fun aWrongChecksumFailsTheCheckAndKeepsNothing() {
        val wrong = fixture.entry.copy(sha256 = Sha256.hex(Sha256.digest(byteArrayOf(1))))

        assertEquals(RunOutcome.Failed(FailureReason.CHECK_FAILED), fixture.run(wrong))

        assertNoFiles()
    }

    @Test
    fun aFileOfAnotherVersionFailsTheHeaderCheck() {
        val other = TestIndexes.bytes(bibleVersion = "rvg_2004")
        val rightSizeAndSha = DownloadFixture(folder.newFolder(), other)
        try {
            assertEquals(RunOutcome.Failed(FailureReason.CHECK_FAILED), rightSizeAndSha.run())
            assertFalse(rightSizeAndSha.part.exists())
            assertFalse(rightSizeAndSha.final.exists())
        } finally {
            rightSizeAndSha.server.stop()
        }
    }

    @Test
    fun aDamagedPayloadWithAMatchingChecksumFailsTheCheck() {
        val damaged = TestIndexes.bytes(bibleVersion = TEST_CODE)
        damaged[damaged.lastIndex] = (damaged.last().toInt() xor 1).toByte()
        val broken = DownloadFixture(folder.newFolder(), damaged)
        try {
            assertEquals(RunOutcome.Failed(FailureReason.CHECK_FAILED), broken.run())
            assertFalse(broken.final.exists())
        } finally {
            broken.server.stop()
        }
    }

    @Test
    fun aBodyLongerThanTheManifestSaysFailsTheCheck() {
        val shorter = fixture.entry.copy(bytes = fixture.content.size - 10L)

        assertEquals(RunOutcome.Failed(FailureReason.CHECK_FAILED), fixture.run(shorter))

        assertNoFiles()
    }

    @Test
    fun aNotFoundAnswerFailsAtOnce() {
        server.script = { _, _ -> server.status(NOT_FOUND) }

        assertEquals(RunOutcome.Failed(FailureReason.SERVER), fixture.run())

        assertEquals(1, server.requests.size)
        assertTrue(fixture.delays.isEmpty())
    }

    @Test
    fun aServerThatKeepsFailingIsRetriedWithBackOff() {
        fixture.leftover(LEFTOVER)
        server.script = { _, _ -> server.status(UNAVAILABLE) }

        assertEquals(RunOutcome.Failed(FailureReason.SERVER), fixture.run())

        assertEquals(ATTEMPTS, server.requests.size)
        assertEquals(listOf(1_000L, 2_000L, 4_000L), fixture.delays)
        assertFalse(fixture.part.exists())
    }

    @Test
    fun aConnectionThatKeepsDroppingIsInterruptedAndKeepsThePart() {
        fixture.leftover(LEFTOVER)
        server.script = { _, _ -> server.disconnect() }

        assertEquals(RunOutcome.Interrupted(InterruptReason.CONNECTION_LOST), fixture.run())

        assertEquals(ATTEMPTS, server.requests.size)
        assertEquals(LEFTOVER.toLong(), fixture.part.length())
    }

    @Test
    fun noSpaceFailsBeforeAnyRequest() {
        assertEquals(
            RunOutcome.Failed(FailureReason.STORAGE_FULL),
            fixture.run(
                downloader = fixture.downloader {
                    0
                }
            )
        )

        assertTrue(server.requests.isEmpty())
    }

    @Test
    fun aCompletePartIsCheckedWithoutARequest() {
        fixture.leftover(fixture.content.size)

        assertEquals(RunOutcome.Installed, fixture.run())

        assertTrue(server.requests.isEmpty())
        assertTrue(fixture.final.isFile)
    }

    @Test
    fun aRedirectKeepsTheRangeHeader() {
        fixture.leftover(LEFTOVER)
        server.script =
            { index, request -> if (index == 0) server.redirect() else server.honour(request) }

        assertEquals(RunOutcome.Installed, fixture.run())

        assertEquals(listOf("bytes=$LEFTOVER-", "bytes=$LEFTOVER-"), server.requests.map(::range))
        assertEquals("/cdn/rv_1909.vec", server.requests[1].path)
    }

    @Test
    fun everyRequestSendsOnlyTheUserAgent() {
        fixture.leftover(LEFTOVER)
        server.script =
            { index, request -> if (index == 0) server.redirect() else server.honour(request) }

        fixture.run()

        server.requests.forEach {
            assertEquals("Evangeliza", it.getHeader("User-Agent"))
            assertNull(it.getHeader("Authorization"))
            assertNull(it.getHeader("Cookie"))
        }
    }

    private companion object {
        const val NOT_FOUND = 404
        const val RANGE_NOT_SATISFIABLE = 416
        const val UNAVAILABLE = 503
    }
}
