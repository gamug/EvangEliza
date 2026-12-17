package io.github.gamug.evangeliza.data.versions

import io.github.gamug.evangeliza.data.db.DatabaseFactory
import io.github.gamug.evangeliza.data.db.entities.BibleBookEntity
import io.github.gamug.evangeliza.data.db.entities.BibleVersionEntity
import io.github.gamug.evangeliza.data.db.entities.VerseEntity
import io.github.gamug.evangeliza.domain.DomainException
import io.github.gamug.evangeliza.domain.ErrorCode
import io.github.gamug.evangeliza.domain.bible.Coverage
import io.github.gamug.evangeliza.domain.reading.VersionInfo
import io.github.gamug.evangeliza.domain.versions.CheckVersionData
import io.github.gamug.evangeliza.domain.versions.InstalledVersion
import io.github.gamug.evangeliza.domain.versions.VersionIntegrity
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

    @Test
    fun aWholeImportMatchesItsRecord() = runBlocking {
        importNewTestament("a")

        val integrity = repository.integrity("a")

        assertEquals(
            VersionIntegrity(
                Coverage.NEW_TESTAMENT,
                recordedVerseCount = 27,
                storedVerseCount = 27,
                bookNumbers = Coverage.NEW_TESTAMENT.books.toList()
            ),
            integrity
        )
        CheckVersionData(repository)("a")
    }

    @Test
    fun aDeletedVerseShowsOneLessThanRecorded() {
        runBlocking { importNewTestament("a") }
        database.openHelper.writableDatabase
            .execSQL("DELETE FROM verse WHERE version_code = 'a' AND book = 66")

        val integrity = runBlocking { repository.integrity("a") }

        assertEquals(26, integrity?.storedVerseCount)
        assertEquals(27, integrity?.recordedVerseCount)
        val thrown = assertThrows(DomainException::class.java) {
            runBlocking { CheckVersionData(repository)("a") }
        }
        assertEquals(ErrorCode.DATA_DAMAGED, thrown.code)
    }

    @Test
    fun aDeletedBookRowIsNotTheCoverage() {
        runBlocking { importNewTestament("a") }
        database.openHelper.writableDatabase
            .execSQL("DELETE FROM bible_book WHERE version_code = 'a' AND book_number = 66")

        val integrity = runBlocking { repository.integrity("a") }

        assertEquals((40..65).toList(), integrity?.bookNumbers)
        val thrown = assertThrows(DomainException::class.java) {
            runBlocking { CheckVersionData(repository)("a") }
        }
        assertEquals(ErrorCode.DATA_DAMAGED, thrown.code)
    }

    @Test
    fun aCodeNeverImportedHasNoRecord() = runBlocking {
        assertNull(repository.integrity("a"))
    }

    // An invented New Testament: one verse in each of its 27 books.
    private suspend fun importNewTestament(code: String) {
        dao.insertVersion(version(code, "new_testament", "Nota").copy(verseCount = 27))
        dao.insertBooks(
            Coverage.NEW_TESTAMENT.books.map {
                BibleBookEntity(code, it, "Libro inventado $it", "new", chapterCount = 1)
            }
        )
        dao.insertVerses(
            Coverage.NEW_TESTAMENT.books.map {
                VerseEntity(
                    versionCode = code,
                    book = it,
                    chapter = 1,
                    verse = 1,
                    verseId = "$it-1-1",
                    text = "Frase inventada $it",
                    normalizedText = "frase inventada $it"
                )
            }
        )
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
