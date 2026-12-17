package io.github.gamug.evangeliza.domain.settings

import io.github.gamug.evangeliza.domain.LogLevel
import io.github.gamug.evangeliza.domain.RedactingLogger
import io.github.gamug.evangeliza.testing.FakeSettingsRepository
import io.github.gamug.evangeliza.testing.RecordingLogSink
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TabsCardNoticeTest {
    private val settings = FakeSettingsRepository()
    private val sink = RecordingLogSink()
    private val notice = TabsCardNotice(settings, RedactingLogger(sink))
    private val key = SettingKeys.TabsCard.name

    @Test
    fun isHiddenBeforeAnythingIsRead() {
        assertFalse(notice.visible.value)
    }

    @Test
    fun anAbsentKeyIsHidden() = runTest {
        notice.load()

        assertFalse(notice.visible.value)
    }

    @Test
    fun aPendingCardIsVisible() = runTest {
        settings.stored[key] = "pending"

        notice.load()

        assertTrue(notice.visible.value)
    }

    @Test
    fun aDismissedCardIsHidden() = runTest {
        settings.stored[key] = "dismissed"

        notice.load()

        assertFalse(notice.visible.value)
    }

    @Test
    fun anUndecodableValueIsHidden() = runTest {
        settings.stored[key] = "something else"

        notice.load()

        assertFalse(notice.visible.value)
    }

    @Test
    fun aFailedReadHidesTheCardAndLogsTheCode() = runTest {
        settings.failReads = true

        notice.load()

        assertFalse(notice.visible.value)
        val entry = sink.entries.single()
        assertEquals(LogLevel.WARN, entry.level)
        assertTrue(entry.text.contains("code=storage"))
    }

    @Test
    fun loadRunsOnce() = runTest {
        notice.load()
        notice.load()

        assertEquals(1, settings.reads)
    }

    @Test
    fun markPendingShowsTheCardAndStoresIt() = runTest {
        notice.markPending()

        assertTrue(notice.visible.value)
        assertEquals("pending", settings.stored[key])
    }

    @Test
    fun markPendingWithAFailedWriteStillShowsTheCard() = runTest {
        settings.failWrites = true

        notice.markPending()

        assertTrue(notice.visible.value)
        assertEquals(LogLevel.WARN, sink.entries.single().level)
    }

    @Test
    fun dismissHidesTheCardAndStoresIt() = runTest {
        notice.markPending()

        notice.dismiss()

        assertFalse(notice.visible.value)
        assertEquals("dismissed", settings.stored[key])
    }

    @Test
    fun dismissWithAFailedWriteStillHidesTheCard() = runTest {
        notice.markPending()
        settings.failWrites = true

        notice.dismiss()

        assertFalse(notice.visible.value)
        assertEquals(LogLevel.WARN, sink.entries.single().level)
    }

    @Test
    fun aDismissedCardDoesNotComeBackInTheSameProcess() = runTest {
        notice.markPending()
        notice.dismiss()

        notice.markPending()

        assertFalse(notice.visible.value)
        assertEquals("dismissed", settings.stored[key])
    }

    @Test
    fun loadDoesNotReadOverACardMarkedInThisProcess() = runTest {
        notice.markPending()

        notice.load()

        assertTrue(notice.visible.value)
        assertEquals(0, settings.reads)
    }
}
