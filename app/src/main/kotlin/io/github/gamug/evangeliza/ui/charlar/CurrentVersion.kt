package io.github.gamug.evangeliza.ui.charlar

import io.github.gamug.evangeliza.domain.DomainException
import io.github.gamug.evangeliza.domain.reading.ResolveReadingVersion
import io.github.gamug.evangeliza.domain.reading.VersionInfo
import io.github.gamug.evangeliza.domain.settings.ActiveVersion

/** The Bible version Charlar searches in: the one the Reader chose, or the first bundled one that is stored. */
class CurrentVersion(
    private val resolve: ResolveReadingVersion,
    private val active: ActiveVersion
) {
    /** The code of the version read last by [follow]; null before the first one. */
    var code: String? = null
        private set

    /** The version now, or null when it cannot be read. */
    suspend fun resolved(): VersionInfo? = try {
        resolve()
    } catch (_: DomainException) {
        null
    }

    /** Tells [onVersion] the version at once and after each change of the Reader's choice; it never returns. */
    suspend fun follow(onVersion: (VersionInfo) -> Unit) {
        active.selected.collect {
            resolved()?.let { version ->
                code = version.code
                onVersion(version)
            }
        }
    }
}
