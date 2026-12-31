package io.github.gamug.evangeliza.ui.charlar

import io.github.gamug.evangeliza.domain.DomainException
import io.github.gamug.evangeliza.domain.ErrorCode
import io.github.gamug.evangeliza.domain.charlar.DetallePhase
import io.github.gamug.evangeliza.domain.charlar.EffortAnswer
import io.github.gamug.evangeliza.domain.provider.ChatAnswer
import io.github.gamug.evangeliza.domain.search.EffortMode
import io.github.gamug.evangeliza.domain.settings.AiNoticeStatus
import io.github.gamug.evangeliza.domain.settings.SettingKeys
import io.github.gamug.evangeliza.testing.versionInfo
import io.github.gamug.evangeliza.ui.navigation.CharlarArrival
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class CharlarAiViewModelTest : CharlarViewModelFixture() {
    // sending

    @Test
    fun textWithoutALetterOrDigitSendsNothingInAnyMode() = runTest {
        val viewModel = viewModel()

        send(viewModel, " ?!… \n")
        viewModel.selectMode(EffortMode.BUSCAR_EN_DETALLE)
        send(viewModel, " ?!… \n")

        assertTrue(router.calls.isEmpty())
        assertTrue(viewModel.state.value.messages.isEmpty())
        assertFalse(viewModel.state.value.canSend)
    }

    @Test
    fun canSendIsFalseWhileRunning() = runTest {
        router.gate = CompletableDeferred()
        val viewModel = viewModel()
        viewModel.onDraftChange("luz")
        assertTrue(viewModel.state.value.canSend)

        viewModel.submit()
        runCurrent()

        assertFalse(viewModel.state.value.canSend)
    }

    @Test
    fun anAiQuestionClearsTheFieldAndCountsAnArrival() = runTest {
        val viewModel = viewModel()
        viewModel.selectMode(EffortMode.BUSCAR_EN_DETALLE)
        val before = viewModel.state.value.arrivals

        send(viewModel, "¿Qué es la fe?")

        assertEquals("", viewModel.state.value.draft)
        assertEquals(before + 1, viewModel.state.value.arrivals)
        assertEquals("¿Qué es la fe?", router.calls.single().query)
    }

    @Test
    fun buscarKeepsTheField() = runTest {
        val viewModel = viewModel()

        send(viewModel, "luz")

        assertEquals("luz", viewModel.state.value.draft)
        assertEquals(0, viewModel.state.value.arrivals)
    }

    @Test
    fun theBubbleKeepsTheLineBreaks() = runTest {
        val viewModel = viewModel()

        send(viewModel, "  que es\n\nla fe \n")

        val query = viewModel.state.value.messages.filterIsInstance<ChatMessage.Query>().single()
        assertEquals("que es\n\nla fe", query.text)
    }

    // the notice

    @Test
    fun anAiModeCannotSendUntilTheNoticeStateIsKnown() = runTest {
        noticeGate.gate = CompletableDeferred()
        val viewModel = viewModel()
        viewModel.selectMode(EffortMode.BUSCAR_EN_DETALLE)
        viewModel.onDraftChange("luz")

        viewModel.submit()
        runCurrent()

        assertEquals(AiNoticeStatus.UNKNOWN, viewModel.state.value.notice)
        assertFalse(viewModel.state.value.canSend)
        assertTrue(router.calls.isEmpty())
        assertEquals("luz", viewModel.state.value.draft)

        noticeGate.gate?.complete(Unit)
        advanceUntilIdle()

        assertTrue(viewModel.state.value.canSend)
    }

    @Test
    fun buscarCanSendWhileTheNoticeIsUnknown() = runTest {
        noticeGate.gate = CompletableDeferred()
        val viewModel = viewModel()
        viewModel.onDraftChange("luz")

        assertEquals(AiNoticeStatus.UNKNOWN, viewModel.state.value.notice)
        assertTrue(viewModel.state.value.canSend)
        viewModel.submit()
        advanceUntilIdle()

        assertEquals(1, router.calls.size)
    }

    @Test
    fun theNoticeShowsInAnAiModeWithAndWithoutMessagesAndNeverInBuscar() = runTest {
        val viewModel = viewModel()
        assertEquals(AiNoticeStatus.PENDING, viewModel.state.value.notice)
        assertFalse(viewModel.state.value.showsNotice)

        viewModel.selectMode(EffortMode.BUSCAR_EN_DETALLE)
        assertTrue(viewModel.state.value.showsNotice)

        viewModel.selectMode(EffortMode.BUSCAR)
        send(viewModel, "luz")
        assertFalse(viewModel.state.value.showsNotice)
        viewModel.selectMode(EffortMode.BUSCAR_EN_DETALLE)
        assertTrue(viewModel.state.value.messages.isNotEmpty())
        assertTrue(viewModel.state.value.showsNotice)
    }

    @Test
    fun entendidoClosesTheNoticeAndStoresIt() = runTest {
        val viewModel = viewModel()
        viewModel.selectMode(EffortMode.BUSCAR_EN_DETALLE)

        viewModel.acknowledgeNotice()
        advanceUntilIdle()

        assertEquals(AiNoticeStatus.SEEN, viewModel.state.value.notice)
        assertFalse(viewModel.state.value.showsNotice)
        assertEquals("seen", noticeStore.stored[SettingKeys.AiNoticeKey.name])
    }

    @Test
    fun theFirstAiQuestionAcknowledgesTheNotice() = runTest {
        val viewModel = viewModel()
        viewModel.selectMode(EffortMode.BUSCAR_EN_DETALLE)

        send(viewModel, "¿Qué es la fe?")

        assertEquals(AiNoticeStatus.SEEN, viewModel.state.value.notice)
        assertEquals("seen", noticeStore.stored[SettingKeys.AiNoticeKey.name])
    }

    @Test
    fun aBuscarSearchDoesNotAcknowledgeIt() = runTest {
        val viewModel = viewModel()

        send(viewModel, "luz")

        assertEquals(AiNoticeStatus.PENDING, viewModel.state.value.notice)
        assertTrue(noticeStore.stored.isEmpty())
    }

    @Test
    fun anUnreadableNoticeShowsTheCard() = runTest {
        noticeStore.failReads = true
        val viewModel = viewModel()

        viewModel.selectMode(EffortMode.BUSCAR_EN_DETALLE)

        assertEquals(AiNoticeStatus.PENDING, viewModel.state.value.notice)
        assertTrue(viewModel.state.value.showsNotice)
    }

    @Test
    fun theDownloadCardWaitsForTheNotice() = runTest {
        val viewModel = viewing1909(seen = false)
        viewModel.selectMode(EffortMode.BUSCAR_EN_DETALLE)

        assertNull(viewModel.state.value.visibleDownloadCard())

        viewModel.acknowledgeNotice()
        advanceUntilIdle()

        assertEquals(
            DownloadCard.Offer("Reina Valera 1909", SIZE_1909),
            viewModel.state.value.visibleDownloadCard()
        )
    }

    // the wait and the answer

    private fun TestScope.askInDetail(): CharlarViewModel {
        val viewModel = viewModel()
        viewModel.selectMode(EffortMode.BUSCAR_EN_DETALLE)
        return viewModel
    }

    @Test
    fun thePhasesReplaceEachOther() = runTest {
        router.gate = CompletableDeferred()
        val viewModel = askInDetail()

        send(viewModel, "¿Qué es la fe?")
        assertEquals(BlockBody.Searching(skeleton = false), viewModel.block().body)

        for (phase in DetallePhase.entries) {
            router.onPhase(phase)
            assertEquals(BlockBody.Waiting(phase), viewModel.block().body)
        }
        assertTrue(viewModel.state.value.busy)
    }

    @Test
    fun anAiModeNeverShowsTheSkeleton() = runTest {
        router.gate = CompletableDeferred()
        val viewModel = askInDetail()
        viewModel.onDraftChange("luz")

        viewModel.submit()
        advanceTimeBy(SKELETON_MILLIS * 3)
        runCurrent()

        assertEquals(BlockBody.Searching(skeleton = false), viewModel.block().body)
    }

    @Test
    fun aPhaseAfterANewChatChangesNothing() = runTest {
        router.gate = CompletableDeferred()
        val viewModel = askInDetail()
        send(viewModel, "¿Qué es la fe?")
        viewModel.arrive(CharlarArrival(EffortMode.BUSCAR_EN_DETALLE, "Juan 3:16 "))
        advanceUntilIdle()
        val before = viewModel.state.value

        router.onPhase(DetallePhase.WRITING)

        assertEquals(before, viewModel.state.value)
    }

    @Test
    fun anAnswerShowsItsVersionAndBooks() = runTest {
        val detail = EffortAnswer.Detalle(
            versionInfo(RV1909),
            checked,
            mapOf(43 to "Juan"),
            ChatAnswer("Dios amó.")
        )
        router.answer = { _, _ -> detail }
        val viewModel = askInDetail()

        send(viewModel, "¿Qué es la fe?")

        assertEquals(BlockBody.Answer(checked, mapOf(43 to "Juan")), viewModel.block().body)
        assertEquals(RV1909, viewModel.block().versionCode)
        assertEquals("Reina Valera 1909", viewModel.block().versionName)
        assertFalse(viewModel.state.value.busy)
    }

    @Test
    fun noVersesHasItsOwnBody() = runTest {
        router.answer = { _, _ -> EffortAnswer.NoVerses }
        val viewModel = askInDetail()

        send(viewModel, "¿Qué es la fe?")

        assertEquals(BlockBody.NoVerses, viewModel.block().body)
    }

    @Test
    fun aFailureKeepsItsCodeAndCanBeRetried() = runTest {
        router.answer = { _, _ -> EffortAnswer.Failed(ErrorCode.RATE_LIMIT) }
        val viewModel = askInDetail()
        send(viewModel, "¿Qué es la fe?")

        assertEquals(BlockBody.AnswerFailed(ErrorCode.RATE_LIMIT), viewModel.block().body)

        viewModel.retry(viewModel.block().id)
        advanceUntilIdle()

        assertEquals(2, router.calls.size)
        assertEquals("¿Qué es la fe?", router.calls.last().query)
    }

    @Test
    fun anUnreadableVersionInAnAiModeIsAnUnexpectedFailure() = runTest {
        val viewModel = askInDetail()
        reading.failWith = DomainException(ErrorCode.STORAGE, "no version")

        send(viewModel, "¿Qué es la fe?")
        assertEquals(BlockBody.AnswerFailed(ErrorCode.UNKNOWN), viewModel.block().body)

        viewModel.selectMode(EffortMode.BUSCAR)
        send(viewModel, "luz")
        assertEquals(BlockBody.Failed, viewModel.block().body)
        assertTrue(router.calls.isEmpty())
    }

    @Test
    fun answerReadyIsSentOncePerAnswer() = runTest {
        val detail = EffortAnswer.Detalle(
            versionInfo(RV1909),
            checked,
            emptyMap(),
            ChatAnswer("Dios amó.")
        )
        router.answer = { _, _ -> detail }
        val viewModel = askInDetail()
        val seen = events(viewModel)

        send(viewModel, "¿Qué es la fe?")

        assertEquals(
            listOf<CharlarEvent>(CharlarEvent.AnswerAwaited, CharlarEvent.AnswerReady),
            seen.filter { it is CharlarEvent.AnswerAwaited || it is CharlarEvent.AnswerReady }
        )
    }

    @Test
    fun answerReadyIsNotSentForNoVersesAFailureOrAnUnavailableMode() = runTest {
        val outcomes = listOf(
            EffortAnswer.NoVerses,
            EffortAnswer.Failed(ErrorCode.TIMEOUT),
            EffortAnswer.Unavailable(EffortMode.BUSCAR_EN_DETALLE)
        )
        outcomes.forEach { outcome ->
            router.answer = { _, _ -> outcome }
            val viewModel = askInDetail()
            val seen = events(viewModel)

            send(viewModel, "¿Qué es la fe?")

            assertEquals(
                outcome.toString(),
                emptyList<CharlarEvent>(),
                seen.filterIsInstance<CharlarEvent.AnswerReady>()
            )
        }
    }

    // the failures and their way out

    @Test
    fun aLatePhaseOfAnEarlierRunDoesNotOverwriteTheRetry() = runTest {
        router.answer = { _, _ -> EffortAnswer.Failed(ErrorCode.TIMEOUT) }
        val viewModel = askInDetail()
        send(viewModel, "¿Qué es la fe?")
        val old = router.onPhase
        router.gate = CompletableDeferred()

        viewModel.retry(viewModel.block().id)
        runCurrent()
        router.onPhase(DetallePhase.WRITING)
        old(DetallePhase.EXPANDING)

        assertEquals(BlockBody.Waiting(DetallePhase.WRITING), viewModel.block().body)
    }

    @Test
    fun retryUsesTheOriginalModeAndLeavesTheSelectorAlone() = runTest {
        router.answer = { _, _ -> EffortAnswer.Failed(ErrorCode.NETWORK) }
        val viewModel = askInDetail()
        send(viewModel, "¿Qué es la fe?")
        viewModel.selectMode(EffortMode.BUSCAR)

        viewModel.retry(viewModel.block().id)
        advanceUntilIdle()

        assertEquals(EffortMode.BUSCAR_EN_DETALLE, router.calls.last().mode)
        assertEquals(EffortMode.BUSCAR, viewModel.state.value.mode)
        assertEquals("", viewModel.state.value.draft)
    }

    @Test
    fun aFailureIsNotAskedAgainByItself() = runTest {
        ErrorCode.entries.forEach { code ->
            router.calls.clear()
            router.answer = { _, _ -> EffortAnswer.Failed(code) }
            val viewModel = askInDetail()

            send(viewModel, "¿Qué es la fe?")
            advanceUntilIdle()

            assertEquals(code.name, 1, router.calls.size)
            assertEquals(BlockBody.AnswerFailed(code), viewModel.block().body)
        }
    }

    @Test
    fun buscarSinConexionSearchesTheSameTextAndFillsTheField() = runTest {
        router.answer = { mode, version ->
            if (mode == EffortMode.BUSCAR) {
                EffortAnswer.Buscar(words(version))
            } else {
                EffortAnswer.Failed(ErrorCode.NETWORK)
            }
        }
        val viewModel = askInDetail()
        send(viewModel, "luz del mundo")
        val before = viewModel.state.value.arrivals

        viewModel.useBuscar(viewModel.block().id)
        advanceUntilIdle()

        assertEquals(EffortMode.BUSCAR, router.calls.last().mode)
        assertEquals("luz del mundo", router.calls.last().query)
        assertEquals(EffortMode.BUSCAR, viewModel.state.value.mode)
        assertEquals("luz del mundo", viewModel.state.value.draft)
        assertEquals(before + 1, viewModel.state.value.arrivals)
        assertTrue(viewModel.block().body is BlockBody.Cards)
    }

    @Test
    fun buscarSinConexionKeepsWhatTheReaderIsWriting() = runTest {
        router.answer = { _, _ -> EffortAnswer.Failed(ErrorCode.NETWORK) }
        val viewModel = askInDetail()
        send(viewModel, "luz del mundo")
        viewModel.onDraftChange("otra cosa")
        val before = viewModel.state.value.arrivals

        viewModel.useBuscar(viewModel.block().id)
        advanceUntilIdle()

        assertEquals("luz del mundo", router.calls.last().query)
        assertEquals("otra cosa", viewModel.state.value.draft)
        assertEquals(before, viewModel.state.value.arrivals)
    }

    @Test
    fun endsInBannerOnlyForTheLastBlock() = runTest {
        router.answer = { _, _ -> EffortAnswer.Failed(ErrorCode.NETWORK) }
        val viewModel = askInDetail()
        assertFalse(viewModel.state.value.endsInBanner)

        send(viewModel, "primera")
        assertTrue(viewModel.state.value.endsInBanner)

        router.answer = { _, _ -> EffortAnswer.NoVerses }
        send(viewModel, "segunda")
        assertFalse(viewModel.state.value.endsInBanner)

        router.answer = { mode, _ -> EffortAnswer.Unavailable(mode) }
        send(viewModel, "tercera")
        assertTrue(viewModel.state.value.endsInBanner)
    }

    // repairing the search

    private fun unavailableSearch() {
        router.answer = { mode, _ -> EffortAnswer.Unavailable(mode) }
    }

    @Test
    fun retryAfterAnUnavailableSearchRepairsItAndThenAsks() = runTest {
        unavailableSearch()
        val viewModel = askInDetail()
        send(viewModel, "¿Qué es la fe?")
        val detail = EffortAnswer.Detalle(
            versionInfo(RV1909),
            checked,
            mapOf(43 to "Juan"),
            ChatAnswer("Dios amó.")
        )
        router.answer = { _, _ -> detail }
        router.repairGate = CompletableDeferred()

        viewModel.retry(viewModel.block().id)
        runCurrent()

        assertEquals(BlockBody.Waiting(DetallePhase.EXPANDING), viewModel.block().body)
        assertEquals(listOf("rvg_2004"), router.repairs)
        assertEquals(1, router.calls.size)

        router.repairGate?.complete(Unit)
        advanceUntilIdle()

        assertEquals(2, router.calls.size)
        assertEquals(BlockBody.Answer(checked, mapOf(43 to "Juan")), viewModel.block().body)
    }

    @Test
    fun retryAfterAnAiFailureDoesNotRepair() = runTest {
        ErrorCode.entries.forEach { code ->
            router.answer = { _, _ -> EffortAnswer.Failed(code) }
            val viewModel = askInDetail()
            send(viewModel, "¿Qué es la fe?")

            viewModel.retry(viewModel.block().id)
            advanceUntilIdle()

            assertTrue(code.name, router.repairs.isEmpty())
        }
    }

    @Test
    fun useBuscarAfterAnUnavailableSearchDoesNotRepair() = runTest {
        unavailableSearch()
        val viewModel = askInDetail()
        send(viewModel, "luz del mundo")

        viewModel.useBuscar(viewModel.block().id)
        advanceUntilIdle()

        assertTrue(router.repairs.isEmpty())
    }

    @Test
    fun anUnavailableSearchIsNotRepairedByItself() = runTest {
        unavailableSearch()
        val viewModel = askInDetail()

        send(viewModel, "¿Qué es la fe?")
        send(viewModel, "otra pregunta")
        advanceUntilIdle()

        assertTrue(router.repairs.isEmpty())
    }

    @Test
    fun aNewChatDuringARepairAsksNothing() = runTest {
        unavailableSearch()
        val viewModel = askInDetail()
        send(viewModel, "¿Qué es la fe?")
        router.repairGate = CompletableDeferred()
        viewModel.retry(viewModel.block().id)
        runCurrent()
        val asked = router.calls.size

        viewModel.arrive(CharlarArrival(EffortMode.BUSCAR, "luz"))
        router.repairGate?.complete(Unit)
        advanceUntilIdle()

        assertEquals(asked, router.calls.size)
        assertTrue(viewModel.state.value.messages.isEmpty())
    }
}
