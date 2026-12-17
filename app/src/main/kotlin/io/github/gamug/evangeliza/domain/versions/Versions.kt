package io.github.gamug.evangeliza.domain.versions

import io.github.gamug.evangeliza.domain.bible.Coverage
import io.github.gamug.evangeliza.domain.reading.VersionInfo

/** Domain layer: a stored version with the license note of its CSV, verbatim. */
data class InstalledVersion(val info: VersionInfo, val licenseNote: String)

/**
 * Domain layer: what a stored version holds next to what its import record says it should hold.
 * [bookNumbers] are in ascending order.
 */
data class VersionIntegrity(
    val coverage: Coverage,
    val recordedVerseCount: Int,
    val storedVerseCount: Int,
    val bookNumbers: List<Int>
)

/** Domain layer: read access to what each stored version says about itself. */
interface VersionRepository {
    /** Only the versions that were completely imported. Failures are thrown as `DomainException`. */
    suspend fun installed(): List<InstalledVersion>

    /** The stored data of [code] beside its import record, or null when it has no import record. */
    suspend fun integrity(code: String): VersionIntegrity?
}
