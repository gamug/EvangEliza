package io.github.gamug.evangeliza.domain.annotations

import io.github.gamug.evangeliza.core.bible.VerseId

/** Domain layer: a stored bookmark. */
data class StoredBookmark(val verse: VerseId, val createdAt: Long)
