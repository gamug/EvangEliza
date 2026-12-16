package io.github.gamug.evangeliza.data

import android.util.Log
import io.github.gamug.evangeliza.domain.LogLevel
import io.github.gamug.evangeliza.domain.LogSink

/** Data layer: writes already redacted text to Logcat; the writer is replaceable for tests. */
class AndroidLogSink(
    private val writer: (priority: Int, tag: String, text: String) -> Unit =
        { priority, tag, text -> Log.println(priority, tag, text) }
) : LogSink {
    override fun write(level: LogLevel, tag: String, text: String) {
        writer(priorityOf(level), tag, text)
    }

    private fun priorityOf(level: LogLevel): Int = when (level) {
        LogLevel.DEBUG -> Log.DEBUG
        LogLevel.INFO -> Log.INFO
        LogLevel.WARN -> Log.WARN
        LogLevel.ERROR -> Log.ERROR
    }
}
