package io.github.gamug.evangeliza.domain.charlar

import io.github.gamug.evangeliza.core.bible.VerseId
import java.io.ByteArrayInputStream
import java.security.MessageDigest
import kotlin.time.Duration.Companion.seconds
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

/**
 * Pins the texts the user approved on 2026-12-28 (WI-029). Editing a text, or a hash below, needs the user's approval.
 */
class CharlarInstructionsTest {
    private val tag = Regex("""\[v:(\d+-\d+-\d+)]""")

    private fun sha256(text: String): String =
        MessageDigest.getInstance("SHA-256").digest(text.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }

    @Test
    fun everyTextIsNotBlank() {
        assertTrue(CharlarInstructions.analisisBiblico.isNotBlank())
        assertTrue(CharlarInstructions.expansion.isNotBlank())
        assertTrue(CharlarInstructions.expansionAgain.isNotBlank())
    }

    @Test
    fun analisisBiblicoIsTheApprovedText() {
        assertEquals(ANALISIS_HASH, sha256(CharlarInstructions.analisisBiblico))
    }

    @Test
    fun expansionIsTheApprovedText() {
        assertEquals(EXPANSION_HASH, sha256(CharlarInstructions.expansion))
    }

    @Test
    fun expansionAgainIsExpansionPlusTheApprovedLine() {
        val expected = CharlarInstructions.expansion + "\n\n" + AGAIN_LINE
        assertEquals(expected, CharlarInstructions.expansionAgain)
        assertEquals(AGAIN_HASH, sha256(AGAIN_LINE))
    }

    @Test
    fun textsHaveNoCarriageReturnOrTrailingNewline() {
        listOf(
            CharlarInstructions.analisisBiblico,
            CharlarInstructions.expansion,
            CharlarInstructions.expansionAgain
        ).forEach {
            assertFalse(it.contains('\r'))
            assertFalse(it.endsWith("\n"))
        }
    }

    private fun readText(text: String): String =
        CharlarInstructions.read("x.txt") { ByteArrayInputStream(text.toByteArray(Charsets.UTF_8)) }

    @Test
    fun crlfCopyReadsTheSame() {
        val lf = "uno\n\ndos\n"
        assertEquals("uno\n\ndos", readText(lf))
        assertEquals("uno\n\ndos", readText(lf.replace("\n", "\r\n")))
    }

    @Test
    fun accentsSurviveUtf8() {
        assertEquals("búsqueda «ñ»", readText("búsqueda «ñ»"))
    }

    @Test
    fun missingResourceNamesTheFile() {
        try {
            CharlarInstructions.read("falta.txt") { null }
            fail("expected IllegalStateException")
        } catch (expected: IllegalStateException) {
            assertTrue(expected.message.orEmpty().contains("falta.txt"))
        }
    }

    @Test
    fun everyTagExampleParsesAsAVerseId() {
        val examples =
            tag.findAll(CharlarInstructions.analisisBiblico).map { it.groupValues[1] }.toList()
        assertTrue(examples.isNotEmpty())
        for (example in examples) {
            assertEquals(example, VerseId.parse(example).toString())
        }
    }

    @Test
    fun limitsAreConsistent() {
        val parts = RetrievalLimits.ROUNDS_DEADLINE + RetrievalLimits.ANSWER_RESERVE
        assertEquals(RetrievalLimits.RUN_LIMIT, parts)
        assertEquals(40.seconds, RetrievalLimits.ROUNDS_DEADLINE)
        assertEquals(20.seconds, RetrievalLimits.ANSWER_RESERVE)
        assertEquals(60.seconds, RetrievalLimits.RUN_LIMIT)
        assertEquals(20, RetrievalLimits.MAX_PASSAGES)
        assertEquals(2, RetrievalLimits.CONTEXT_VERSES)
        assertEquals(18_000, RetrievalLimits.MAX_CHARACTERS)
        assertEquals(20, RetrievalLimits.MAX_NAMED_VERSES)
        assertEquals(10, RetrievalLimits.ENOUGH_PASSAGES)
        assertEquals(3, RetrievalLimits.MAX_ROUNDS)
        assertEquals(3, RetrievalLimits.MAX_QUERIES_PER_ROUND)
        assertEquals(100, RetrievalLimits.MAX_QUERY_CHARACTERS)
    }

    private companion object {
        const val AGAIN_LINE =
            "La búsqueda anterior encontró pocos versículos. Usa otras palabras, más comunes."
        const val ANALISIS_HASH =
            "84384eb2a42fe0841fe9d81187619c63128d1f291cf7f8b95d0be1d81b4f84f6"
        const val EXPANSION_HASH =
            "3f7c93738d12d738ea503940b1e6dbd32bcb608fc00db265f01a3d479f8428f5"
        const val AGAIN_HASH =
            "e687e52427d30c28c38fb3887f1fa0a91cc7462aaa3e8065b854c7c5939cca47"
    }
}
