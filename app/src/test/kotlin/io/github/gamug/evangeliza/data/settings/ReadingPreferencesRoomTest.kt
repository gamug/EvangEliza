package io.github.gamug.evangeliza.data.settings

import io.github.gamug.evangeliza.data.db.DatabaseFactory
import io.github.gamug.evangeliza.domain.RedactingLogger
import io.github.gamug.evangeliza.domain.settings.ReadingFontStep
import io.github.gamug.evangeliza.domain.settings.ReadingLineSpacing
import io.github.gamug.evangeliza.domain.settings.ReadingPreferences
import io.github.gamug.evangeliza.domain.settings.ReadingStyle
import io.github.gamug.evangeliza.domain.settings.ReadingTheme
import io.github.gamug.evangeliza.testing.RecordingLogSink
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class ReadingPreferencesRoomTest {
    private val database = DatabaseFactory.inMemory(RuntimeEnvironment.getApplication())
    private val repository = RoomSettingsRepository(database)

    @After
    fun closeDatabase() {
        database.close()
    }

    private fun preferences() = ReadingPreferences(repository, RedactingLogger(RecordingLogSink()))

    @Test
    fun anEmptyDatabaseLoadsTheDefaults() = runBlocking {
        val preferences = preferences()

        preferences.load()

        assertEquals(ReadingStyle.Default, preferences.style.value)
    }

    @Test
    fun theChoicesSurviveANewInstance() = runBlocking {
        val first = preferences()
        first.load()
        first.setTheme(ReadingTheme.SEPIA)
        first.setFontStep(ReadingFontStep.SP22)
        first.setLineSpacing(ReadingLineSpacing.WIDE)

        val second = preferences()
        second.load()

        assertEquals(
            ReadingStyle(ReadingTheme.SEPIA, ReadingFontStep.SP22, ReadingLineSpacing.WIDE),
            second.style.value
        )
    }
}
