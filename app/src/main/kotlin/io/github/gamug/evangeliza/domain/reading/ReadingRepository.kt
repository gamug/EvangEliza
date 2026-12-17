package io.github.gamug.evangeliza.domain.reading

import io.github.gamug.evangeliza.core.bible.VerseId

/** Domain layer: read access to stored versions. Failures are thrown as `DomainException`. */
interface ReadingRepository {
    /** Only the versions that were completely imported. */
    suspend fun versions(): List<VersionInfo>

    /** The books of a version, ordered by book number. */
    suspend fun books(versionCode: String): List<BookInfo>

    /** The verses of a chapter in verse order; empty when the version does not hold it. */
    suspend fun verses(versionCode: String, ref: ChapterRef): List<Verse>

    suspend fun verseCount(versionCode: String, ref: ChapterRef): Int

    /** The text of each of [ids] that the version holds; the others are absent from the map. */
    suspend fun verseTexts(versionCode: String, ids: Collection<VerseId>): Map<VerseId, String>
}
