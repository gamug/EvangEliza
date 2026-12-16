package io.github.gamug.evangeliza.domain

/** Domain layer: receives only redacted text, never a Throwable or a raw secret. */
fun interface LogSink {
    fun write(level: LogLevel, tag: String, text: String)
}
