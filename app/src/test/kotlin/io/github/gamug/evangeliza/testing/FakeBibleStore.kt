package io.github.gamug.evangeliza.testing

import io.github.gamug.evangeliza.core.text.TextNormalizer
import io.github.gamug.evangeliza.domain.bible.BibleStore
import io.github.gamug.evangeliza.domain.bible.BookRecord
import io.github.gamug.evangeliza.domain.bible.VerseRecord
import io.github.gamug.evangeliza.domain.bible.VersionRecord
import io.github.gamug.evangeliza.domain.bible.VersionWriter

/** Test helper: the committed content of one version. */
data class StoredVersion(
    val record: VersionRecord,
    val books: List<BookRecord>,
    val verses: List<VerseRecord>
)

/** Test helper: an in-memory store that keeps a version only when its whole write succeeds. */
class FakeBibleStore : BibleStore {
    val stored = mutableMapOf<String, StoredVersion>()
    val states = mutableMapOf<String, Int>()
    val batchSizes = mutableListOf<Int>()
    var finalized = 0

    /** Runs before each batch of verses; throw or delay here to inject a failure. */
    var beforeVerses: suspend (code: String) -> Unit = {}

    override suspend fun versionStates(): Map<String, Int> = states.toMap()

    override suspend fun replaceVersion(
        code: String,
        write: suspend VersionWriter.() -> VersionRecord
    ) {
        val books = mutableListOf<BookRecord>()
        val verses = mutableListOf<VerseRecord>()
        val writer = object : VersionWriter {
            override suspend fun addVerses(batch: List<VerseRecord>) {
                beforeVerses(code)
                batchSizes += batch.size
                verses.addAll(batch)
            }

            override suspend fun addBooks(added: List<BookRecord>) {
                books.addAll(added)
            }
        }
        val record = writer.write()
        stored[code] = StoredVersion(record, books, verses)
        states[code] = TextNormalizer.NORMALIZATION_VERSION
    }

    override suspend fun finalizeImport() {
        finalized++
    }
}
