package io.github.gamug.evangeliza.domain.search

import io.github.gamug.evangeliza.core.bible.VerseId
import io.github.gamug.evangeliza.core.reference.ParsedReference
import io.github.gamug.evangeliza.core.text.WordSpan
import io.github.gamug.evangeliza.domain.AppLogger
import io.github.gamug.evangeliza.domain.DomainException
import io.github.gamug.evangeliza.domain.reading.ChapterRef
import io.github.gamug.evangeliza.domain.reading.ReadingRepository
import io.github.gamug.evangeliza.domain.reading.Verse
import io.github.gamug.evangeliza.domain.reading.VersionInfo
import io.github.gamug.evangeliza.domain.reading.passageReference
import io.github.gamug.evangeliza.domain.settings.SearchPreferences
import io.github.gamug.evangeliza.domain.warn
import kotlin.coroutines.cancellation.CancellationException

private const val TAG = "SearchBuscar"
private const val FIRST_VERSE = 1

/**
 * Domain layer (FR-013, FR-016, FR-038): the Buscar mode. A query that reads as a reference opens that passage
 * (FR-016); anything else is an exact word search. Works on the device only; never throws for a failed read.
 */
class SearchBuscar(
    private val resolve: ResolveReference,
    private val exact: SearchExactText,
    private val reading: ReadingRepository,
    private val preferences: SearchPreferences,
    private val logger: AppLogger
) {
    /** Throws [IllegalArgumentException] when [query] is blank. */
    suspend operator fun invoke(query: String, version: VersionInfo): BuscarResult {
        require(query.isNotBlank()) { "query must not be blank" }
        return try {
            search(query.trim(), version)
        } catch (e: CancellationException) {
            throw e
        } catch (e: DomainException) {
            logger.warn(TAG, "the search failed", mapOf("code" to e.code.name), e)
            BuscarResult.Failed(version)
        }
    }

    private suspend fun search(query: String, version: VersionInfo): BuscarResult {
        val limit = preferences.maxResults()
        return when (val match = resolve(query, version.code)) {
            is ReferenceMatch.Passage -> reference(version, match.ref, limit)

            is ReferenceMatch.BookNotInVersion ->
                BuscarResult.MissingReference(
                    version,
                    PassageTarget(match.book, match.chapter, null)
                )

            is ReferenceMatch.OutOfRange ->
                BuscarResult.MissingReference(
                    version,
                    PassageTarget(match.book, match.chapter, null)
                )

            ReferenceMatch.NotAReference -> words(version, query, limit)
        }
    }

    private suspend fun words(version: VersionInfo, query: String, limit: Int): BuscarResult {
        val found = exact(version.code, query, limit)
        if (found.tooManyWords) return BuscarResult.TooManyWords(version)
        val names = bookNames(version.code)
        val items = found.matches.map { item(names, it.id, it.text, it.marks, exactMatch = true) }
        return BuscarResult.Words(version, items, found.cutOff, limit)
    }

    private suspend fun reference(
        version: VersionInfo,
        ref: ParsedReference,
        limit: Int
    ): BuscarResult {
        val names = bookNames(version.code)
        val verses = versesOf(version.code, ref, limit + 1)
        val items = verses.take(limit).map {
            item(names, it.id, it.text, emptyList(), exactMatch = false)
        }
        val open = PassageTarget(ref.book, ref.chapter, ref.verseStart)
        return BuscarResult.Reference(version, open, items, verses.size > limit, limit)
    }

    private fun item(
        names: Map<Int, String>,
        id: VerseId,
        text: String,
        marks: List<WordSpan>,
        exactMatch: Boolean
    ): BuscarItem {
        val reference =
            passageReference(names[id.book].orEmpty(), id.chapter, listOf(id.verse..id.verse))
        return BuscarItem(id, reference, text, marks, exactMatch)
    }

    /** The verses of [ref] in Bible order, chapter by chapter, stopping once [max] are held. */
    private suspend fun versesOf(code: String, ref: ParsedReference, max: Int): List<Verse> {
        val lastChapter = ref.chapterEnd ?: ref.chapter
        val firstVerse = ref.verseStart ?: FIRST_VERSE
        val lastVerse = lastVerseOf(ref)
        val held = mutableListOf<Verse>()
        for (chapter in ref.chapter..lastChapter) {
            if (held.size >= max) break
            reading.verses(code, ChapterRef(ref.book, chapter)).filterTo(held) {
                (chapter > ref.chapter || it.id.verse >= firstVerse) &&
                    (chapter < lastChapter || lastVerse == null || it.id.verse <= lastVerse)
            }
        }
        return held.take(max)
    }

    /** The last verse wanted in the last chapter; null for up to the chapter's end. */
    private fun lastVerseOf(ref: ParsedReference): Int? {
        val single = ref.chapterEnd == null && ref.verseEnd == null
        return if (single) ref.verseStart else ref.verseEnd
    }

    private suspend fun bookNames(code: String): Map<Int, String> =
        reading.books(code).associate { it.number to it.name }
}
