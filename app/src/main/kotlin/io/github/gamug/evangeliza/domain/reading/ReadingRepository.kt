package io.github.gamug.evangeliza.domain.reading

/** Domain layer: read access to stored versions. Failures are thrown as `DomainException`. */
interface ReadingRepository {
    /** Only the versions that were completely imported. */
    suspend fun versions(): List<VersionInfo>

    /** The books of a version, ordered by book number. */
    suspend fun books(versionCode: String): List<BookInfo>

    /** The verses of a chapter in verse order; empty when the version does not hold it. */
    suspend fun verses(versionCode: String, ref: ChapterRef): List<Verse>

    suspend fun verseCount(versionCode: String, ref: ChapterRef): Int
}
