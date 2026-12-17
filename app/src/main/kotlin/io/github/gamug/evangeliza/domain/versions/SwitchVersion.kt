package io.github.gamug.evangeliza.domain.versions

import io.github.gamug.evangeliza.domain.AppLogger
import io.github.gamug.evangeliza.domain.DomainException
import io.github.gamug.evangeliza.domain.ErrorCode
import io.github.gamug.evangeliza.domain.error
import io.github.gamug.evangeliza.domain.reading.ReadingRepository
import io.github.gamug.evangeliza.domain.reading.VersionInfo
import io.github.gamug.evangeliza.domain.settings.ActiveVersion

private const val TAG = "SwitchVersion"

/**
 * Domain layer: makes an installed version the one to read (AC-FR006-01). A version that is not
 * installed or whose stored data does not match its import record is a failure and the previous
 * version stays active. There is no time limit: a slow check only takes longer.
 */
class SwitchVersion(
    private val reading: ReadingRepository,
    private val active: ActiveVersion,
    private val check: CheckVersionData,
    private val logger: AppLogger
) {
    suspend operator fun invoke(code: String): SwitchResult {
        val version = try {
            usable(code)
        } catch (e: DomainException) {
            logger.error(
                TAG,
                "could not switch the version",
                mapOf("code" to e.code.name, "version" to code),
                e
            )
            return SwitchResult.Failed(e.code)
        }
        return if (active.select(code)) {
            SwitchResult.Switched(version)
        } else {
            SwitchResult.Failed(ErrorCode.STORAGE)
        }
    }

    private suspend fun usable(code: String): VersionInfo {
        val version = reading.versions().firstOrNull { it.code == code }
            ?: throw DomainException(ErrorCode.DATA_DAMAGED, "$code: not installed")
        check(code)
        return version
    }
}
