package io.github.gamug.evangeliza.domain.versions

import io.github.gamug.evangeliza.domain.DomainException
import io.github.gamug.evangeliza.domain.ErrorCode
import io.github.gamug.evangeliza.domain.bible.Coverage
import io.github.gamug.evangeliza.domain.reading.VersionInfo
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class GetInstalledVersionsTest {
    private fun installed(code: String) =
        InstalledVersion(VersionInfo(code, "Nombre de $code", Coverage.FULL), "Nota de $code")

    private class Stored(private val list: List<InstalledVersion>) : VersionRepository {
        override suspend fun installed(): List<InstalledVersion> = list

        override suspend fun integrity(code: String): VersionIntegrity? = null
    }

    @Test
    fun givesTheVersionsInCatalogOrder() = runBlocking {
        val repository = Stored(listOf("rv_1858", "rvg_2004", "rv_1909").map(::installed))

        val codes = GetInstalledVersions(repository)().map { it.info.code }

        assertEquals(listOf("rvg_2004", "rv_1909", "rv_1858"), codes)
    }

    @Test
    fun dropsACodeTheCatalogDoesNotKnow() = runBlocking {
        val repository = Stored(listOf("zz_unknown", "rv_1909").map(::installed))

        val result = GetInstalledVersions(repository)()

        assertEquals(listOf("rv_1909"), result.map { it.info.code })
        assertEquals("Nota de rv_1909", result.single().licenseNote)
    }

    @Test
    fun aVersionNotStoredIsAbsent() = runBlocking {
        val result = GetInstalledVersions(Stored(listOf(installed("rvg_2004"))))()

        assertEquals(listOf("rvg_2004"), result.map { it.info.code })
    }

    @Test
    fun aRepositoryFailureIsPassedOn() {
        val failing = object : VersionRepository {
            override suspend fun installed(): List<InstalledVersion> =
                throw DomainException(ErrorCode.STORAGE, "read failed")

            override suspend fun integrity(code: String): VersionIntegrity? = null
        }

        val thrown = assertThrows(DomainException::class.java) {
            runBlocking { GetInstalledVersions(failing)() }
        }

        assertEquals(ErrorCode.STORAGE, thrown.code)
    }
}
