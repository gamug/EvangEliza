package io.github.gamug.evangeliza.data.versions

import io.github.gamug.evangeliza.data.db.DatabaseFactory
import io.github.gamug.evangeliza.data.db.entities.BibleVersionEntity
import io.github.gamug.evangeliza.domain.DomainException
import io.github.gamug.evangeliza.domain.ErrorCode
import io.github.gamug.evangeliza.domain.bible.Coverage
import io.github.gamug.evangeliza.domain.reading.VersionInfo
import io.github.gamug.evangeliza.domain.versions.InstalledVersion
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class RoomVersionRepositoryTest {
    private val database = DatabaseFactory.inMemory(RuntimeEnvironment.getApplication())
    private val dao = database.bibleDao()
    private val repository = RoomVersionRepository(database)

    @After
    fun closeDatabase() {
        database.close()
    }

    @Test
    fun givesTheNoteByteForByte() = runBlocking {
        // Invented, with blank lines, line ends, accents and edge spaces to keep.
        val note = "  Primera línea inventada.\n\nSegunda línea: ¿contacto?\r\n  "
        dao.insertVersion(version("a", "full", note))

        val installed = repository.installed()

        assertEquals(
            listOf(InstalledVersion(VersionInfo("a", "Versión de prueba", Coverage.FULL), note)),
            installed
        )
    }

    @Test
    fun mapsTheNewTestamentCoverage() = runBlocking {
        dao.insertVersion(version("a", "new_testament", "Nota"))

        assertEquals(Coverage.NEW_TESTAMENT, repository.installed().single().info.coverage)
    }

    @Test
    fun noVersionRowGivesAnEmptyList() = runBlocking {
        assertEquals(emptyList<InstalledVersion>(), repository.installed())
    }

    @Test
    fun anUnknownCoverageIsDamagedData() {
        runBlocking { dao.insertVersion(version("a", "everything", "Nota")) }

        val thrown = assertThrows(DomainException::class.java) {
            runBlocking { repository.installed() }
        }

        assertEquals(ErrorCode.DATA_DAMAGED, thrown.code)
    }

    private fun version(code: String, coverage: String, note: String) = BibleVersionEntity(
        code = code,
        name = "Versión de prueba",
        coverage = coverage,
        licenseNote = note,
        normalizationVersion = 1,
        verseCount = 1,
        sourceSha256 = "00",
        importedAt = 0L
    )
}
