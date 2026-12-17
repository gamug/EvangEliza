package io.github.gamug.evangeliza.domain.settings

import io.github.gamug.evangeliza.domain.DomainException
import io.github.gamug.evangeliza.domain.ErrorCode
import io.github.gamug.evangeliza.domain.LogLevel
import io.github.gamug.evangeliza.domain.RedactingLogger
import io.github.gamug.evangeliza.testing.FakeSettingsRepository
import io.github.gamug.evangeliza.testing.RecordingLogSink
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** A store whose first write waits for [gate] and then fails; later writes succeed. */
private class GatedSettings(private val gate: CompletableDeferred<Unit>) : SettingsRepository {
    val stored = mutableMapOf<String, String>()
    private var first = true

    override suspend fun <T> get(key: SettingKey<T>): T? = stored[key.name]?.let(key.decode)

    override suspend fun <T> set(key: SettingKey<T>, value: T) {
        if (first) {
            first = false
            gate.await()
            throw DomainException(ErrorCode.STORAGE, "write failed")
        }
        stored[key.name] = key.encode(value)
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class ReadingPreferencesTest {
    private val settings = FakeSettingsRepository()
    private val sink = RecordingLogSink()
    private val preferences = ReadingPreferences(settings, RedactingLogger(sink))

    @Test
    fun theStyleIsUnknownBeforeTheLoad() {
        assertNull(preferences.style.value)
    }

    @Test
    fun anEmptyStoreLoadsTheDefaults() = runTest {
        preferences.load()

        assertEquals(ReadingStyle.Default, preferences.style.value)
    }

    @Test
    fun loadsTheStoredStyle() = runTest {
        settings.stored["reading.theme"] = "sepia"
        settings.stored["reading.font_size"] = "26"
        settings.stored["reading.line_spacing"] = "wide"

        preferences.load()

        assertEquals(
            ReadingStyle(ReadingTheme.SEPIA, ReadingFontStep.SP26, ReadingLineSpacing.WIDE),
            preferences.style.value
        )
    }

    @Test
    fun anUnknownCodeKeepsTheDefaultOfThatField() = runTest {
        settings.stored["reading.theme"] = "neon"
        settings.stored["reading.font_size"] = "30"

        preferences.load()

        assertEquals(
            ReadingStyle(ReadingTheme.LIGHT, ReadingFontStep.SP30, ReadingLineSpacing.NORMAL),
            preferences.style.value
        )
    }

    @Test
    fun aFailedReadGivesTheDefaultsAndLogsTheCode() = runTest {
        settings.failReads = true

        preferences.load()

        assertEquals(ReadingStyle.Default, preferences.style.value)
        val entry = sink.entries.single()
        assertEquals(LogLevel.WARN, entry.level)
        assertTrue(entry.text.contains("code=storage"))
    }

    @Test
    fun loadRunsOnce() = runTest {
        preferences.load()
        val reads = settings.reads
        preferences.load()

        assertEquals(reads, settings.reads)
    }

    @Test
    fun settersSaveAndShowTheChoice() = runTest {
        preferences.load()

        assertTrue(preferences.setTheme(ReadingTheme.DARK))
        assertTrue(preferences.setFontStep(ReadingFontStep.SP22))
        assertTrue(preferences.setLineSpacing(ReadingLineSpacing.TIGHT))

        assertEquals(
            ReadingStyle(ReadingTheme.DARK, ReadingFontStep.SP22, ReadingLineSpacing.TIGHT),
            preferences.style.value
        )
        assertEquals("dark", settings.stored["reading.theme"])
        assertEquals("22", settings.stored["reading.font_size"])
        assertEquals("tight", settings.stored["reading.line_spacing"])
    }

    @Test
    fun aSetterBeforeTheLoadStartsFromTheDefaults() = runTest {
        preferences.setTheme(ReadingTheme.SEPIA)

        assertEquals(ReadingStyle.Default.copy(theme = ReadingTheme.SEPIA), preferences.style.value)
    }

    @Test
    fun aNewProcessSeesTheSavedStyle() = runTest {
        preferences.load()
        preferences.setTheme(ReadingTheme.SEPIA)

        val restarted = ReadingPreferences(settings, RedactingLogger(RecordingLogSink()))
        restarted.load()

        assertEquals(ReadingTheme.SEPIA, restarted.style.value?.theme)
    }

    @Test
    fun aFailedWriteRevertsTheChoiceAndReturnsFalse() = runTest {
        preferences.load()
        settings.failWrites = true

        assertFalse(preferences.setFontStep(ReadingFontStep.SP30))

        assertEquals(ReadingStyle.Default, preferences.style.value)
        assertEquals(LogLevel.WARN, sink.entries.single().level)
        assertTrue(sink.entries.single().text.contains("code=storage"))
    }

    @Test
    fun theChoiceShowsBeforeTheWriteEnds() = runTest(UnconfinedTestDispatcher()) {
        val gate = CompletableDeferred<Unit>()
        val gated = ReadingPreferences(GatedSettings(gate), RedactingLogger(sink))
        gated.load()

        val call = launch { gated.setTheme(ReadingTheme.DARK) }

        assertEquals(ReadingTheme.DARK, gated.style.value?.theme)
        gate.complete(Unit)
        call.join()
    }

    @Test
    fun aFailedWriteDoesNotOverwriteANewerChoice() = runTest(UnconfinedTestDispatcher()) {
        val gate = CompletableDeferred<Unit>()
        val store = GatedSettings(gate)
        val gated = ReadingPreferences(store, RedactingLogger(sink))
        gated.load()
        var first: Boolean? = null
        var second: Boolean? = null
        val one = launch { first = gated.setTheme(ReadingTheme.DARK) }
        val two = launch { second = gated.setTheme(ReadingTheme.SEPIA) }

        gate.complete(Unit)
        one.join()
        two.join()

        assertEquals(false, first)
        assertEquals(true, second)
        assertEquals(ReadingTheme.SEPIA, gated.style.value?.theme)
        assertEquals("sepia", store.stored["reading.theme"])
    }

    @Test
    fun aSetterBeforeTheLoadKeepsTheOtherStoredFields() = runTest {
        settings.stored["reading.theme"] = "sepia"
        settings.stored["reading.font_size"] = "26"

        preferences.setLineSpacing(ReadingLineSpacing.WIDE)

        assertEquals(
            ReadingStyle(ReadingTheme.SEPIA, ReadingFontStep.SP26, ReadingLineSpacing.WIDE),
            preferences.style.value
        )
    }

    @Test
    fun aChoiceAfterAFailedReadIsStillSavedAndShown() = runTest {
        settings.failReads = true
        preferences.load()
        settings.failReads = false

        val saved = preferences.setTheme(ReadingTheme.DARK)

        assertTrue(saved)
        assertEquals(ReadingTheme.DARK, preferences.style.value?.theme)
        assertEquals("dark", settings.stored["reading.theme"])
    }
}
