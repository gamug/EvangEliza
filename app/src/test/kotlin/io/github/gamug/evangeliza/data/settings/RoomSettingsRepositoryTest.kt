package io.github.gamug.evangeliza.data.settings

import androidx.room.useWriterConnection
import io.github.gamug.evangeliza.data.db.DatabaseFactory
import io.github.gamug.evangeliza.domain.DomainException
import io.github.gamug.evangeliza.domain.ErrorCode
import io.github.gamug.evangeliza.domain.settings.SettingKeys
import io.github.gamug.evangeliza.domain.settings.TabsCardState
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class RoomSettingsRepositoryTest {
    private val database = DatabaseFactory.inMemory(RuntimeEnvironment.getApplication())
    private val repository = RoomSettingsRepository(database)

    @After
    fun closeDatabase() {
        database.close()
    }

    @Test
    fun anAbsentKeyIsNull() = runBlocking {
        assertNull(repository.get(SettingKeys.TabsCard))
    }

    @Test
    fun storesAndReadsAValue() = runBlocking {
        repository.set(SettingKeys.TabsCard, TabsCardState.PENDING)

        assertEquals(TabsCardState.PENDING, repository.get(SettingKeys.TabsCard))
    }

    @Test
    fun aSecondWriteOverwrites() = runBlocking {
        repository.set(SettingKeys.TabsCard, TabsCardState.PENDING)
        repository.set(SettingKeys.TabsCard, TabsCardState.DISMISSED)

        assertEquals(TabsCardState.DISMISSED, repository.get(SettingKeys.TabsCard))
    }

    @Test
    fun anUnknownStoredValueIsNull() = runBlocking {
        database.settingDao().put(SettingKeys.TabsCard.name, "something else")

        assertNull(repository.get(SettingKeys.TabsCard))
    }

    @Test
    fun aFailedQueryIsADomainFailure() {
        dropSettingTable()

        val read = assertThrows(DomainException::class.java) {
            runBlocking { repository.get(SettingKeys.TabsCard) }
        }
        val write = assertThrows(DomainException::class.java) {
            runBlocking { repository.set(SettingKeys.TabsCard, TabsCardState.PENDING) }
        }

        assertEquals(ErrorCode.STORAGE, read.code)
        assertEquals(ErrorCode.STORAGE, write.code)
    }

    private fun dropSettingTable() = runBlocking {
        database.useWriterConnection { connection ->
            connection.usePrepared("DROP TABLE setting") { it.step() }
        }
    }
}
