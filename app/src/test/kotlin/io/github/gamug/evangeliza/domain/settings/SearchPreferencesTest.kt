package io.github.gamug.evangeliza.domain.settings

import io.github.gamug.evangeliza.domain.LogLevel
import io.github.gamug.evangeliza.domain.search.SearchLimits
import io.github.gamug.evangeliza.testing.FakeSettingsRepository
import io.github.gamug.evangeliza.testing.RecordingAppLogger
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchPreferencesTest {
    private val settings = FakeSettingsRepository()
    private val logger = RecordingAppLogger()
    private val preferences = SearchPreferences(settings, logger)
    private val key = SettingKeys.SearchMaxResultsKey.name

    @Test
    fun theDefaultIsFifteen() = runTest {
        assertEquals(15, SearchLimits.DEFAULT)
        assertEquals(15, preferences.maxResults())
    }

    @Test
    fun anOutOfRangeOrBrokenStoredValueGivesTheDefault() = runTest {
        for (stored in listOf("4", "31", "0", "-3", "abc", "")) {
            settings.stored[key] = stored
            assertEquals(stored, SearchLimits.DEFAULT, preferences.maxResults())
        }
    }

    @Test
    fun aFailedReadGivesTheDefaultAndLogsOnlyTheCode() = runTest {
        settings.stored[key] = "7"
        settings.failReads = true

        assertEquals(SearchLimits.DEFAULT, preferences.maxResults())
        val warning = logger.calls.single { it.level == LogLevel.WARN }
        assertEquals(mapOf<String, Any?>("code" to "STORAGE"), warning.fields)
    }

    @Test
    fun aSetValueRoundTripsIncludingTheEnds() = runTest {
        for (value in listOf(SearchLimits.MIN, 12, SearchLimits.MAX)) {
            assertTrue(preferences.setMaxResults(value))
            assertEquals(value, preferences.maxResults())
        }
    }

    @Test
    fun anOutOfRangeValueIsRejectedAndNothingIsWritten() = runTest {
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { preferences.setMaxResults(SearchLimits.MIN - 1) }
        }
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { preferences.setMaxResults(SearchLimits.MAX + 1) }
        }
        assertEquals(0, settings.writes)
    }

    @Test
    fun aFailedWriteReturnsFalse() = runTest {
        settings.failWrites = true

        assertFalse(preferences.setMaxResults(10))
    }

    @Test
    fun theKeyDecodesOnlyTheRange() {
        val decode = SettingKeys.SearchMaxResultsKey.decode
        assertEquals("search.max_results", key)
        assertNull(decode("4"))
        assertEquals(5, decode("5"))
        assertEquals(30, decode("30"))
        assertNull(decode("31"))
        assertNull(decode("x"))
    }
}
