package io.github.gamug.evangeliza.domain.reading

import io.github.gamug.evangeliza.domain.DomainException
import io.github.gamug.evangeliza.domain.ErrorCode

private const val PREVIEW_VERSES = 2

/** Domain layer: the text the reading settings show; [reference] names it, as in "Génesis 1:1-2". */
data class PreviewPassage(val verses: List<Verse>, val reference: String, val versionName: String)

/**
 * Domain layer: the first verses of chapter 1 of the first book of the version to read (S-19).
 * A version without text for that chapter is a `VALIDATION` failure.
 */
class GetPreviewPassage(
    private val repository: ReadingRepository,
    private val resolveVersion: ResolveReadingVersion
) {
    suspend operator fun invoke(): PreviewPassage {
        val version = resolveVersion()
        val book = repository.books(version.code).firstOrNull()
            ?: throw DomainException(ErrorCode.VALIDATION, "no book for the preview")
        val verses = repository.verses(version.code, ChapterRef(book.number, chapter = 1))
            .take(PREVIEW_VERSES)
            .ifEmpty { throw DomainException(ErrorCode.VALIDATION, "no text for the preview") }
        return PreviewPassage(
            verses = verses,
            reference = passageReference(book.name, chapter = 1, runs = listOf(1..verses.size)),
            versionName = version.name
        )
    }
}
