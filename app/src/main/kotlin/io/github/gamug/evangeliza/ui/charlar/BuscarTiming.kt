package io.github.gamug.evangeliza.ui.charlar

import io.github.gamug.evangeliza.domain.AppLogger
import io.github.gamug.evangeliza.domain.debug
import kotlin.time.Duration

/** Logs the time from a search to its block on screen, never the text; [enabled] only in debug builds. */
class BuscarTiming(private val enabled: Boolean, private val logger: AppLogger) {
    fun report(elapsed: Duration) {
        if (!enabled) return
        logger.debug(
            "BuscarTiming",
            "block shown",
            mapOf("elapsed_ms" to elapsed.inWholeMilliseconds)
        )
    }
}
