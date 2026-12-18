package io.github.gamug.evangeliza.data.annotations

import io.github.gamug.evangeliza.core.bible.VerseId
import io.github.gamug.evangeliza.data.db.NoteHeaderRow
import io.github.gamug.evangeliza.data.db.NoteListRow
import io.github.gamug.evangeliza.data.db.entities.HighlightEntity
import io.github.gamug.evangeliza.data.db.entities.HighlightLinkColumns
import io.github.gamug.evangeliza.data.db.entities.HighlightPlaceColumns
import io.github.gamug.evangeliza.data.db.entities.NoteEntity
import io.github.gamug.evangeliza.domain.annotations.ExactWords
import io.github.gamug.evangeliza.domain.annotations.HighlightColor
import io.github.gamug.evangeliza.domain.annotations.HighlightDraft
import io.github.gamug.evangeliza.domain.annotations.NoteHeader
import io.github.gamug.evangeliza.domain.annotations.NoteListing
import io.github.gamug.evangeliza.domain.annotations.Stamps
import io.github.gamug.evangeliza.domain.annotations.StoredHighlight
import io.github.gamug.evangeliza.domain.annotations.StoredNote
import io.github.gamug.evangeliza.domain.annotations.TextPoint
import io.github.gamug.evangeliza.domain.annotations.VerseRange

// Mapping between rows and the domain. A row that cannot be read gives null and is skipped; it is
// not an error.

internal fun verseIdOrNull(value: String): VerseId? =
    runCatching { VerseId.parse(value) }.getOrNull()

internal fun toStored(row: HighlightEntity): StoredHighlight? = runCatching {
    val place = row.place
    val verses = VerseRange(VerseId.parse(place.firstVerseId), VerseId.parse(place.lastVerseId))
    val exact = row.textHash?.let { hash ->
        ExactWords(
            place.versionCode,
            TextPoint(verses.first.verse, place.startOffset),
            TextPoint(verses.last.verse, place.endOffset),
            hash
        )
    }
    val color = requireNotNull(HighlightColor.fromCode(row.color)) { "unknown color" }
    StoredHighlight(
        row.id,
        HighlightDraft(verses, exact, color, row.link.noteId),
        Stamps(row.link.createdAt, row.link.updatedAt)
    )
}.getOrNull()

/** A highlight of whole verses has no version and no offsets. */
internal fun toEntity(highlight: StoredHighlight): HighlightEntity {
    val draft = highlight.draft
    val exact = draft.exact
    return HighlightEntity(
        id = highlight.id,
        place = HighlightPlaceColumns(
            versionCode = exact?.versionCode.orEmpty(),
            firstVerseId = draft.verses.first.toString(),
            startOffset = exact?.start?.offset ?: 0,
            lastVerseId = draft.verses.last.toString(),
            endOffset = exact?.end?.offset ?: 0
        ),
        textHash = exact?.textHash,
        color = draft.color.code,
        link = HighlightLinkColumns(
            draft.noteId,
            highlight.stamps.createdAt,
            highlight.stamps.updatedAt
        )
    )
}

internal fun toHeader(row: NoteHeaderRow): NoteHeader? = runCatching {
    val verses = VerseRange(VerseId.parse(row.firstVerseId), VerseId.parse(row.lastVerseId))
    NoteHeader(row.id, verses, row.updatedAt)
}.getOrNull()

internal fun toListing(row: NoteListRow): NoteListing? = runCatching {
    val verses = VerseRange(VerseId.parse(row.firstVerseId), VerseId.parse(row.lastVerseId))
    NoteListing(row.id, verses, row.snippet, row.updatedAt)
}.getOrNull()

internal fun toStoredNote(row: NoteEntity): StoredNote? = runCatching {
    val verses = VerseRange(VerseId.parse(row.firstVerseId), VerseId.parse(row.lastVerseId))
    StoredNote(row.id, verses, row.body, Stamps(row.stamps.createdAt, row.stamps.updatedAt))
}.getOrNull()
