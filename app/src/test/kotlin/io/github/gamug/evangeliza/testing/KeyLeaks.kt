package io.github.gamug.evangeliza.testing

import io.github.gamug.evangeliza.domain.LogLevel
import io.github.gamug.evangeliza.domain.RedactingLogger
import org.junit.Assert.assertFalse

/**
 * Test helper: fails when [key] is anywhere in [error], its whole cause chain, its stack trace, or
 * the text written when it is logged. The logger here knows no secret, so this checks that the
 * error itself is clean (the first barrier), not that the logger masks it (the second).
 */
fun assertHoldsNoKey(label: String, error: Throwable, key: String) {
    generateSequence(error) { it.cause }.forEach { link ->
        assertAbsent("$label: message of $link", link.message.orEmpty(), key)
        assertAbsent("$label: toString of $link", link.toString(), key)
    }
    assertAbsent("$label: stack trace", error.stackTraceToString(), key)

    val sink = RecordingLogSink()
    RedactingLogger(sink).log(LogLevel.ERROR, "tag", "failed", mapOf("why" to error), error)
    sink.entries.forEach { assertAbsent("$label: log text", "${it.tag}\n${it.text}", key) }
}

/** Test helper: fails when [key] is in [text]. */
fun assertAbsent(label: String, text: String, key: String) {
    assertFalse("$label holds the key", key in text)
}
