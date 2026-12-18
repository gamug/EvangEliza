package io.github.gamug.evangeliza.core.text.spelling

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SpellingRulesTest {
    private fun rewrites(label: String, input: String): Set<String> =
        SpellingRules.ALL.filter { it.label == label }.flatMapTo(HashSet()) { it.rewrites(input) }

    private fun assertRewrites(label: String, input: String, expected: String) =
        assertTrue("$label $input -> $expected", expected in rewrites(label, input))

    @Test
    fun everyRuleHasAnExample() {
        assertRewrites("X_J", "taxo", "tajo")
        assertRewrites("S_X", "estra", "extra")
        assertRewrites("C_Z", "ceta", "zeta")
        assertRewrites("C_Z", "zeta", "ceta")
        assertRewrites("G_J", "gente", "jente")
        assertRewrites("PH_F", "phama", "fama")
        assertRewrites("TH_T", "thema", "tema")
        assertRewrites("CH_C", "chrono", "crono")
        assertRewrites("CH_C", "chaso", "caso")
        assertRewrites("RH_R", "rhema", "rema")
        assertRewrites("DOUBLE", "ppato", "pato")
        assertRewrites("NN_ENYE", "anno", "año")
        assertRewrites("Y_I", "yglo", "iglo")
        assertRewrites("Y_I", "iglo", "yglo")
        assertRewrites("H_INIT", "hola", "ola")
        assertRewrites("H_INIT", "ola", "hola")
        assertRewrites("F_H", "fola", "hola")
        assertRewrites("B_V", "bida", "vida")
        assertRewrites("B_V", "vida", "bida")
        assertRewrites("U_V", "uaca", "vaca")
        assertRewrites("U_V", "vaca", "uaca")
        assertRewrites("I_J", "ibe", "jbe")
        assertRewrites("QU_CU", "qualo", "cualo")
        assertRewrites("QU_CU", "quolo", "cuolo")
        assertRewrites("ADO_AO", "cantao", "cantado")
    }

    @Test
    fun contextRulesDoNotFireOutsideTheirContext() {
        assertEquals(emptySet<String>(), rewrites("S_X", "esa"))
        assertEquals(emptySet<String>(), rewrites("G_J", "gato"))
        assertEquals(emptySet<String>(), rewrites("CH_C", "chico"))
        assertEquals(emptySet<String>(), rewrites("F_H", "afola"))
        assertEquals(emptySet<String>(), rewrites("H_INIT", "tola"))
        assertEquals(emptySet<String>(), rewrites("ADO_AO", "aomo"))
        assertEquals(emptySet<String>(), rewrites("QU_CU", "queso"))
    }

    @Test
    fun doubledLRCAndNAreKept() {
        for (word in listOf("llama", "carro", "acceso", "innato")) {
            assertEquals(word, emptySet<String>(), rewrites("DOUBLE", word))
        }
    }

    @Test
    fun aRuleGivesEachSingleMatchAndTheWholeRewrite() {
        assertEquals(setOf("jaxo", "xajo", "jajo"), rewrites("X_J", "xaxo"))
        assertEquals(emptySet<String>(), rewrites("H_INIT", "h"))
    }
}
