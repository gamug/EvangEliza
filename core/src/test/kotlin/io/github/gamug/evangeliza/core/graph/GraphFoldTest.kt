package io.github.gamug.evangeliza.core.graph

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

/**
 * The fold of P (`graph_store.fold`): `casefold`, NFKD, drop the combining marks, NFC. The pairs below come
 * from a run of Python 3.12 (Unicode 15.0.0) over invented words and single letters; no Bible text is here.
 */
class GraphFoldTest {
    @Test
    fun theFoldOfEachSampleEqualsTheFoldOfPython() {
        for ((text, expected) in PYTHON_FOLDS) {
            assertEquals("fold of ${text.map { it.code }}", expected, GraphFold.fold(text))
        }
    }

    @Test
    fun aeIsKeptAsOneLetterAndNotSplitIntoAe() {
        assertEquals("\u00e6on", GraphFold.fold("\u00c6on"))
        assertNotEquals("aeon", GraphFold.fold("\u00c6on"))
    }

    @Test
    fun theSharpSAndTheLigaturesBecomeLetters() {
        assertEquals("strasse", GraphFold.fold("STRA\u00dfE"))
        assertEquals("fidelity", GraphFold.fold("\ufb01delity"))
    }

    @Test
    fun theFoldIsIdempotent() {
        for ((_, expected) in PYTHON_FOLDS) {
            assertEquals(expected, GraphFold.fold(expected))
        }
    }

    @Test
    fun theSpacesAroundAreKeptBecauseTheCallerTrims() {
        assertEquals("  padded ", GraphFold.fold("  Padded "))
    }

    @Test
    fun theTrimOfAQueryRemovesUnicodeSpacesLikePython() {
        assertEquals("a b", GraphFold.trimmed("\u00a0 a b\u2003\u0085"))
        assertEquals("", GraphFold.trimmed(" \t\r\n\u001f\u3000"))
    }

    private companion object {
        val PYTHON_FOLDS =
            listOf(
                "Mois\u00e9s" to "moises",
                "AD\u00c1N" to "adan",
                "Pe\u00f1a" to "pena",
                "Stra\u00dfe" to "strasse",
                "\u1e9e" to "ss",
                "\ufb01delity" to "fidelity",
                "\ufb03x" to "ffix",
                "\u00c6on" to "\u00e6on",
                "\u00e6ON" to "\u00e6on",
                "\u0152uvre" to "\u0153uvre",
                "\u00c5NGSTR\u00d6M" to "angstrom",
                "\u00d1and\u00fa" to "nandu",
                "\u03a3\u03af\u03c3\u03c5\u03c6\u03bf\u03c2" to
                    "\u03c3\u03b9\u03c3\u03c5\u03c6\u03bf\u03c3",
                "\u039f\u0394\u039f\u03a3" to "\u03bf\u03b4\u03bf\u03c3",
                "\u03c2\u03a3" to "\u03c3\u03c3",
                "\u017f" to "s",
                "\u0130stanbul" to "istanbul",
                "\u0131" to "\u0131",
                "\u212a" to "k",
                "\u212b" to "a",
                "\u0149" to "\u02bcn",
                "\u1fb3" to "\u03b1\u03b9",
                "\u1f88" to "\u03b1\u03b9",
                "\u1fb7" to "\u03b1\u03b9",
                "\u03b1\u0345" to "\u03b1\u03b9",
                "\u0390" to "\u03b9",
                "\u03d0\u03d1\u03f0\u03f1\u03d5\u03d6" to "\u03b2\u03b8\u03ba\u03c1\u03c6\u03c0",
                "\u0110\u0141\u00f8\u00de\u00f0" to "\u0111\u0142\u00f8\u00fe\u00f0",
                "\u00b2\u2460\uff46\uff55\uff4c\uff4c" to "21full",
                "e\u0301" to "e",
                "\u1e0b\u0323" to "d",
                "\u0e01\u0e31" to "\u0e01\u0e31",
                "\u00b5" to "\u03bc",
                "  Padded " to "  padded ",
                "50% sure_thing" to "50% sure_thing",
                "\ud83d\ude00\u00c9" to "\ud83d\ude00e",
                "\u0300" to "",
                "ab\u0342" to "ab",
                "\u1c80\u1c81\u1c82\u1c83\u1c84\u1c85\u1c86\u1c87\u1c88" to
                    "\u0432\u0434\u043e\u0441\u0442\u0442\u044a\u0463\ua64b"
            )
    }
}
