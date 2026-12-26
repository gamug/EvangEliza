package io.github.gamug.evangeliza.core.tokenizer

import org.junit.Assert.assertEquals
import org.junit.Test

class NormalizerTest {
    private val rules =
        linkedMapOf(
            "\uFB01" to "fi",
            "e\u0301" to "\u00E9",
            "\u200B" to "",
            "\u00A0" to " ",
            "q" to "Q"
        )
    private val charsMap = PrecompiledCharsMap.fromBase64(DoubleArrayBuilder.charsMapBase64(rules))
    private val normalizer = Normalizer(charsMap, collapseSpaces = true)

    @Test
    fun leavesTextWithoutRulesAlone() {
        assertEquals("hola mundo", normalizer.normalize("hola mundo"))
        assertEquals("", normalizer.normalize(""))
    }

    @Test
    fun replacesALigatureAndAComposingPair() {
        assertEquals("fi \u00E9", normalizer.normalize("\uFB01 e\u0301"))
    }

    @Test
    fun deletesTextWithAnEmptyReplacement() {
        assertEquals("xy", normalizer.normalize("x\u200By"))
    }

    @Test
    fun aNonBreakingSpaceBecomesASpaceThatIsThenCollapsed() {
        assertEquals("x y", normalizer.normalize("x\u00A0\u00A0y"))
        assertEquals("x y", normalizer.normalize("x \u00A0y"))
    }

    @Test
    fun collapsesRunsOfSpaces() {
        assertEquals("x y", normalizer.normalize("x   y"))
        assertEquals(" x ", normalizer.normalize("   x    "))
    }

    @Test
    fun keepsSpaceRunsWithoutCollapse() {
        val base = Normalizer(charsMap, collapseSpaces = false)
        assertEquals("a  b", base.normalize("a  b"))
    }

    @Test
    fun aShortClusterIsReplacedAsAWholeEvenWhenOnlyItsFirstCharacterIsAKey() {
        // "q" is a key and "q\u0301" is a cluster of 3 bytes: the rule of the prefix "q" replaces it all.
        assertEquals("Q", normalizer.normalize("q\u0301"))
        // The ligature plus one mark is 5 bytes: the mark is dropped by the whole-cluster replacement.
        assertEquals("fi", normalizer.normalize("\uFB01\u0301"))
    }

    @Test
    fun aLongClusterIsMappedOneCodePointAtATime() {
        // 1 + 3 * 2 = 7 bytes, so the pair rule for "e\u0301" is not applied to the whole cluster.
        assertEquals("e\u0301\u0301\u0301", normalizer.normalize("e\u0301\u0301\u0301"))
        // The ligature with two marks is 7 bytes: the ligature alone is replaced, the marks stay.
        assertEquals("fi\u0301\u0301", normalizer.normalize("\uFB01\u0301\u0301"))
    }
}
