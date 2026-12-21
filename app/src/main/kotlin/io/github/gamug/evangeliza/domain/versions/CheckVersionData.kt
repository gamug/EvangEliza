package io.github.gamug.evangeliza.domain.versions

import io.github.gamug.evangeliza.domain.DomainException
import io.github.gamug.evangeliza.domain.ErrorCode

/**
 * Domain layer: compares the stored data of a version with its import record (AC-FR009-01). The
 * verses must be as many as recorded, and the books must be exactly those of its coverage. The
 * CSV hash is not recomputed here.
 */
class CheckVersionData(private val repository: VersionRepository) {
    /** Returns when the data is whole; otherwise throws `DATA_DAMAGED` saying the reason. */
    suspend operator fun invoke(code: String) {
        val reason = damageIn(repository.integrity(code)) ?: return
        throw DomainException(ErrorCode.DATA_DAMAGED, "$code: $reason")
    }

    private fun damageIn(integrity: VersionIntegrity?): String? = when {
        integrity == null -> "no import record"

        integrity.recordedVerseCount <= 0 -> "the import record has no verses"

        integrity.storedVerseCount != integrity.recordedVerseCount ->
            "${integrity.storedVerseCount} verses stored, " +
                "${integrity.recordedVerseCount} recorded"

        integrity.bookNumbers != integrity.coverage.books.toList() ->
            "the stored books are not the coverage"

        else -> null
    }
}
