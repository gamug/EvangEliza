package io.github.gamug.evangeliza.domain.versions

import io.github.gamug.evangeliza.domain.ErrorCode
import io.github.gamug.evangeliza.domain.reading.VersionInfo

/**
 * What a switch of version gives. The 2 s limit of the switch is checked on the phone, not by a
 * timeout in the code.
 */
sealed interface SwitchResult {
    /** The version is saved as the one to read. */
    data class Switched(val version: VersionInfo) : SwitchResult

    /** The previous version stays active. */
    data class Failed(val code: ErrorCode) : SwitchResult
}
