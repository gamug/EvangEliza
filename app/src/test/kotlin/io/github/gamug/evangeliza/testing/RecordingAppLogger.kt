package io.github.gamug.evangeliza.testing

import io.github.gamug.evangeliza.domain.AppLogger
import io.github.gamug.evangeliza.domain.LogLevel

/** Test helper: one captured logger call. */
data class LoggedCall(
    val level: LogLevel,
    val tag: String,
    val message: String,
    val fields: Map<String, Any?>
)

/** Test helper: an [AppLogger] that records every call. */
class RecordingAppLogger : AppLogger {
    val calls = mutableListOf<LoggedCall>()

    override fun log(
        level: LogLevel,
        tag: String,
        message: String,
        fields: Map<String, Any?>,
        error: Throwable?
    ) {
        calls.add(LoggedCall(level, tag, message, fields))
    }
}
