package io.github.gamug.evangeliza.domain.search

import io.github.gamug.evangeliza.core.bible.VerseId
import io.github.gamug.evangeliza.domain.reading.Verse
import io.github.gamug.evangeliza.domain.settings.SearchPreferences
import io.github.gamug.evangeliza.testing.FakeReadingRepository
import io.github.gamug.evangeliza.testing.FakeSettingsRepository
import io.github.gamug.evangeliza.testing.RecordingAppLogger
import io.github.gamug.evangeliza.testing.bookInfo
import io.github.gamug.evangeliza.testing.fakeVersion
import io.github.gamug.evangeliza.testing.versionInfo
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

private const val RVG = "rvg_2004"

private class CountingExactText : ExactTextRepository {
    var calls = 0

    override suspend fun findVerses(
        versionCode: String,
        words: List<String>,
        limit: Int
    ): List<Verse> {
        calls++
        return listOf(Verse(VerseId(43, 1, 5), "La luz inventada"))
    }
}

class EffortRouterTest {
    private val logger = RecordingAppLogger()
    private val reading = FakeReadingRepository(fakeVersion(RVG, listOf(bookInfo(43, 21, "Juan"))))
    private val exact = CountingExactText()
    private val router = EffortRouter(
        SearchBuscar(
            ResolveReference(reading, logger),
            SearchExactText(exact),
            reading,
            SearchPreferences(FakeSettingsRepository(), logger),
            logger
        )
    )
    private val version = versionInfo(RVG)

    @Test
    fun buscarDelegatesToTheSearch() = runTest {
        val answer = router.route(EffortMode.BUSCAR, "luz", version)

        val result = (answer as EffortAnswer.Buscar).result as BuscarResult.Words
        assertEquals("Juan 1:5", result.items.single().reference)
        assertEquals(1, exact.calls)
    }

    @Test
    fun theAiModesAreUnavailableAndCallNothing() = runTest {
        val before = reading.calls

        val detail = router.route(EffortMode.BUSCAR_EN_DETALLE, "luz", version)
        val deep = router.route(EffortMode.PENSAMIENTO_PROFUNDO, "Juan 3:16", version)

        assertEquals(EffortAnswer.Unavailable(EffortMode.BUSCAR_EN_DETALLE), detail)
        assertEquals(EffortAnswer.Unavailable(EffortMode.PENSAMIENTO_PROFUNDO), deep)
        assertEquals(0, exact.calls)
        assertEquals(before, reading.calls)
        assertTrue(logger.calls.isEmpty())
    }
}
