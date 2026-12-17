package io.github.gamug.evangeliza.domain.versions

import io.github.gamug.evangeliza.domain.reading.VersionInfo

/** Domain layer: a stored version with the license note of its CSV, verbatim. */
data class InstalledVersion(val info: VersionInfo, val licenseNote: String)

/** Domain layer: read access to what each stored version says about itself. */
interface VersionRepository {
    /** Only the versions that were completely imported. Failures are thrown as `DomainException`. */
    suspend fun installed(): List<InstalledVersion>
}
