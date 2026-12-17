package io.github.gamug.evangeliza.ui.settings

import io.github.gamug.evangeliza.domain.AppLogger
import io.github.gamug.evangeliza.domain.debug
import kotlin.time.Duration

/** Logs the time a switch of version took; [enabled] only in debug builds. */
class SwitchTiming(private val enabled: Boolean, private val logger: AppLogger) {
    fun report(version: String, elapsed: Duration) {
        if (!enabled) return
        logger.debug(
            "VersionSwitch",
            "version switched",
            mapOf("version" to version, "elapsed_ms" to elapsed.inWholeMilliseconds)
        )
    }
}
