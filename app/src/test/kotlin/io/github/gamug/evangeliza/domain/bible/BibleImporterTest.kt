package io.github.gamug.evangeliza.domain.bible

import io.github.gamug.evangeliza.core.text.TextNormalizer
import io.github.gamug.evangeliza.domain.DomainException
import io.github.gamug.evangeliza.domain.ErrorCode
import io.github.gamug.evangeliza.domain.LogLevel
import io.github.gamug.evangeliza.domain.RedactingLogger
import io.github.gamug.evangeliza.testing.FakeBibleSource
import io.github.gamug.evangeliza.testing.FakeBibleStore
import io.github.gamug.evangeliza.testing.LICENSE_MARKER
import io.github.gamug.evangeliza.testing.RecordingLogSink
import io.github.gamug.evangeliza.testing.VERSE_MARKER
import io.github.gamug.evangeliza.testing.assetOf
import io.github.gamug.evangeliza.testing.bibleCsv
import java.io.IOException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

private const val FULL = "rvg_2004"
private const val OLD_FULL = "rv_1909"
private const val NEW_TESTAMENT = "rv_1858"

class BibleImporterTest {
    private val sink = RecordingLogSink()
    private val store = FakeBibleStore()
    private val files = mapOf(
        FULL to bibleCsv(1..66),
        OLD_FULL to bibleCsv(1..66),
        NEW_TESTAMENT to bibleCsv(40..66)
    )

    @After
    fun logsNeverCarryBibleText() {
        sink.entries.forEach {
            assertFalse(it.text.contains(VERSE_MARKER))
            assertFalse(it.text.contains(LICENSE_MARKER))
        }
    }

    private fun importer(source: BibleSource = FakeBibleSource(files)) =
        BibleImporter(source, store, RedactingLogger(sink), now = { 42L })

    private suspend fun run(source: BibleSource = FakeBibleSource(files)) =
        importer(source).importAll().toList()

    @Test
    fun importsEveryBundledVersionWithItsBooksAndNormalizedText() = runTest {
        val progress = run()

        assertEquals(
            ImportProgress.Done(listOf(FULL, OLD_FULL, NEW_TESTAMENT), emptyList(), emptyList()),
            progress.last()
        )
        assertEquals(listOf(FULL, OLD_FULL, NEW_TESTAMENT), store.stored.keys.toList())
        val newTestament = store.stored.getValue(NEW_TESTAMENT)
        assertEquals((40..66).toList(), newTestament.books.map { it.number })
        assertEquals("Reina Valera 1858", newTestament.record.name)
        assertEquals(Coverage.NEW_TESTAMENT, newTestament.record.coverage)
        assertEquals(LICENSE_MARKER, newTestament.record.licenseNote)
        assertEquals(27, newTestament.record.verseCount)
        assertEquals(
            assetOf(files.getValue(NEW_TESTAMENT)).sha256,
            newTestament.record.sourceSha256
        )
        assertEquals(42L, newTestament.record.importedAt)
        val verse = newTestament.verses.first()
        assertEquals("40-1-1", verse.id.toString())
        assertEquals("$VERSE_MARKER 1 de María.", verse.text)
        assertEquals("frase inventada 1 de maria", verse.normalizedText)
        assertEquals(1, store.finalized)
    }

    @Test
    fun writesInBatchesOfFiveHundredAndRecordsTheLastChapter() = runTest {
        run(FakeBibleSource(mapOf(NEW_TESTAMENT to bibleCsv(40..66, versesPerBook = 40))))

        assertEquals(listOf(500, 500, 80), store.batchSizes)
        assertEquals(1, store.stored.getValue(NEW_TESTAMENT).books.first().chapterCount)
    }

    @Test
    fun progressOnlyGoesUpAndEndsAtOneHundred() = runTest {
        val bundled = files.mapValues { (code, _) ->
            bibleCsv(if (code == NEW_TESTAMENT) 40..66 else 1..66, versesPerBook = 30)
        }

        val progress = run(FakeBibleSource(bundled))

        val percents = progress.mapNotNull {
            when (it) {
                is ImportProgress.Copying -> it.percent
                is ImportProgress.Preparing -> it.percent
                else -> null
            }
        }
        assertEquals(percents.sorted(), percents)
        assertEquals(0, percents.first())
        assertEquals(100, percents.last())
        assertTrue(progress.any { it is ImportProgress.Copying && it.percent in 1..79 })
        assertTrue(progress.filterIsInstance<ImportProgress.Copying>().all { it.percent <= 80 })
        assertEquals(ImportProgress.Preparing(80), progress[progress.size - 3])
    }

    @Test
    fun skipsAVersionThatIsCurrentAndImportsAnOlderOne() = runTest {
        store.states[FULL] = TextNormalizer.NORMALIZATION_VERSION
        store.states[OLD_FULL] = TextNormalizer.NORMALIZATION_VERSION - 1

        val progress = run()

        assertEquals(
            ImportProgress.Done(listOf(OLD_FULL, NEW_TESTAMENT), listOf(FULL), emptyList()),
            progress.last()
        )
        assertEquals(setOf(OLD_FULL, NEW_TESTAMENT), store.stored.keys)
    }

    @Test
    fun anOutdatedVersionIsImportedAgainWithTheOldSpellingMap() = runTest {
        store.states[NEW_TESTAMENT] = TextNormalizer.NORMALIZATION_VERSION - 1
        val csv = String(bibleCsv(40..66)).replace("$VERSE_MARKER 1 de", "$VERSE_MARKER zelo 1 de")
        val source = FakeBibleSource(mapOf(NEW_TESTAMENT to csv.toByteArray()))

        val progress = run(source)

        assertEquals(
            ImportProgress.Done(listOf(NEW_TESTAMENT), emptyList(), listOf(FULL, OLD_FULL)),
            progress.last()
        )
        assertEquals(
            "frase inventada celo 1 de maria",
            store.stored.getValue(NEW_TESTAMENT).verses.first().normalizedText
        )
    }

    @Test
    fun reportsOnlyDoneWhenNothingIsBundled() = runTest {
        val progress = run(FakeBibleSource(emptyMap()))

        assertEquals(
            listOf(
                ImportProgress.Done(
                    emptyList(),
                    emptyList(),
                    listOf(FULL, OLD_FULL, NEW_TESTAMENT)
                )
            ),
            progress
        )
        assertEquals(0, store.finalized)
    }

    @Test
    fun hashMismatchIsDamagedData() = runTest {
        val content = files.getValue(FULL)
        val declared = mapOf(FULL to assetOf(content).copy(sha256 = "0".repeat(64)))

        val progress = run(FakeBibleSource(mapOf(FULL to content), declared))

        assertEquals(ImportProgress.Failed(ErrorCode.DATA_DAMAGED, FULL), progress.last())
        assertTrue(store.stored.isEmpty())
    }

    @Test
    fun sizeMismatchIsDamagedData() = runTest {
        val content = files.getValue(FULL)
        val declared = mapOf(FULL to assetOf(content).copy(bytes = content.size + 1L))

        val progress = run(FakeBibleSource(mapOf(FULL to content), declared))

        assertEquals(ImportProgress.Failed(ErrorCode.DATA_DAMAGED, FULL), progress.last())
    }

    @Test
    fun missingBooksAreDamagedData() = runTest {
        val progress = run(FakeBibleSource(mapOf(FULL to bibleCsv(1..65))))

        assertEquals(ImportProgress.Failed(ErrorCode.DATA_DAMAGED, FULL), progress.last())
        assertTrue(store.stored.isEmpty())
    }

    @Test
    fun aCsvErrorIsDamagedDataAndTheLogHasTheLine() = runTest {
        val broken = bibleCsv(1..66) + "bad,row\n".toByteArray()

        val progress = run(FakeBibleSource(mapOf(FULL to broken)))

        assertEquals(ImportProgress.Failed(ErrorCode.DATA_DAMAGED, FULL), progress.last())
        val entry = sink.entries.single { it.level == LogLevel.ERROR }
        assertTrue(entry.text.contains("line=73"))
        assertTrue(entry.text.contains("reason=FIELD_COUNT"))
        assertTrue(entry.text.contains("errorCode=data_damaged"))
        assertTrue(entry.text.contains("runId="))
    }

    @Test
    fun anUnreadableAssetIsDamagedData() = runTest {
        val source = object : BibleSource {
            override fun manifest() = mapOf(FULL to assetOf(files.getValue(FULL)))

            override fun open(code: String) = throw IOException("unreadable")
        }

        assertEquals(
            ImportProgress.Failed(ErrorCode.DATA_DAMAGED, FULL),
            run(source).last()
        )
    }

    @Test
    fun aFullStorageStopsTheRunAndKeepsEarlierVersionsOnly() = runTest {
        store.beforeVerses = { code ->
            if (code == OLD_FULL) throw DomainException(ErrorCode.STORAGE_FULL, "no space")
        }

        val progress = run()

        assertEquals(ImportProgress.Failed(ErrorCode.STORAGE_FULL, OLD_FULL), progress.last())
        assertEquals(setOf(FULL), store.stored.keys)
        assertEquals(0, store.finalized)
    }

    @Test
    fun aVersionThatTakesTooLongTimesOut() = runTest {
        store.beforeVerses = { delay(121_000) }

        val progress = run()

        assertEquals(ImportProgress.Failed(ErrorCode.TIMEOUT, FULL), progress.last())
        assertTrue(store.stored.isEmpty())
    }

    @Test
    fun anUnexpectedErrorIsUnknown() = runTest {
        store.beforeVerses = { error("boom") }

        assertEquals(ImportProgress.Failed(ErrorCode.UNKNOWN, FULL), run().last())
    }

    @Test
    fun aVersionThatWasNotStoredIsDamagedData() = runTest {
        val forgetful = object : BibleStore by store {
            override suspend fun versionStates(): Map<String, Int> = emptyMap()
        }
        val importer =
            BibleImporter(FakeBibleSource(files), forgetful, RedactingLogger(sink))

        assertEquals(
            ImportProgress.Failed(ErrorCode.DATA_DAMAGED, null),
            importer.importAll().toList().last()
        )
    }
}
