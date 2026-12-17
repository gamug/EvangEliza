package io.github.gamug.evangeliza.data.settings

import io.github.gamug.evangeliza.data.db.DatabaseFactory
import io.github.gamug.evangeliza.domain.RedactingLogger
import io.github.gamug.evangeliza.domain.settings.ActiveVersion
import io.github.gamug.evangeliza.testing.RecordingLogSink
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class ActiveVersionRoomTest {
    private val database = DatabaseFactory.inMemory(RuntimeEnvironment.getApplication())
    private val repository = RoomSettingsRepository(database)

    @After
    fun closeDatabase() {
        database.close()
    }

    private fun active() = ActiveVersion(repository, RedactingLogger(RecordingLogSink()))

    @Test
    fun anEmptyDatabaseHasNoChoice() = runBlocking {
        assertNull(active().current())
    }

    // AC-FR006-02: the choice survives a restart.
    @Test
    fun theChoiceSurvivesANewInstance() = runBlocking {
        assertEquals(true, active().select("rv_1909"))

        assertEquals("rv_1909", active().current())
    }
}
