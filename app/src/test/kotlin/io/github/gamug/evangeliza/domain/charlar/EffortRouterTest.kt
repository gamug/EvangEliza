package io.github.gamug.evangeliza.domain.charlar

import io.github.gamug.evangeliza.core.bible.VerseId
import io.github.gamug.evangeliza.domain.DomainException
import io.github.gamug.evangeliza.domain.ErrorCode
import io.github.gamug.evangeliza.domain.provider.ChatAnswer
import io.github.gamug.evangeliza.domain.reading.Verse
import io.github.gamug.evangeliza.domain.search.BuscarResult
import io.github.gamug.evangeliza.domain.search.EffortMode
import io.github.gamug.evangeliza.domain.search.ExactTextRepository
import io.github.gamug.evangeliza.domain.search.ResolveReference
import io.github.gamug.evangeliza.domain.search.SearchBuscar
import io.github.gamug.evangeliza.domain.search.SearchExactText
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

private val sentVerse = Verse(VerseId(43, 3, 16), "Porque de tal manera amó Dios al mundo")

/** Test helper: answers what [outcome] says and records what it was asked. */
private class FakeAsking(var outcome: () -> DetalleOutcome) : DetalleAsking {
    val questions = mutableListOf<String>()
    var phases = listOf<DetallePhase>()

    override suspend fun invoke(
        question: String,
        versionCode: String,
        onPhase: (DetallePhase) -> Unit
    ): DetalleOutcome {
        questions += "$versionCode:$question"
        phases.forEach(onPhase)
        return outcome()
    }
}

private fun answered(text: String, truncated: Boolean = false) = DetalleOutcome.Answered(
    ChatAnswer(text, truncated),
    SentVerses(RVG, listOf(sentVerse))
)

class EffortRouterTest {
    private val logger = RecordingAppLogger()
    private val reading = FakeReadingRepository(fakeVersion(RVG, listOf(bookInfo(43, 21, "Juan"))))
    private val exact = CountingExactText()
    private val buscar = SearchBuscar(
        ResolveReference(reading, logger),
        SearchExactText(exact),
        reading,
        SearchPreferences(FakeSettingsRepository(), logger),
        logger
    )
    private val router = EffortRouter(buscar, reading, logger)
    private val asking = FakeAsking { answered("Dios amó [v:43-3-16].") }
    private val withAi = EffortRouter(buscar, reading, logger, asking)
    private val version = versionInfo(RVG)

    private suspend fun detail(
        router: EffortRouter = withAi,
        onPhase: (DetallePhase) -> Unit = {
        }
    ) = router.route(EffortMode.BUSCAR_EN_DETALLE, "la fe", version, onPhase)

    @Test
    fun buscarDelegatesToTheSearch() = runTest {
        val answer = router.route(EffortMode.BUSCAR, "luz", version) { }

        val result = (answer as EffortAnswer.Buscar).result as BuscarResult.Words
        assertEquals("Juan 1:5", result.items.single().reference)
        assertEquals(1, exact.calls)
    }

    @Test
    fun theAiModesAreUnavailableAndCallNothing() = runTest {
        val before = reading.calls

        val detail = router.route(EffortMode.BUSCAR_EN_DETALLE, "luz", version) { }
        val deep = router.route(EffortMode.PENSAMIENTO_PROFUNDO, "Juan 3:16", version) { }

        assertEquals(EffortAnswer.Unavailable(EffortMode.BUSCAR_EN_DETALLE), detail)
        assertEquals(EffortAnswer.Unavailable(EffortMode.PENSAMIENTO_PROFUNDO), deep)
        assertEquals(0, exact.calls)
        assertEquals(before, reading.calls)
        assertTrue(logger.calls.isEmpty())
    }

    @Test
    fun profundoIsUnavailableEvenWithAnswerInDetail() = runTest {
        val answer = withAi.route(EffortMode.PENSAMIENTO_PROFUNDO, "luz", version) { }

        assertEquals(EffortAnswer.Unavailable(EffortMode.PENSAMIENTO_PROFUNDO), answer)
        assertTrue(asking.questions.isEmpty())
    }

    @Test
    fun anAnswerIsCheckedAndCarriesTheVersionAndTheBookNames() = runTest {
        val answer = detail() as EffortAnswer.Detalle

        assertEquals(version, answer.version)
        assertEquals(mapOf(43 to "Juan"), answer.books)
        assertEquals(listOf("$RVG:la fe"), asking.questions)
        val citation = (answer.answer.sections.single().blocks.single() as AnswerBlock.Paragraph)
            .citations.single()
        assertEquals(listOf(sentVerse), citation.verses)
        assertEquals(0, answer.answer.dropped)
    }

    @Test
    fun aTagThatWasNotSentIsDroppedAndCounted() = runTest {
        asking.outcome = { answered("Dice [v:43-3-17] y [v:43-3-16].") }

        val answer = detail() as EffortAnswer.Detalle

        assertEquals(1, answer.answer.dropped)
        assertEquals(1, answer.answer.citations.size)
    }

    @Test
    fun theRawAnswerIsTheOneTheProviderWroteWithItsTags() = runTest {
        asking.outcome = { answered("Dice [v:43-3-17] y [v:43-3-16].", truncated = true) }

        val answer = detail() as EffortAnswer.Detalle

        assertEquals(ChatAnswer("Dice [v:43-3-17] y [v:43-3-16].", truncated = true), answer.raw)
    }

    @Test
    fun truncatedIsPassedOn() = runTest {
        asking.outcome = { answered("Dios amó.", truncated = true) }

        assertTrue((detail() as EffortAnswer.Detalle).answer.truncated)
    }

    @Test
    fun anAnswerWithNothingLeftIsAnUnexpectedFailure() = runTest {
        asking.outcome = { answered("  ") }

        assertEquals(EffortAnswer.Failed(ErrorCode.UNKNOWN), detail())
        val warning = logger.calls.single()
        assertTrue(warning.fields.values.none { it.toString().contains("amó") })
    }

    @Test
    fun noVersesIsPassedOn() = runTest {
        asking.outcome = { DetalleOutcome.NoVerses }

        assertEquals(EffortAnswer.NoVerses, detail())
    }

    @Test
    fun searchUnavailableIsTheUnavailableMode() = runTest {
        asking.outcome = { DetalleOutcome.SearchUnavailable }

        assertEquals(EffortAnswer.Unavailable(EffortMode.BUSCAR_EN_DETALLE), detail())
    }

    @Test
    fun everyFailureKeepsItsCode() = runTest {
        for (code in ErrorCode.entries) {
            asking.outcome = { DetalleOutcome.Failed(code) }

            assertEquals(EffortAnswer.Failed(code), detail())
        }
    }

    @Test
    fun unreadableBookNamesAreStorageAndNothingIsAsked() = runTest {
        reading.failWith = DomainException(ErrorCode.TIMEOUT, "slow")

        assertEquals(EffortAnswer.Failed(ErrorCode.STORAGE), detail())

        assertTrue(asking.questions.isEmpty())
        assertEquals(mapOf("code" to "TIMEOUT"), logger.calls.single().fields)
    }

    @Test
    fun thePhasesReachTheCaller() = runTest {
        asking.phases = listOf(DetallePhase.EXPANDING, DetallePhase.SEARCHING, DetallePhase.WRITING)
        val seen = mutableListOf<DetallePhase>()

        detail { seen += it }

        assertEquals(asking.phases, seen)
    }

    @Test
    fun buscarReportsNoPhase() = runTest {
        val seen = mutableListOf<DetallePhase>()

        withAi.route(EffortMode.BUSCAR, "luz", version) { seen += it }

        assertTrue(seen.isEmpty())
        assertTrue(asking.questions.isEmpty())
    }

    @Test
    fun repairSearchRepairsTheGivenVersionAndAsksNothing() = runTest {
        val repaired = mutableListOf<String>()
        val repairing = EffortRouter(buscar, reading, logger, asking) { repaired += it }

        repairing.repairSearch("rv_1909")

        assertEquals(listOf("rv_1909"), repaired)
        assertTrue(asking.questions.isEmpty())
    }

    @Test
    fun routeNeverRepairsByItself() = runTest {
        val repaired = mutableListOf<String>()
        val repairing = EffortRouter(buscar, reading, logger, asking) { repaired += it }

        repairing.route(EffortMode.BUSCAR, "luz", version) {}
        repairing.route(EffortMode.BUSCAR_EN_DETALLE, "luz", version) {}

        assertTrue(repaired.isEmpty())
    }
}
