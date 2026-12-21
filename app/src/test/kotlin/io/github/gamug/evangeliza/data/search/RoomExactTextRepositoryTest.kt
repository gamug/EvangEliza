package io.github.gamug.evangeliza.data.search

import io.github.gamug.evangeliza.core.bible.VerseId
import io.github.gamug.evangeliza.core.text.TextNormalizer
import io.github.gamug.evangeliza.data.db.DatabaseFactory
import io.github.gamug.evangeliza.data.db.entities.BibleVersionEntity
import io.github.gamug.evangeliza.data.db.entities.VerseEntity
import io.github.gamug.evangeliza.domain.search.SearchExactText
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class RoomExactTextRepositoryTest {
    private val database = DatabaseFactory.inMemory(RuntimeEnvironment.getApplication())
    private val dao = database.bibleDao()
    private val repository = RoomExactTextRepository(database)
    private val search = SearchExactText(repository)

    @After
    fun closeDatabase() {
        database.close()
    }

    @Test
    fun findsTheVerseWithAnySpellingOfTheQuery() = runBlocking {
        store("a", 1, 1, "Y Jesús lloró.")
        store("a", 1, 2, "Jesús calló")
        store("a", 1, 3, "El pueblo lloró")

        for (query in listOf("Jesús lloró", "JESUS LLORO", "jesus lloro", "lloro jesus")) {
            assertEquals(query, listOf(VerseId(1, 1, 1)), ids(query))
        }
    }

    @Test
    fun accentsAndCaseDoNotMatter() = runBlocking {
        store("a", 1, 1, "Fué al templo")
        store("a", 1, 2, "Dijo á ellos")

        assertEquals(listOf(VerseId(1, 1, 1)), ids("fué"))
        assertEquals(ids("fué"), ids("fue"))
        assertEquals(listOf(VerseId(1, 1, 2)), ids("á"))
        assertEquals(ids("á"), ids("a"))
    }

    @Test
    fun onlyWholeWordsMatch() = runBlocking {
        store("a", 1, 1, "El amorreo vino")
        store("a", 1, 2, "El amor vino")

        assertEquals(listOf(VerseId(1, 1, 2)), ids("amor"))
    }

    @Test
    fun anotherVersionIsNeverReturned() = runBlocking {
        store("a", 1, 1, "Luz del día")
        store("b", 1, 1, "Luz del día")

        assertEquals(1, search("a", "luz").matches.size)
        assertEquals("a", search("a", "luz").matches.single().versionCode)
    }

    @Test
    fun resultsComeInBibleOrderWhateverTheInsertOrder() = runBlocking {
        store("a", 2, 1, "luz")
        store("a", 1, 2, "luz")
        store("a", 1, 1, "luz")
        store("a", 1, 10, "luz")

        assertEquals(
            listOf(VerseId(1, 1, 1), VerseId(1, 1, 2), VerseId(1, 1, 10), VerseId(2, 1, 1)),
            ids("luz")
        )
    }

    @Test
    fun limitIsRespectedAndCutOffIsReported() = runBlocking {
        for (verse in 1..5) store("a", 1, verse, "luz $verse")

        val result = search("a", "luz", 3)

        assertEquals(3, result.matches.size)
        assertEquals(true, result.cutOff)
        assertEquals(false, search("a", "luz", 5).cutOff)
    }

    @Test
    fun marksPointIntoTheVerbatimText() = runBlocking {
        store("a", 1, 1, "Y Jesús lloró.")

        val match = search("a", "jesus").matches.single()

        assertEquals(
            "Jesús",
            match.text.substring(match.marks.single().start, match.marks.single().end)
        )
    }

    private suspend fun ids(query: String) = search("a", query).matches.map { it.id }

    private suspend fun store(code: String, book: Int, chapter: Int, verse: Int, text: String) {
        if (dao.versionStates().none { it.code == code }) dao.insertVersion(version(code))
        dao.insertVerses(
            listOf(
                VerseEntity(
                    versionCode = code,
                    book = book,
                    chapter = chapter,
                    verse = verse,
                    verseId = "$book-$chapter-$verse",
                    text = text,
                    normalizedText = TextNormalizer.normalize(text)
                )
            )
        )
    }

    private suspend fun store(code: String, book: Int, verse: Int, text: String) =
        store(code, book, 1, verse, text)

    private fun version(code: String) = BibleVersionEntity(
        code = code,
        name = "Versión de prueba",
        coverage = "full",
        licenseNote = "Licencia inventada",
        normalizationVersion = TextNormalizer.NORMALIZATION_VERSION,
        verseCount = 1,
        sourceSha256 = "00",
        importedAt = 0L
    )
}
