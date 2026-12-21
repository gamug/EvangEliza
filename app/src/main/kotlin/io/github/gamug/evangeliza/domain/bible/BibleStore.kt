package io.github.gamug.evangeliza.domain.bible

import io.github.gamug.evangeliza.core.bible.Testament
import io.github.gamug.evangeliza.core.bible.VerseId

/** Domain layer: one verse to store; [text] is verbatim. */
data class VerseRecord(val id: VerseId, val text: String, val normalizedText: String)

/** Domain layer: one book of a version. */
data class BookRecord(
    val number: Int,
    val name: String,
    val testament: Testament,
    val chapterCount: Int
)

/** Domain layer: the row that marks a version as completely imported. */
data class VersionRecord(
    val code: String,
    val name: String,
    val coverage: Coverage,
    val licenseNote: String,
    val normalizationVersion: Int,
    val verseCount: Int,
    val sourceSha256: String,
    val importedAt: Long
)

/** Domain layer: receives the content of the version that is being replaced. */
interface VersionWriter {
    suspend fun addVerses(verses: List<VerseRecord>)

    suspend fun addBooks(books: List<BookRecord>)
}

/** Domain layer: storage of the imported versions. Failures are thrown as `DomainException`. */
interface BibleStore {
    /** The normalization version of each stored version, by version code. */
    suspend fun versionStates(): Map<String, Int>

    /**
     * Replaces the version [code] in one transaction: deletes it, runs [write], then stores the returned version row
     * last. Any failure leaves the stored data as it was.
     */
    suspend fun replaceVersion(code: String, write: suspend VersionWriter.() -> VersionRecord)

    /** Optimizes the storage after an import. */
    suspend fun finalizeImport()
}
