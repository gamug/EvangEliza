package io.github.gamug.evangeliza.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ErrorCodeTest {
    @Test
    fun codesAreStable() {
        val expected = mapOf(
            "UNKNOWN" to "unknown",
            "VALIDATION" to "validation",
            "STORAGE" to "storage",
            "NETWORK" to "network"
        )
        assertEquals(expected, ErrorCode.entries.associate { it.name to it.code })
    }

    @Test
    fun codesAreUnique() {
        val codes = ErrorCode.entries.map { it.code }
        assertEquals(codes.size, codes.toSet().size)
    }

    @Test
    fun codesAreLowercaseSnakeCase() {
        val pattern = Regex("^[a-z][a-z_]*$")
        assertTrue(ErrorCode.entries.all { pattern.matches(it.code) })
    }
}
