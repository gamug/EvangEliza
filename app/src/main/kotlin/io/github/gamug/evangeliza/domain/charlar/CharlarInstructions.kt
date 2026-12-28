package io.github.gamug.evangeliza.domain.charlar

import java.io.InputStream

private const val DIRECTORY = "/io/github/gamug/evangeliza/charlar/"

/**
 * The Spanish texts the user approved for Charlar (WI-029), read once from UTF-8 classpath files like
 * `BookAliases` does. Editing them needs the user's approval; a test pins their hashes.
 */
object CharlarInstructions {
    /** The Análisis bíblico instructions that go with every synthesis request. */
    val analisisBiblico: String by lazy { load("analisis-biblico.txt") }

    /** The query-expansion text of round 1. */
    val expansion: String by lazy { load("expansion.txt") }

    /** The expansion text of rounds 2 and 3: [expansion], a blank line and the extra line. */
    val expansionAgain: String by lazy { expansion + "\n\n" + load("expansion-again.txt") }

    private fun load(name: String): String =
        read(name) { CharlarInstructions::class.java.getResourceAsStream(DIRECTORY + name) }

    /** Reads [name] from [open] as UTF-8; throws [IllegalStateException] naming it when [open] gives null. */
    internal fun read(name: String, open: (String) -> InputStream?): String {
        val stream = checkNotNull(open(name)) { "Missing resource $DIRECTORY$name" }
        return normalise(stream.use { it.readBytes().toString(Charsets.UTF_8) })
    }

    private fun normalise(text: String): String = text.replace("\r\n", "\n").trimEnd('\n')
}
