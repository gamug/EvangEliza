package io.github.gamug.evangeliza.data.bible

import androidx.room.useWriterConnection
import io.github.gamug.evangeliza.core.bible.Testament
import io.github.gamug.evangeliza.core.bible.VerseId
import io.github.gamug.evangeliza.data.db.DatabaseFactory
import io.github.gamug.evangeliza.domain.DomainException
import io.github.gamug.evangeliza.domain.ErrorCode
import io.github.gamug.evangeliza.domain.RedactingLogger
import io.github.gamug.evangeliza.domain.bible.BibleImporter
import io.github.gamug.evangeliza.domain.bible.BookRecord
import io.github.gamug.evangeliza.domain.bible.Coverage
import io.github.gamug.evangeliza.domain.bible.ImportProgress
import io.github.gamug.evangeliza.domain.bible.VerseRecord
import io.github.gamug.evangeliza.domain.bible.VersionRecord
import io.github.gamug.evangeliza.testing.FakeBibleSource
import io.github.gamug.evangeliza.testing.RecordingLogSink
import io.github.gamug.evangeliza.testing.bibleCsv
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

// A file database, as in the app: the in-memory one hides what stays on a connection after a failure.
@RunWith(RobolectricTestRunner::class)
class RoomBibleStoreTest {
    private val context = RuntimeEnvironment.getApplication()
    private var database = DatabaseFactory.build(context)
    private val store = RoomBibleStore(database)

    @After
    fun closeDatabase() {
        database.close()
    }

    @Test
    fun storesAVersionWithItsRowLast() = runBlocking {
        write("a", verses = 2)
        store.finalizeImport()

        assertEquals(mapOf("a" to 1), store.versionStates())
        val verses = database.bibleDao().chapter("a", 1, 1)
        assertEquals(listOf("1-1-1", "1-1-2"), verses.map { it.verseId })
        assertEquals("old", database.bibleDao().books("a").single().testament)
    }

    @Test
    fun aFailureInTheMiddleRollsBackThatVersionOnly() = runBlocking {
        write("a", verses = 1)
        write("b", verses = 2)

        assertThrows(IllegalStateException::class.java) {
            runBlocking {
                store.replaceVersion("b") {
                    addVerses(listOf(verse(1)))
                    error("injected")
                }
            }
        }

        assertEquals(setOf("a", "b"), store.versionStates().keys)
        assertEquals(1, database.bibleDao().countVerses("a"))
        assertEquals(2, database.bibleDao().countVerses("b"))
    }

    @Test
    fun aCancellationRollsBack() = runBlocking {
        assertThrows(CancellationException::class.java) {
            runBlocking {
                store.replaceVersion("a") {
                    addVerses(listOf(verse(1)))
                    throw CancellationException("stop")
                }
            }
        }

        assertEquals(0, database.bibleDao().countVerses("a"))
        write("a", verses = 1)
    }

    // The failure of TASK-048: without an explicit rollback the connection would stay in the
    // transaction and every later transaction would fail.
    @Test
    fun aBrokenForeignKeyRollsBackAndLeavesTheConnectionUsable() = runBlocking {
        val error = assertThrows(DomainException::class.java) {
            runBlocking {
                store.replaceVersion("a") {
                    addVerses(listOf(verse(1)))
                    record("other", verses = 1)
                }
            }
        }

        assertEquals(ErrorCode.DATA_DAMAGED, error.code)
        assertEquals(emptyMap<String, Int>(), store.versionStates())
        write("a", verses = 1)
        database.close()
        database = DatabaseFactory.build(context)
        assertEquals(1, database.bibleDao().countVerses("a"))
        assertEquals(listOf("a"), database.bibleDao().versionStates().map { it.code })
    }

    @Test
    fun aConstraintViolationIsDamagedData() {
        val error = assertThrows(DomainException::class.java) {
            runBlocking {
                store.replaceVersion("a") {
                    addVerses(listOf(verse(1), verse(1)))
                    record("a", verses = 2)
                }
            }
        }

        assertEquals(ErrorCode.DATA_DAMAGED, error.code)
    }

    @Test
    fun aFullDatabaseIsStorageFull() = runBlocking {
        write("a", verses = 1)
        val error = assertThrows(DomainException::class.java) {
            runBlocking {
                store.replaceVersion("b") {
                    capDatabaseAtItsCurrentSize()
                    addVerses((1..5_000).map { verse(it) })
                    record("b", verses = 5_000)
                }
            }
        }

        assertEquals(ErrorCode.STORAGE_FULL, error.code)
        assertEquals(setOf("a"), store.versionStates().keys)
    }

    @Test
    fun aClosedTableIsAStorageError() {
        database.openHelper.writableDatabase.execSQL("DROP TABLE bible_version")

        val error = assertThrows(DomainException::class.java) {
            runBlocking { store.versionStates() }
        }

        assertEquals(ErrorCode.STORAGE, error.code)
    }

    @Test
    fun replacingAVersionLeavesUserTablesUntouched() = runBlocking {
        write("a", verses = 2)
        database.openHelper.writableDatabase.execSQL(
            "INSERT INTO bookmark (verse_id, created_at) VALUES ('1-1-2', 1)"
        )

        write("a", verses = 1)

        assertEquals(1, database.bibleDao().countVerses("a"))
        val count = database.openHelper.readableDatabase
            .query("SELECT COUNT(*) FROM bookmark")
            .use {
                it.moveToFirst()
                it.getInt(0)
            }
        assertEquals(1, count)
    }

    @Test
    fun importsBundledFilesAndSkipsThemOnTheNextLaunch() = runBlocking {
        val source = FakeBibleSource(
            mapOf("rvg_2004" to bibleCsv(1..66), "rv_1858" to bibleCsv(40..66))
        )
        val importer = BibleImporter(source, store, RedactingLogger(RecordingLogSink()))

        val first = importer.importAll().toList().last()
        val second = importer.importAll().toList().last()

        val versions = listOf("rvg_2004", "rv_1858")
        val missing = listOf("rv_1909")
        assertEquals(ImportProgress.Done(versions, emptyList(), missing), first)
        assertEquals(ImportProgress.Done(emptyList(), versions, missing), second)
        assertEquals(66, database.bibleDao().countVerses("rvg_2004"))
        assertEquals(27, database.bibleDao().books("rv_1858").size)
    }

    // Run inside the transaction, so that the limit applies to the connection that writes.
    private suspend fun capDatabaseAtItsCurrentSize() {
        database.useWriterConnection { connection ->
            val pages = connection.usePrepared("PRAGMA page_count") {
                it.step()
                it.getLong(0)
            }
            connection.usePrepared("PRAGMA max_page_count = $pages") { it.step() }
        }
    }

    private suspend fun write(code: String, verses: Int) {
        store.replaceVersion(code) {
            addVerses((1..verses).map { verse(it) })
            addBooks(listOf(BookRecord(1, "Libro de prueba", Testament.OLD, chapterCount = 1)))
            record(code, verses)
        }
    }

    private fun verse(number: Int) = VerseRecord(
        VerseId(1, 1, number),
        "Frase inventada número $number",
        "frase inventada numero $number"
    )

    private fun record(code: String, verses: Int) = VersionRecord(
        code = code,
        name = "Versión de prueba",
        coverage = Coverage.FULL,
        licenseNote = "Licencia inventada",
        normalizationVersion = 1,
        verseCount = verses,
        sourceSha256 = "00",
        importedAt = 0L
    )
}
