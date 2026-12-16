package io.github.gamug.evangeliza.testing

import io.github.gamug.evangeliza.domain.LogLevel
import io.github.gamug.evangeliza.domain.LogSink

/** Test helper: one captured sink write. */
data class Entry(val level: LogLevel, val tag: String, val text: String)

/** Test helper: a sink that records every write. */
class RecordingLogSink : LogSink {
    val entries = mutableListOf<Entry>()

    override fun write(level: LogLevel, tag: String, text: String) {
        entries.add(Entry(level, tag, text))
    }
}
