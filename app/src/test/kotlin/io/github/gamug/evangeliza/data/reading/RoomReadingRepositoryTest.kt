package io.github.gamug.evangeliza.data.reading

import androidx.room.useWriterConnection
import io.github.gamug.evangeliza.core.bible.Testament
import io.github.gamug.evangeliza.core.bible.VerseId
import io.github.gamug.evangeliza.data.db.DatabaseFactory
import io.github.gamug.evangeliza.data.db.entities.BibleBookEntity
import io.github.gamug.evangeliza.data.db.entities.BibleVersionEntity
import io.github.gamug.evangeliza.data.db.entities.VerseEntity
import io.github.gamug.evangeliza.domain.DomainException
import io.github.gamug.evangeliza.domain.ErrorCode
import io.github.gamug.evangeliza.domain.bible.Coverage
import io.github.gamug.evangeliza.domain.reading.BookInfo
import io.github.gamug.evangeliza.domain.reading.ChapterRef
import io.github.gamug.evangeliza.domain.reading.Verse
import io.github.gamug.evangeliza.domain.reading.VersionInfo
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class RoomReadingRepositoryTest {
    private val database = DatabaseFactory.inMemory(RuntimeEnvironment.getApplication())
    private val dao = database.bibleDao()
    private val repository = RoomReadingRepository(database)

    @After
    fun closeDatabase() {
        database.close()
    }

    @Test
    fun mapsVersionsBooksAndVerses() = runBlocking {
        dao.insertVersion(version("a", "new_testament"))
        dao.insertBooks(listOf(book("a", 43, "new"), book("a", 1, "old")))
        dao.insertVerses(listOf(verse("a", 2), verse("a", 1)))
        val ref = ChapterRef(43, 3)

        assertEquals(
            listOf(VersionInfo("a", "Versión de prueba", Coverage.NEW_TESTAMENT)),
            repository.versions()
        )
        assertEquals(
            listOf(
                BookInfo(1, "Libro 1", Testament.OLD, 21),
                BookInfo(43, "Libro 43", Testament.NEW, 21)
            ),
            repository.books("a")
        )
        assertEquals(
            listOf(
                Verse(VerseId(43, 3, 1), "Frase inventada 1"),
                Verse(VerseId(43, 3, 2), "Frase inventada 2")
            ),
            repository.verses("a", ref)
        )
        assertEquals(2, repository.verseCount("a", ref))
    }

    @Test
    fun listsOnlyVersionsWithAVersionRow() = runBlocking {
        dao.insertVersion(version("a", "full"))

        assertEquals(listOf("a"), repository.versions().map { it.code })
        assertEquals(emptyList<BookInfo>(), repository.books("b"))
        assertEquals(emptyList<Verse>(), repository.verses("b", ChapterRef(1, 1)))
    }

    @Test
    fun verseTextsGivesTheTextOfTheIdsTheVersionHolds() = runBlocking {
        dao.insertVersion(version("a", "full"))
        dao.insertBooks(listOf(book("a", 43, "new")))
        dao.insertVerses(listOf(verse("a", 1), verse("a", 2)))

        val texts = repository.verseTexts(
            "a",
            listOf(VerseId(43, 3, 2), VerseId(43, 3, 9), VerseId(1, 1, 1), VerseId(43, 3, 2))
        )

        assertEquals(mapOf(VerseId(43, 3, 2) to "Frase inventada 2"), texts)
        assertEquals(
            emptyMap<VerseId, String>(),
            repository.verseTexts("b", listOf(VerseId(43, 3, 1)))
        )
        assertEquals(emptyMap<VerseId, String>(), repository.verseTexts("a", emptyList()))
    }

    @Test
    fun verseTextsAnswersMoreIdsThanOneQueryTakes() = runBlocking {
        dao.insertVersion(version("a", "full"))
        dao.insertBooks(listOf(book("a", 43, "new")))
        dao.insertVerses((1..450).map { verse("a", it) })

        val texts = repository.verseTexts("a", (1..450).map { VerseId(43, 3, it) })

        assertEquals(450, texts.size)
        assertEquals("Frase inventada 450", texts.getValue(VerseId(43, 3, 450)))
    }

    @Test
    fun anUnknownCoverageCodeIsDamagedData() {
        runBlocking { dao.insertVersion(version("a", "half")) }

        assertDamaged { repository.versions() }
    }

    @Test
    fun anUnknownTestamentCodeIsDamagedData() {
        runBlocking {
            dao.insertVersion(version("a", "full"))
            dao.insertBooks(listOf(book("a", 1, "other")))
        }

        assertDamaged { repository.books("a") }
    }

    @Test
    fun aSqliteFailureIsADomainFailure() {
        runBlocking {
            database.useWriterConnection { connection ->
                connection.usePrepared("DROP TABLE bible_version") { it.step() }
            }
        }

        val failure =
            assertThrows(DomainException::class.java) { runBlocking { repository.versions() } }

        assertEquals(ErrorCode.STORAGE, failure.code)
    }

    private fun assertDamaged(block: suspend () -> Unit) {
        val failure = assertThrows(DomainException::class.java) { runBlocking { block() } }

        assertEquals(ErrorCode.DATA_DAMAGED, failure.code)
    }

    private fun version(code: String, coverage: String) = BibleVersionEntity(
        code = code,
        name = "Versión de prueba",
        coverage = coverage,
        licenseNote = "Licencia inventada",
        normalizationVersion = 1,
        verseCount = 1,
        sourceSha256 = "00",
        importedAt = 0L
    )

    private fun book(code: String, number: Int, testament: String) =
        BibleBookEntity(code, number, "Libro $number", testament, chapterCount = 21)

    private fun verse(code: String, number: Int) = VerseEntity(
        versionCode = code,
        book = 43,
        chapter = 3,
        verse = number,
        verseId = "43-3-$number",
        text = "Frase inventada $number",
        normalizedText = "frase inventada $number"
    )
}
