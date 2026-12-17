package io.github.gamug.evangeliza.domain.versions

import io.github.gamug.evangeliza.domain.reading.ReadingProgress
import io.github.gamug.evangeliza.domain.reading.ReadingRepository
import io.github.gamug.evangeliza.domain.reading.ResolveStartChapter
import io.github.gamug.evangeliza.domain.reading.VersionInfo

/**
 * Domain layer: whether switching to [VersionInfo] moves the saved reading place to another
 * chapter, because the version lacks that book or chapter (AC-FR007-02).
 */
class ReadingMoves(repository: ReadingRepository, private val progress: ReadingProgress) {
    private val startChapter = ResolveStartChapter(repository, progress)

    suspend operator fun invoke(version: VersionInfo): Boolean {
        val saved = progress.lastPosition() ?: return false
        return startChapter.keep(version, saved).ref != saved.ref
    }
}
