package io.github.gamug.evangeliza.ui.reader.menu

import io.github.gamug.evangeliza.domain.AppLogger
import io.github.gamug.evangeliza.domain.debug
import kotlin.time.Duration

/** Logs the time from a tap to the first frame of the verse menu; [enabled] only in debug builds. */
class VerseMenuTiming(private val enabled: Boolean, private val logger: AppLogger) {
    fun report(elapsed: Duration) {
        if (!enabled) return
        logger.debug(
            "VerseMenuTiming",
            "menu shown",
            mapOf("elapsed_ms" to elapsed.inWholeMilliseconds)
        )
    }
}
