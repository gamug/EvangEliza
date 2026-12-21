package io.github.gamug.evangeliza.domain.settings

import io.github.gamug.evangeliza.domain.AppLogger
import io.github.gamug.evangeliza.domain.DomainException
import io.github.gamug.evangeliza.domain.search.SearchLimits
import io.github.gamug.evangeliza.domain.warn

private const val TAG = "SearchPreferences"

/** Domain layer: the maximum number of results of a search (FR-013); its screen comes in WI-024. */
class SearchPreferences(private val settings: SettingsRepository, private val logger: AppLogger) {
    /** The stored maximum; [SearchLimits.DEFAULT] when absent, out of range or unreadable. */
    suspend fun maxResults(): Int = try {
        settings.get(SettingKeys.SearchMaxResultsKey) ?: SearchLimits.DEFAULT
    } catch (e: DomainException) {
        logger.warn(TAG, "could not read the maximum of results", mapOf("code" to e.code.name), e)
        SearchLimits.DEFAULT
    }

    /** Returns false when the value could not be saved. */
    suspend fun setMaxResults(value: Int): Boolean {
        require(value in SearchLimits.RANGE) { "value must be in ${SearchLimits.RANGE}" }
        return try {
            settings.set(SettingKeys.SearchMaxResultsKey, value)
            true
        } catch (e: DomainException) {
            logger.warn(
                TAG,
                "could not save the maximum of results",
                mapOf("code" to e.code.name),
                e
            )
            false
        }
    }
}
