package io.github.gamug.evangeliza.core.tokenizer

import io.github.gamug.evangeliza.core.tokenizer.parity.checkModelFiles
import io.github.gamug.evangeliza.core.tokenizer.parity.modelDir
import org.junit.Assert.assertEquals
import org.junit.Assert.fail
import org.junit.Test

private const val MAX_REPORTED = 5
private const val WINDOW = 6

/**
 * LOCAL ONLY: compares the Kotlin tokenizer with the TASK-023 fixture on the real model files.
 * Run it with `./gradlew :core:tokenizerFixture`. The `test` task skips it (core/build.gradle.kts),
 * so CI never needs the 17 MB tokenizer.json. It never skips silently: missing files fail it.
 */
class TokenizerFixtureTest {
    @Test
    fun kotlinTokenizerMatchesTheOracleFixtures() {
        val modelDir = modelDir("tokenizerFixture")
        checkModelFiles(modelDir)
        val tokenizer = E5TokenizerLoader.fromModelDir(modelDir)
        checkManifest(tokenizer)
        val problems = ArrayList<String>()
        var total = 0
        for ((input, expected) in listOf(
            "input.txt" to "expected.jsonl",
            "edge-input.txt" to "edge-expected.jsonl"
        )) {
            val lines = FixtureData.lines(input)
            val expectedIds = FixtureData.expected(expected)
            assertEquals(
                "$input and $expected must have the same number of lines",
                lines.size,
                expectedIds.size
            )
            total += lines.size
            lines.forEachIndexed { index, line ->
                val actual = tokenizer.encode(line)
                if (!actual.contentEquals(expectedIds[index])) {
                    problems.add(
                        describeMismatch(
                            input,
                            index + 1,
                            expectedIds[index],
                            actual
                        )
                    )
                }
            }
        }
        if (problems.isNotEmpty()) {
            problems.take(MAX_REPORTED).forEach { println(it) }
            fail("${problems.size} of $total lines differ")
        }
        println("OK: $total lines match the oracle")
    }

    private fun checkManifest(tokenizer: E5Tokenizer) {
        val manifest = FixtureData.manifest()
        assertEquals((manifest["bos_id"] as JsonNumber).literal.toInt(), tokenizer.bosId)
        assertEquals((manifest["eos_id"] as JsonNumber).literal.toInt(), tokenizer.eosId)
        assertEquals((manifest["max_length"] as JsonNumber).literal.toInt(), tokenizer.maxLength)
        for ((name, entry) in manifest["special_tokens"] as Map<*, *>) {
            val token = (entry as Map<*, *>)["token"] as String
            val id = (entry["id"] as JsonNumber).literal.toInt()
            val expected = intArrayOf(tokenizer.bosId, id, tokenizer.eosId)
            assertEquals(
                "special token $name ($token)",
                expected.toList(),
                tokenizer.encode(token).toList()
            )
        }
    }

    private fun describeMismatch(
        file: String,
        line: Int,
        expected: IntArray,
        actual: IntArray
    ): String {
        val first =
            (0 until minOf(expected.size, actual.size)).firstOrNull { expected[it] != actual[it] }
                ?: minOf(expected.size, actual.size)
        fun window(ids: IntArray) =
            ids.slice(maxOf(0, first - WINDOW)..minOf(ids.size - 1, first + WINDOW)).toString()
        return "MISMATCH $file line $line: first difference at index $first " +
            "(expected ${expected.size} ids, actual ${actual.size})\n" +
            "  expected: ${window(expected)}\n  actual:   ${window(actual)}"
    }
}
