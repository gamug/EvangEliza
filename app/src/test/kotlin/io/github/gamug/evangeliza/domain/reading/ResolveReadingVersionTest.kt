package io.github.gamug.evangeliza.domain.reading

import io.github.gamug.evangeliza.domain.DomainException
import io.github.gamug.evangeliza.domain.ErrorCode
import io.github.gamug.evangeliza.testing.FakeReadingRepository
import io.github.gamug.evangeliza.testing.fakeVersion
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class ResolveReadingVersionTest {
    @Test
    fun prefersRvg2004() {
        assertEquals("rvg_2004", resolve("rv_1858", "rv_1909", "rvg_2004"))
    }

    @Test
    fun fallsBackInCatalogOrder() {
        assertEquals("rv_1909", resolve("rv_1858", "rv_1909"))
    }

    @Test
    fun usesTheOnlyStoredVersion() {
        assertEquals("rv_1858", resolve("rv_1858"))
    }

    @Test
    fun failsWhenNothingIsStored() {
        val failure = assertThrows(DomainException::class.java) { resolve() }

        assertEquals(ErrorCode.DATA_DAMAGED, failure.code)
    }

    private fun resolve(vararg codes: String): String = runBlocking {
        val versions = codes.map { fakeVersion(it, emptyList()) }
        ResolveReadingVersion(FakeReadingRepository(*versions.toTypedArray()))().code
    }
}
