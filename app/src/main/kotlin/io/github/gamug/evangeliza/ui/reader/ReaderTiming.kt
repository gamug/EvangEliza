package io.github.gamug.evangeliza.ui.reader

import io.github.gamug.evangeliza.domain.AppLogger
import io.github.gamug.evangeliza.domain.debug
import io.github.gamug.evangeliza.domain.reading.ChapterRef
import kotlin.time.Duration

/** Logs the time from a selection to its first frame; [enabled] only in debug builds. */
class ReaderTiming(private val enabled: Boolean, private val logger: AppLogger) {
    fun report(ref: ChapterRef, elapsed: Duration) {
        if (!enabled) return
        logger.debug(
            "ReaderTiming",
            "chapter shown",
            mapOf(
                "ref" to "${ref.book}-${ref.chapter}",
                "elapsed_ms" to elapsed.inWholeMilliseconds
            )
        )
    }
}
