package io.github.gamug.evangeliza.domain.reading

import io.github.gamug.evangeliza.domain.DomainException
import io.github.gamug.evangeliza.domain.ErrorCode
import io.github.gamug.evangeliza.domain.RedactingLogger
import io.github.gamug.evangeliza.domain.settings.ActiveVersion
import io.github.gamug.evangeliza.testing.FakeReadingRepository
import io.github.gamug.evangeliza.testing.FakeSettingsRepository
import io.github.gamug.evangeliza.testing.RecordingLogSink
import io.github.gamug.evangeliza.testing.fakeVersion
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class ResolveReadingVersionTest {
    private val settings = FakeSettingsRepository()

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

    @Test
    fun theStoredChoiceWins() {
        settings.stored["reading.version"] = "rv_1909"

        assertEquals("rv_1909", resolve("rvg_2004", "rv_1909"))
    }

    @Test
    fun aChoiceThatIsNotInstalledFallsBackAndIsNotRewritten() {
        settings.stored["reading.version"] = "rv_1858"

        assertEquals("rvg_2004", resolve("rvg_2004", "rv_1909"))
        assertEquals(0, settings.writes)
        assertEquals("rv_1858", settings.stored["reading.version"])
    }

    @Test
    fun aFailedSettingsReadFallsBack() {
        settings.failReads = true

        assertEquals("rvg_2004", resolve("rvg_2004", "rv_1909"))
    }

    private fun resolve(vararg codes: String): String = runBlocking {
        val versions = codes.map { fakeVersion(it, emptyList()) }
        val active = ActiveVersion(settings, RedactingLogger(RecordingLogSink()))
        ResolveReadingVersion(FakeReadingRepository(*versions.toTypedArray()), active)().code
    }
}
