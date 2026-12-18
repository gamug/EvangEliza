package io.github.gamug.evangeliza.domain.annotations

import io.github.gamug.evangeliza.core.bible.VerseId

private const val ADD = "add_bookmarks"
private const val REMOVE = "remove_bookmarks"

/** Domain layer: the bookmark actions (FR-011). */
class Bookmarks(private val repository: BookmarkRepository, private val writes: AnnotationWrites) {
    /** Bookmarks each of [ids]; all are stored, or none. */
    suspend fun add(ids: Collection<VerseId>): SaveResult<Unit> = if (ids.isEmpty()) {
        writes.rejected(ADD)
    } else {
        writes.save(ADD, mapOf("ids" to ids.size)) { at -> repository.add(ids, at) }
    }

    /** Removes the bookmarks of [ids]; all are removed, or none. */
    suspend fun remove(ids: Collection<VerseId>): SaveResult<Unit> = if (ids.isEmpty()) {
        writes.rejected(REMOVE)
    } else {
        writes.save(REMOVE, mapOf("ids" to ids.size)) { repository.remove(ids) }
    }
}
