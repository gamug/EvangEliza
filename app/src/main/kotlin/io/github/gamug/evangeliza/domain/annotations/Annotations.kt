package io.github.gamug.evangeliza.domain.annotations

/** Domain layer: everything the screens do with bookmarks, highlights and notes. */
class Annotations(
    val chapter: GetChapterAnnotations,
    val bookmarks: Bookmarks,
    val highlights: Highlights,
    val notes: Notes,
    val list: ListAnnotations
)
