package io.github.gamug.evangeliza.core.tokenizer.parity

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

private val INPUTS = listOf("uno", "dos", "tres")
private val ROWS =
    INPUTS.mapIndexed { index, text ->
        ParityRow(index + 1, "v verse_id ${index + 1} (A 1:${index + 1})", text, text)
    }
private val EXPECTED = listOf(
    intArrayOf(0, 1, 2),
    intArrayOf(0, 10, 11, 12, 13, 14, 15, 16, 17, 18, 19, 20, 21, 22, 23, 2),
    intArrayOf(0, 7, 2)
)

/** A fake encoder that returns the expected ids of the input, optionally changed. */
private fun encoder(change: (Int, IntArray) -> IntArray = { _, ids -> ids }): (String) -> IntArray =
    { text ->
        val index = INPUTS.indexOf(text)
        change(index, EXPECTED[index].copyOf())
    }

private fun compare(encode: (String) -> IntArray) = compareSource("v", ROWS, EXPECTED, 16, encode)

class ParityCheckTest {
    @Test
    fun anExactEncoderHasNoMismatchAndPasses() {
        val result = compare(encoder())
        assertEquals(SourceResult("v", 3, 0, 1, emptyList()), result)
        val report = formatReport(listOf("header"), listOf(result))
        assertEquals(
            "header\nv: compared 3, mismatches 0, at max_length 1\nVerdict: PASS\n",
            report
        )
    }

    @Test
    fun oneChangedIdIsReportedAtTheRightIndexAndFails() {
        val result = compare(
            encoder { index, ids ->
                if (index ==
                    1
                ) {
                    ids.also { it[7] += 1 }
                } else {
                    ids
                }
            }
        )
        assertEquals(1, result.mismatches)
        val mismatch = result.first.single()
        assertEquals("v verse_id 2 (A 1:2)", mismatch.label)
        assertEquals(7, mismatch.firstIndex)
        assertEquals(16, mismatch.expectedSize)
        assertEquals(16, mismatch.actualSize)
        assertEquals((10..22).toList(), mismatch.expectedWindow)
        assertEquals(17, mismatch.actualWindow[6])
        val report = formatReport(listOf("header"), listOf(result))
        assertTrue(
            report.contains(
                "MISMATCH v verse_id 2 (A 1:2): first difference at index 7 (expected 16 ids, actual 16)"
            )
        )
        assertTrue(report.endsWith("Verdict: FAIL\n"))
    }

    @Test
    fun aShorterOutputDiffersAtTheEndOfTheShorterOne() {
        val result = compare(encoder { index, ids -> if (index == 2) ids.copyOf(2) else ids })
        val mismatch = result.first.single()
        assertEquals(2, mismatch.firstIndex)
        assertEquals(3, mismatch.expectedSize)
        assertEquals(2, mismatch.actualSize)
    }

    @Test
    fun onlyTheFirstMismatchesAreKeptButAllAreCounted() {
        val rows = (1..12).map { ParityRow(it, "v $it", "x", "x") }
        val result = compareSource("v", rows, rows.map { intArrayOf(0, 2) }, 16) { intArrayOf(9) }
        assertEquals(12, result.mismatches)
        assertEquals(10, result.first.size)
    }

    @Test
    fun differentNumbersOfRowsAndExpectedLinesThrow() {
        assertThrows(IllegalArgumentException::class.java) {
            compareSource("v", ROWS, EXPECTED.drop(1), 16, encoder())
        }
        assertThrows(IllegalArgumentException::class.java) {
            compareSource("v", ROWS.drop(1), EXPECTED, 16, encoder())
        }
    }

    @Test
    fun theLicensedVersionPrintsRedactedWindowsOnly() {
        val bad = compareSource("rvg_2004", ROWS, EXPECTED, 16, { intArrayOf(9) })
        val open = compareSource("rv_1909", ROWS, EXPECTED, 16, { intArrayOf(9) })
        val report = formatReport(emptyList(), listOf(bad, open), setOf("rvg_2004"))
        val licensedPart = report.substringBefore("rv_1909: compared")
        assertTrue(
            licensedPart.contains(
                "  expected: [redacted, licensed]\n  actual:   [redacted, licensed]"
            )
        )
        assertTrue(!licensedPart.contains("[0, 1, 2]"))
        assertTrue(report.substringAfter("rv_1909: compared").contains("  expected: [0, 1, 2]"))
    }
}
