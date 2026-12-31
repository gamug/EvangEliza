package io.github.gamug.evangeliza.domain.chats

import io.github.gamug.evangeliza.domain.LogLevel
import io.github.gamug.evangeliza.domain.RedactingLogger
import io.github.gamug.evangeliza.domain.settings.SettingKeys
import io.github.gamug.evangeliza.testing.FakeSettingsRepository
import io.github.gamug.evangeliza.testing.RecordingLogSink
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HistorySettingTest {
    private val settings = FakeSettingsRepository()
    private val sink = RecordingLogSink()
    private val history = HistorySetting(settings, RedactingLogger(sink))

    @Test
    fun theRowIsNamedChatSaveHistory() {
        assertEquals("chat.save_history", SettingKeys.SaveHistoryKey.name)
    }

    @Test
    fun isUnknownBeforeAnyRead() {
        assertEquals(HistoryState.UNKNOWN, history.state.value)
    }

    @Test
    fun noRowMeansOn() = runTest {
        assertEquals(HistoryState.ON, history.current())
        assertEquals(HistoryState.ON, history.state.value)
    }

    @Test
    fun aStoredOffMeansOff() = runTest {
        settings.stored["chat.save_history"] = "off"

        assertEquals(HistoryState.OFF, history.current())
    }

    @Test
    fun aStoredValueItDoesNotKnowMeansOn() = runTest {
        settings.stored["chat.save_history"] = "quizá"

        assertEquals(HistoryState.ON, history.current())
    }

    @Test
    fun aFailedReadIsUnknownAndLogsOnlyACode() = runTest {
        settings.failReads = true

        assertEquals(HistoryState.UNKNOWN, history.current())

        val entry = sink.entries.single()
        assertEquals(LogLevel.WARN, entry.level)
        assertTrue(entry.text, entry.text.contains("code=storage"))
    }

    @Test
    fun aReadThatWorksLaterReplacesTheUnknown() = runTest {
        settings.failReads = true
        history.current()
        settings.failReads = false
        settings.stored["chat.save_history"] = "off"

        assertEquals(HistoryState.OFF, history.current())
    }

    @Test
    fun aKnownValueIsNotReadAgain() = runTest {
        history.current()
        history.current()

        assertEquals(1, settings.reads)
    }

    @Test
    fun aChangeIsStoredAndKept() = runTest {
        assertTrue(history.change(on = false))

        assertEquals(HistoryState.OFF, history.state.value)
        assertEquals("off", settings.stored["chat.save_history"])
        assertTrue(history.change(on = true))
        assertEquals(HistoryState.ON, history.current())
        assertEquals("on", settings.stored["chat.save_history"])
    }

    @Test
    fun aFailedChangeGoesBackToThePreviousValue() = runTest {
        history.change(on = false)
        settings.failWrites = true

        assertFalse(history.change(on = true))

        assertEquals(HistoryState.OFF, history.state.value)
        assertEquals(HistoryState.OFF, history.current())
    }

    @Test
    fun aFailedChangeWhileUnknownStaysUnknown() = runTest {
        settings.failReads = true
        settings.failWrites = true
        history.current()

        assertFalse(history.change(on = false))

        assertEquals(HistoryState.UNKNOWN, history.state.value)
    }

    @Test
    fun aChangeThatWorksAfterAFailedReadSetsTheValue() = runTest {
        settings.failReads = true
        history.current()

        assertTrue(history.change(on = true))

        assertEquals(HistoryState.ON, history.state.value)
    }
}
