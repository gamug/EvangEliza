package io.github.gamug.evangeliza.domain.bible

import io.github.gamug.evangeliza.core.bible.BibleCsvReader
import io.github.gamug.evangeliza.core.bible.BibleCsvRow
import io.github.gamug.evangeliza.core.bible.testamentOf
import io.github.gamug.evangeliza.core.text.TextNormalizer
import io.github.gamug.evangeliza.domain.DomainException
import io.github.gamug.evangeliza.domain.ErrorCode
import kotlin.coroutines.coroutineContext
import kotlinx.coroutines.ensureActive

private const val BATCH_SIZE = 500

/**
 * Domain layer: writes one bundled file into a [VersionWriter] and checks it against the manifest and the coverage
 * of the version. [onBytes] receives the number of bytes read so far after each batch.
 */
internal class VersionImport(
    private val version: BundledVersion,
    private val asset: BundledAsset,
    private val source: BibleSource,
    private val onBytes: suspend (Long) -> Unit
) {
    private val books = LinkedHashMap<Int, BookRecord>()

    var verseCount = 0
        private set

    suspend fun writeTo(writer: VersionWriter, importedAt: Long): VersionRecord {
        val stream = DigestingStream(source.open(version.code))
        val licenseNote = BibleCsvReader(stream, version.code).use { reader ->
            for (batch in reader.rows().chunked(BATCH_SIZE)) {
                coroutineContext.ensureActive()
                writer.addVerses(batch.map(::toRecord))
                verseCount += batch.size
                onBytes(stream.count)
            }
            reader.header.licenseNote
        }
        val sha256 = stream.sha256()
        if (stream.count != asset.bytes || sha256 != asset.sha256) damaged("manifest mismatch")
        if (books.keys != version.coverage.books.toSet()) damaged("wrong book coverage")
        writer.addBooks(books.values.toList())
        return VersionRecord(
            code = version.code,
            name = version.name,
            coverage = version.coverage,
            licenseNote = licenseNote,
            normalizationVersion = TextNormalizer.NORMALIZATION_VERSION,
            verseCount = verseCount,
            sourceSha256 = sha256,
            importedAt = importedAt
        )
    }

    private fun toRecord(row: BibleCsvRow): VerseRecord {
        val id = row.verseId
        // Rows are in strictly increasing order, so the last chapter seen is the highest one.
        books[id.book] = BookRecord(id.book, row.bookName, testamentOf(id.book), id.chapter)
        return VerseRecord(id, row.text, TextNormalizer.normalize(row.text))
    }

    private fun damaged(reason: String): Nothing =
        throw DomainException(ErrorCode.DATA_DAMAGED, "${version.code}: $reason")
}
