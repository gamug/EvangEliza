package io.github.gamug.evangeliza.domain.reading

/** Domain layer: where a reader stopped; [verse] is null for the whole chapter, otherwise 1 or more. */
data class ReadingPlace(val versionCode: String, val ref: ChapterRef, val verse: Int?) {
    init {
        require(verse == null || verse >= 1) { "verse out of range: $verse" }
    }
}

/** Domain layer: a place and the time it was shown, in epoch milliseconds. */
data class ReadingVisit(val place: ReadingPlace, val visitedAt: Long)

/** Domain layer: the last position and the history. Failures are thrown as `DomainException`. */
interface ReadingProgressRepository {
    /** The stored position; null when none was saved. */
    suspend fun lastPosition(): ReadingPlace?

    /**
     * In one transaction: saves [visit] as the position, replaces the history entries of the same
     * chapter by it and keeps only the newest [historyLimit] entries.
     */
    suspend fun record(visit: ReadingVisit, historyLimit: Int)

    /** The newest [limit] history entries, newest first; entries that cannot be decoded are skipped. */
    suspend fun history(limit: Int): List<ReadingVisit>
}
