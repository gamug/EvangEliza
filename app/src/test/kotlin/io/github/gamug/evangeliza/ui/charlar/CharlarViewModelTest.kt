package io.github.gamug.evangeliza.ui.charlar

import io.github.gamug.evangeliza.core.bible.VerseId
import io.github.gamug.evangeliza.core.text.WordSpan
import io.github.gamug.evangeliza.domain.RedactingLogger
import io.github.gamug.evangeliza.domain.download.DownloadState
import io.github.gamug.evangeliza.domain.download.FailureReason
import io.github.gamug.evangeliza.domain.reading.ResolveReadingVersion
import io.github.gamug.evangeliza.domain.reading.VersionInfo
import io.github.gamug.evangeliza.domain.search.BuscarItem
import io.github.gamug.evangeliza.domain.search.BuscarResult
import io.github.gamug.evangeliza.domain.search.EffortAnswer
import io.github.gamug.evangeliza.domain.search.EffortMode
import io.github.gamug.evangeliza.domain.search.EffortRouting
import io.github.gamug.evangeliza.domain.search.PassageTarget
import io.github.gamug.evangeliza.domain.settings.ActiveVersion
import io.github.gamug.evangeliza.testing.FakeReadingRepository
import io.github.gamug.evangeliza.testing.FakeSettingsRepository
import io.github.gamug.evangeliza.testing.FakeVectorDownloads
import io.github.gamug.evangeliza.testing.MainDispatcherRule
import io.github.gamug.evangeliza.testing.RecordingLogSink
import io.github.gamug.evangeliza.testing.bookInfo
import io.github.gamug.evangeliza.testing.fakeVersion
import io.github.gamug.evangeliza.ui.navigation.CharlarArrival
import io.github.gamug.evangeliza.ui.navigation.PassageLink
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

private const val RVG = "rvg_2004"
private const val RV1909 = "rv_1909"
private const val SKELETON_MILLIS = 300L
private const val SIZE_1909 = 12_205_312L

/** Test helper: records the calls and answers what [answer] says, after [gate] opens. */
private class RecordingRouter : EffortRouting {
    data class Call(val mode: EffortMode, val query: String)

    val calls = mutableListOf<Call>()
    var gate: CompletableDeferred<Unit>? = null
    var answer: (EffortMode, VersionInfo) -> EffortAnswer = { mode, version ->
        when (mode) {
            EffortMode.BUSCAR -> EffortAnswer.Buscar(words(version))
            else -> EffortAnswer.Unavailable(mode)
        }
    }

    override suspend fun route(
        mode: EffortMode,
        query: String,
        version: VersionInfo
    ): EffortAnswer {
        calls += Call(mode, query)
        gate?.await()
        return answer(mode, version)
    }
}

private val item = BuscarItem(
    id = VerseId(43, 11, 35),
    reference = "Juan 11:35",
    text = "Jesús lloró",
    marks = listOf(WordSpan(0, 5)),
    exactMatch = true
)

private fun words(
    version: VersionInfo,
    items: List<BuscarItem> = listOf(item),
    cutOff: Boolean = false
) = BuscarResult.Words(version, items, cutOff, limit = 15)

@OptIn(ExperimentalCoroutinesApi::class)
class CharlarViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val reading = FakeReadingRepository(
        fakeVersion(RVG, listOf(bookInfo(43, chapterCount = 21, name = "Juan"))),
        fakeVersion(RV1909, listOf(bookInfo(43, chapterCount = 21, name = "Juan")))
    )
    private val active =
        ActiveVersion(FakeSettingsRepository(), RedactingLogger(RecordingLogSink()))
    private val router = RecordingRouter()
    private val downloads = FakeVectorDownloads()

    private fun TestScope.viewModel(): CharlarViewModel {
        val viewModel = CharlarViewModel(
            router = router,
            resolveVersion = ResolveReadingVersion(reading, active),
            activeVersion = active,
            vectorDownloads = downloads,
            skeletonDelay = SKELETON_MILLIS.milliseconds
        )
        advanceUntilIdle()
        return viewModel
    }

    private fun TestScope.events(viewModel: CharlarViewModel): List<CharlarEvent> {
        val seen = mutableListOf<CharlarEvent>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.events.collect { seen += it }
        }
        return seen
    }

    private fun TestScope.send(viewModel: CharlarViewModel, text: String) {
        viewModel.onDraftChange(text)
        viewModel.submit()
        advanceUntilIdle()
    }

    private fun CharlarViewModel.block(): ChatMessage.Block =
        state.value.messages.filterIsInstance<ChatMessage.Block>().last()

    @Test
    fun startsInBuscarWithTheVersionNameAndAnEmptyChat() = runTest {
        val viewModel = viewModel()

        val state = viewModel.state.value
        assertEquals(EffortMode.BUSCAR, state.mode)
        assertEquals("Reina Valera Gómez 2004", state.versionName)
        assertEquals("", state.draft)
        assertTrue(state.messages.isEmpty())
        assertFalse(state.busy)
    }

    @Test
    fun aBlankFieldSendsNothing() = runTest {
        val viewModel = viewModel()

        send(viewModel, "   ")

        assertTrue(router.calls.isEmpty())
        assertTrue(viewModel.state.value.messages.isEmpty())
    }

    @Test
    fun noSkeletonBeforeTheDelayAndSkeletonAtIt() = runTest {
        router.gate = CompletableDeferred()
        val viewModel = viewModel()
        viewModel.onDraftChange("luz")

        viewModel.submit()
        advanceTimeBy(SKELETON_MILLIS - 1)
        runCurrent()
        assertEquals(BlockBody.Searching(skeleton = false), viewModel.block().body)

        advanceTimeBy(1)
        runCurrent()
        assertEquals(BlockBody.Searching(skeleton = true), viewModel.block().body)
        assertTrue(viewModel.state.value.busy)
    }

    @Test
    fun anAnswerBeforeTheDelayNeverShowsTheSkeleton() = runTest {
        router.gate = CompletableDeferred()
        val viewModel = viewModel()
        val bodies = mutableListOf<BlockBody>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.state.collect { state ->
                state.messages.filterIsInstance<ChatMessage.Block>().forEach { bodies += it.body }
            }
        }
        viewModel.onDraftChange("luz")

        viewModel.submit()
        advanceTimeBy(100)
        router.gate?.complete(Unit)
        advanceTimeBy(SKELETON_MILLIS * 2)
        runCurrent()

        assertFalse(bodies.contains(BlockBody.Searching(skeleton = true)))
        assertTrue(viewModel.block().body is BlockBody.Cards)
    }

    @Test
    fun wordsBecomeCardsAndTheTextStaysInTheField() = runTest {
        val viewModel = viewModel()

        send(viewModel, "Jesús lloró")

        val state = viewModel.state.value
        assertEquals(
            listOf("Jesús lloró"),
            state.messages.filterIsInstance<ChatMessage.Query>().map {
                it.text
            }
        )
        assertEquals(
            BlockBody.Cards(listOf(item), cutOff = false, limit = 15),
            viewModel.block().body
        )
        assertEquals("Reina Valera Gómez 2004", viewModel.block().versionName)
        assertEquals("Jesús lloró", state.draft)
        assertFalse(state.busy)
    }

    @Test
    fun noPassagesShowTheEmptyBlock() = runTest {
        router.answer = { _, version ->
            EffortAnswer.Buscar(words(version, items = emptyList()))
        }
        val viewModel = viewModel()

        send(viewModel, "qwerty")

        assertEquals(BlockBody.NoResults, viewModel.block().body)
    }

    @Test
    fun aCutOffListKeepsTheLimitForTheNote() = runTest {
        router.answer = { _, version ->
            EffortAnswer.Buscar(BuscarResult.Words(version, listOf(item), cutOff = true, limit = 5))
        }
        val viewModel = viewModel()

        send(viewModel, "luz")

        assertEquals(
            BlockBody.Cards(listOf(item), cutOff = true, limit = 5),
            viewModel.block().body
        )
    }

    @Test
    fun tooManyWordsAndFailureHaveTheirOwnBlocks() = runTest {
        router.answer = { _, version -> EffortAnswer.Buscar(BuscarResult.TooManyWords(version)) }
        val viewModel = viewModel()
        send(viewModel, "luz")
        assertEquals(BlockBody.TooManyWords, viewModel.block().body)

        router.answer = { _, version -> EffortAnswer.Buscar(BuscarResult.Failed(version)) }
        send(viewModel, "paz")

        assertEquals(BlockBody.Failed, viewModel.block().body)
    }

    @Test
    fun aReferenceOpensThePassageThenShowsItsCards() = runTest {
        router.answer = { _, version ->
            EffortAnswer.Buscar(
                BuscarResult.Reference(version, PassageTarget(43, 3, 16), listOf(item), false, 15)
            )
        }
        val viewModel = viewModel()
        val seen = events(viewModel)

        send(viewModel, "Juan 3:16")

        assertEquals(
            listOf<CharlarEvent>(
                CharlarEvent.OpenPassage(PassageLink(PassageTarget(43, 3, 16), flash = true))
            ),
            seen
        )
        assertTrue(viewModel.block().body is BlockBody.Cards)
    }

    @Test
    fun aWholeChapterOpensWithoutFlash() = runTest {
        router.answer = { _, version ->
            EffortAnswer.Buscar(
                BuscarResult.Reference(version, PassageTarget(43, 3, null), listOf(item), false, 15)
            )
        }
        val viewModel = viewModel()
        val seen = events(viewModel)

        send(viewModel, "Juan 3")

        assertEquals(
            listOf<CharlarEvent>(
                CharlarEvent.OpenPassage(PassageLink(PassageTarget(43, 3, null), flash = false))
            ),
            seen
        )
    }

    @Test
    fun aMissingPassageOpensTheReaderAndLeavesOnlyTheBubble() = runTest {
        router.answer = { _, version ->
            EffortAnswer.Buscar(BuscarResult.MissingReference(version, PassageTarget(43, 22, null)))
        }
        val viewModel = viewModel()
        val seen = events(viewModel)

        send(viewModel, "Juan 22")

        assertEquals(
            listOf<CharlarEvent>(
                CharlarEvent.OpenPassage(PassageLink(PassageTarget(43, 22, null), flash = false))
            ),
            seen
        )
        assertEquals(1, viewModel.state.value.messages.size)
        assertTrue(viewModel.state.value.messages.single() is ChatMessage.Query)
        assertFalse(viewModel.state.value.busy)
    }

    @Test
    fun theModeThatIsNotAvailableIsIgnored() = runTest {
        val viewModel = viewModel()
        val seen = events(viewModel)

        viewModel.selectMode(EffortMode.PENSAMIENTO_PROFUNDO)
        advanceUntilIdle()

        assertEquals(EffortMode.BUSCAR, viewModel.state.value.mode)
        assertTrue(seen.isEmpty())
    }

    @Test
    fun aModeChangeIsAnnouncedAndKeepsTheEarlierMessages() = runTest {
        val viewModel = viewModel()
        send(viewModel, "luz")
        val before = viewModel.state.value.messages
        val seen = events(viewModel)

        viewModel.selectMode(EffortMode.BUSCAR_EN_DETALLE)
        advanceUntilIdle()

        assertEquals(EffortMode.BUSCAR_EN_DETALLE, viewModel.state.value.mode)
        assertEquals(before, viewModel.state.value.messages)
        assertEquals(
            listOf<CharlarEvent>(CharlarEvent.ModeAnnounced(EffortMode.BUSCAR_EN_DETALLE)),
            seen
        )
    }

    @Test
    fun anAiModeShowsTheUnavailableBanner() = runTest {
        val viewModel = viewModel()
        viewModel.selectMode(EffortMode.BUSCAR_EN_DETALLE)

        send(viewModel, "¿Qué es la fe?")

        assertEquals(BlockBody.Unavailable(EffortMode.BUSCAR_EN_DETALLE), viewModel.block().body)
        assertEquals(EffortMode.BUSCAR_EN_DETALLE, router.calls.single().mode)
    }

    @Test
    fun useBuscarSearchesTheSameTextInPlaceOfTheBanner() = runTest {
        val viewModel = viewModel()
        viewModel.selectMode(EffortMode.BUSCAR_EN_DETALLE)
        send(viewModel, "luz")
        val blockId = viewModel.block().id

        viewModel.useBuscar(blockId)
        advanceUntilIdle()

        val state = viewModel.state.value
        assertEquals(EffortMode.BUSCAR, state.mode)
        assertEquals(2, state.messages.size)
        assertEquals(
            EffortMode.BUSCAR,
            state.messages.filterIsInstance<ChatMessage.Query>().single().mode
        )
        assertTrue(viewModel.block().body is BlockBody.Cards)
        assertEquals(RecordingRouter.Call(EffortMode.BUSCAR, "luz"), router.calls.last())
    }

    @Test
    fun retryAsksAgainInTheModeOfTheMessage() = runTest {
        val viewModel = viewModel()
        viewModel.selectMode(EffortMode.BUSCAR_EN_DETALLE)
        send(viewModel, "luz")

        viewModel.retry(viewModel.block().id)
        advanceUntilIdle()

        assertEquals(2, router.calls.size)
        assertEquals(RecordingRouter.Call(EffortMode.BUSCAR_EN_DETALLE, "luz"), router.calls.last())
        assertEquals(2, viewModel.state.value.messages.size)
    }

    @Test
    fun anArrivalStartsANewChatWithoutRunningAnything() = runTest {
        val viewModel = viewModel()
        send(viewModel, "luz")
        val calls = router.calls.size
        val seen = events(viewModel)

        viewModel.arrive(
            CharlarArrival(EffortMode.BUSCAR_EN_DETALLE, "Pasajes relacionados con Juan 3:16")
        )
        advanceUntilIdle()

        val state = viewModel.state.value
        assertTrue(state.messages.isEmpty())
        assertEquals(EffortMode.BUSCAR_EN_DETALLE, state.mode)
        assertEquals("Pasajes relacionados con Juan 3:16", state.draft)
        assertEquals(calls, router.calls.size)
        assertEquals(listOf<CharlarEvent>(CharlarEvent.FocusField), seen)
    }

    @Test
    fun aVersionChangeKeepsTheOldBlocksAndTheirNames() = runTest {
        val viewModel = viewModel()
        send(viewModel, "luz")
        val old = viewModel.block()

        active.select(RV1909)
        advanceUntilIdle()
        send(viewModel, "paz")
        val seen = events(viewModel)
        viewModel.openPassage(item, old)
        viewModel.openPassage(item, viewModel.block())
        advanceUntilIdle()

        assertEquals("Reina Valera 1909", viewModel.state.value.versionName)
        assertEquals(
            "Reina Valera Gómez 2004",
            viewModel.state.value.messages.filterIsInstance<ChatMessage.Block>().first().versionName
        )
        assertEquals("Reina Valera 1909", viewModel.block().versionName)
        val target = PassageTarget(43, 11, 35)
        assertEquals(
            listOf<CharlarEvent>(
                CharlarEvent.OpenPassage(PassageLink(target, flash = false)),
                CharlarEvent.OpenPassage(PassageLink(target, flash = true))
            ),
            seen
        )
    }

    @Test
    fun aSecondSendWhileBusyIsIgnored() = runTest {
        router.gate = CompletableDeferred()
        val viewModel = viewModel()
        viewModel.onDraftChange("luz")

        viewModel.submit()
        viewModel.submit()
        runCurrent()

        assertEquals(1, router.calls.size)
        assertEquals(2, viewModel.state.value.messages.size)
    }

    private fun TestScope.emit(code: String, state: DownloadState) {
        downloads.emit(code, state)
        advanceUntilIdle()
    }

    private fun TestScope.viewing1909(): CharlarViewModel {
        val viewModel = viewModel()
        downloads.emit(RV1909, DownloadState.Idle(SIZE_1909))
        launch { active.select(RV1909) }
        advanceUntilIdle()
        return viewModel
    }

    @Test
    fun theCardFollowsTheActiveVersion() = runTest {
        val viewModel = viewing1909()

        assertEquals(
            DownloadCard.Offer("Reina Valera 1909", SIZE_1909),
            viewModel.state.value.download
        )
    }

    @Test
    fun theCardShowsOnlyOutsideBuscar() = runTest {
        val viewModel = viewing1909()

        assertNull(viewModel.state.value.visibleDownloadCard())

        viewModel.selectMode(EffortMode.BUSCAR_EN_DETALLE)

        assertEquals(
            DownloadCard.Offer("Reina Valera 1909", SIZE_1909),
            viewModel.state.value.visibleDownloadCard()
        )
    }

    @Test
    fun aBundledVersionAndAnInstalledOneOnOpenGiveNoCard() = runTest {
        val viewModel = viewModel()
        assertNull(viewModel.state.value.download)

        downloads.emit(RV1909, DownloadState.Installed)
        launch { active.select(RV1909) }
        advanceUntilIdle()

        assertNull(viewModel.state.value.download)
    }

    @Test
    fun aVersionChangeResetsTheCardAndFollowsTheNewCode() = runTest {
        val viewModel = viewing1909()

        launch { active.select(RVG) }
        advanceUntilIdle()
        assertNull(viewModel.state.value.download)

        launch { active.select(RV1909) }
        advanceUntilIdle()
        assertEquals(
            DownloadCard.Offer("Reina Valera 1909", SIZE_1909),
            viewModel.state.value.download
        )
    }

    @Test
    fun theTapsReachTheDownloadsWithTheCurrentCode() = runTest {
        val viewModel = viewing1909()

        viewModel.download.download()
        viewModel.download.pause()
        viewModel.download.cancel()

        assertEquals(listOf(RV1909), downloads.started)
        assertEquals(listOf(RV1909), downloads.paused)
        assertEquals(listOf(RV1909), downloads.cancelled)
    }

    @Test
    fun aStartThatIsRefusedChangesNothing() = runTest {
        val viewModel = viewing1909()
        downloads.startResult = false

        viewModel.download.download()
        advanceUntilIdle()

        assertEquals(listOf(RV1909), downloads.started)
        assertEquals(
            DownloadCard.Offer("Reina Valera 1909", SIZE_1909),
            viewModel.state.value.download
        )
    }

    @Test
    fun verifyingThenInstalledGivesTheDoneCardAndDismissClearsIt() = runTest {
        val viewModel = viewing1909()

        emit(RV1909, DownloadState.Verifying)
        assertEquals(DownloadCard.Verifying("Reina Valera 1909"), viewModel.state.value.download)
        emit(RV1909, DownloadState.Installed)
        assertEquals(DownloadCard.Done("Reina Valera 1909"), viewModel.state.value.download)

        viewModel.download.dismiss()
        advanceUntilIdle()

        assertNull(viewModel.state.value.download)
    }

    @Test
    fun dismissDoesNothingOnAnotherCard() = runTest {
        val viewModel = viewing1909()

        viewModel.download.dismiss()
        advanceUntilIdle()

        assertEquals(
            DownloadCard.Offer("Reina Valera 1909", SIZE_1909),
            viewModel.state.value.download
        )
    }

    @Test
    fun sendingAMessageClearsTheDoneCard() = runTest {
        val viewModel = viewing1909()
        emit(RV1909, DownloadState.Verifying)
        emit(RV1909, DownloadState.Installed)

        send(viewModel, "luz")

        assertNull(viewModel.state.value.download)
    }

    @Test
    fun aFailedCheckGivesTheInvalidFileCard() = runTest {
        val viewModel = viewing1909()

        emit(RV1909, DownloadState.Failed(FailureReason.CHECK_FAILED))

        assertEquals(
            DownloadCard.Problem("Reina Valera 1909", DownloadProblem.CHECK_FAILED),
            viewModel.state.value.download
        )
    }

    @Test
    fun theAnnouncementsArriveInAnAiModeAndNeverInBuscar() = runTest {
        val viewModel = viewing1909()
        val seen = events(viewModel)

        emit(RV1909, DownloadState.Downloading(0, SIZE_1909))
        assertTrue(seen.none { it is CharlarEvent.DownloadAnnounced })

        viewModel.selectMode(EffortMode.BUSCAR_EN_DETALLE)
        emit(RV1909, DownloadState.Paused(1, SIZE_1909))

        assertEquals(
            listOf(CharlarEvent.DownloadAnnounced(DownloadAnnouncement.Paused)),
            seen.filterIsInstance<CharlarEvent.DownloadAnnounced>()
        )
    }
}
