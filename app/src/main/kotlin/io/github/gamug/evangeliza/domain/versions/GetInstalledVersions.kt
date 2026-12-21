package io.github.gamug.evangeliza.domain.versions

import io.github.gamug.evangeliza.domain.bible.BundledVersions

/** Domain layer: the stored versions in catalog order; a stored code the catalog lacks is dropped. */
class GetInstalledVersions(private val repository: VersionRepository) {
    suspend operator fun invoke(): List<InstalledVersion> {
        val byCode = repository.installed().associateBy { it.info.code }
        return BundledVersions.all.mapNotNull { byCode[it.code] }
    }
}
