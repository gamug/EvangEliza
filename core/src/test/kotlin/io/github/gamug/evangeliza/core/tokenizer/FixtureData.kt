package io.github.gamug.evangeliza.core.tokenizer

import java.io.StringReader
import java.security.MessageDigest

/** The TASK-023 fixture files of `core/src/test/resources/tokenizer`, read from the test classpath. */
internal object FixtureData {
    fun bytes(name: String): ByteArray {
        val stream =
            FixtureData::class.java.getResourceAsStream("/tokenizer/$name")
                ?: error("fixture file $name is missing")
        return stream.use { it.readBytes() }
    }

    /** The lines of a fixture text file; the final line feed is not a line. */
    fun lines(name: String): List<String> =
        String(bytes(name), Charsets.UTF_8).removeSuffix("\n").split("\n")

    /** One id array per line of an expected file. */
    fun expected(name: String): List<IntArray> = lines(name).map { line ->
        line.removeSurrounding("[", "]").split(",").map { it.toInt() }.toIntArray()
    }

    fun manifest(): Map<*, *> =
        readJsonDocument(StringReader(String(bytes("manifest.json"), Charsets.UTF_8))) as Map<*, *>

    fun sha256(data: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(data).joinToString("") {
            "%02x".format(it)
        }
}
