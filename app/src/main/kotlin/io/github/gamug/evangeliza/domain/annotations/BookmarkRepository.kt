package io.github.gamug.evangeliza.domain.annotations

import io.github.gamug.evangeliza.core.bible.VerseId
import io.github.gamug.evangeliza.domain.reading.ChapterRef

/** Domain layer: stored bookmarks. Failures are thrown as `DomainException`. */
interface BookmarkRepository {
    suspend fun inChapter(ref: ChapterRef): Set<VerseId>

    /** Adds the missing ones only; an existing bookmark keeps its creation time. */
    suspend fun add(ids: Collection<VerseId>, at: Long)

    suspend fun remove(ids: Collection<VerseId>)

    /** Every bookmark, newest first. */
    suspend fun all(): List<StoredBookmark>
}
