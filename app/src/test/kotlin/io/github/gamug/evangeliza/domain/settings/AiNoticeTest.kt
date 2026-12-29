package io.github.gamug.evangeliza.domain.settings

import io.github.gamug.evangeliza.domain.LogLevel
import io.github.gamug.evangeliza.domain.RedactingLogger
import io.github.gamug.evangeliza.testing.FakeSettingsRepository
import io.github.gamug.evangeliza.testing.RecordingLogSink
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Test helper: a store whose reads wait for [gate] while it is set. */
private class GatedNoticeStore(private val inner: FakeSettingsRepository) : SettingsRepository {
    var gate: CompletableDeferred<Unit>? = null

    override suspend fun <T> get(key: SettingKey<T>): T? {
        val stored = inner.get(key)
        gate?.await()
        return stored
    }

    override suspend fun <T> set(key: SettingKey<T>, value: T) = inner.set(key, value)
}

@OptIn(ExperimentalCoroutinesApi::class)
class AiNoticeTest {
    private val settings = FakeSettingsRepository()
    private val gated = GatedNoticeStore(settings)
    private val sink = RecordingLogSink()
    private val notice = AiNotice(gated, RedactingLogger(sink))
    private val key = SettingKeys.AiNoticeKey.name

    @Test
    fun isUnknownBeforeTheStoreIsRead() {
        assertEquals(AiNoticeStatus.UNKNOWN, notice.status.value)
    }

    @Test
    fun anAbsentRowIsPending() = runTest {
        notice.load()

        assertEquals(AiNoticeStatus.PENDING, notice.status.value)
    }

    @Test
    fun aSeenRowIsSeen() = runTest {
        settings.stored[key] = "seen"

        notice.load()

        assertEquals(AiNoticeStatus.SEEN, notice.status.value)
    }

    @Test
    fun anUndecodableValueIsPending() = runTest {
        settings.stored[key] = "something else"

        notice.load()

        assertEquals(AiNoticeStatus.PENDING, notice.status.value)
    }

    @Test
    fun aFailedReadIsPendingAndLogsTheCode() = runTest {
        settings.failReads = true

        notice.load()

        assertEquals(AiNoticeStatus.PENDING, notice.status.value)
        val entry = sink.entries.single()
        assertEquals(LogLevel.WARN, entry.level)
        assertTrue(entry.text.contains("STORAGE"))
    }

    @Test
    fun loadReadsOnce() = runTest {
        notice.load()
        notice.load()

        assertEquals(1, settings.reads)
    }

    @Test
    fun aSecondLoadWaitsForTheFirst() = runTest {
        gated.gate = CompletableDeferred()
        val first = launch { notice.load() }
        val second = launch { notice.load() }
        runCurrent()

        assertTrue(first.isActive)
        assertTrue(second.isActive)
        assertEquals(AiNoticeStatus.UNKNOWN, notice.status.value)

        gated.gate!!.complete(Unit)
        advanceUntilIdle()

        assertTrue(first.isCompleted)
        assertTrue(second.isCompleted)
        assertEquals(AiNoticeStatus.PENDING, notice.status.value)
        assertEquals(1, settings.reads)
    }

    @Test
    fun aCancelledLoadCanRunAgain() = runTest {
        gated.gate = CompletableDeferred()
        val first = launch { notice.load() }
        runCurrent()
        first.cancel()
        runCurrent()
        assertEquals(AiNoticeStatus.UNKNOWN, notice.status.value)

        gated.gate!!.complete(Unit)
        notice.load()

        assertEquals(AiNoticeStatus.PENDING, notice.status.value)
    }

    @Test
    fun acknowledgeStoresSeen() = runTest {
        notice.acknowledge()

        assertEquals(AiNoticeStatus.SEEN, notice.status.value)
        assertEquals("seen", settings.stored["onboarding.ai_notice"])
    }

    @Test
    fun acknowledgeWithAFailedWriteIsSeenForTheSessionAndWarns() = runTest {
        settings.failWrites = true

        notice.acknowledge()
        notice.load()

        assertEquals(AiNoticeStatus.SEEN, notice.status.value)
        assertEquals(LogLevel.WARN, sink.entries.single().level)
    }

    @Test
    fun acknowledgeDuringTheReadWins() = runTest {
        gated.gate = CompletableDeferred()
        val loading = launch { notice.load() }
        runCurrent()

        notice.acknowledge()
        gated.gate!!.complete(Unit)
        advanceUntilIdle()

        assertTrue(loading.isCompleted)
        assertEquals(AiNoticeStatus.SEEN, notice.status.value)
    }

    @Test
    fun acknowledgeTwiceWritesOnce() = runTest {
        notice.acknowledge()
        notice.acknowledge()

        assertEquals(1, settings.writes)
    }
}
