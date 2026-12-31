package io.github.gamug.evangeliza.ui.chats

import io.github.gamug.evangeliza.domain.ErrorCode
import io.github.gamug.evangeliza.domain.RedactingLogger
import io.github.gamug.evangeliza.domain.chats.ChatMessage
import io.github.gamug.evangeliza.domain.chats.HistorySetting
import io.github.gamug.evangeliza.domain.chats.MessageRole
import io.github.gamug.evangeliza.domain.chats.SavedChats
import io.github.gamug.evangeliza.domain.chats.SavedExchange
import io.github.gamug.evangeliza.domain.search.EffortMode
import io.github.gamug.evangeliza.testing.FakeChatRepository
import io.github.gamug.evangeliza.testing.FakeSettingsRepository
import io.github.gamug.evangeliza.testing.MainDispatcherRule
import io.github.gamug.evangeliza.testing.RecordingLogSink
import io.github.gamug.evangeliza.ui.history.HistoryGroup
import java.time.LocalDateTime
import java.time.ZoneId
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

private val BOGOTA: ZoneId = ZoneId.of("America/Bogota")
private const val SKELETON = 300L

private fun at(month: Int, day: Int, hour: Int) =
    LocalDateTime.of(2026, month, day, hour, 0).atZone(BOGOTA).toInstant().toEpochMilli()

private val NOW = at(12, 17, 12)

/** The list and the switch of the drawer of saved chats (WI-032, answers 83 to 85). */
@OptIn(ExperimentalCoroutinesApi::class)
class SavedChatsViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = FakeChatRepository()
    private val settings = FakeSettingsRepository()
    private val logger = RedactingLogger(RecordingLogSink())
    private val history = HistorySetting(settings, logger)
    private val saved = SavedChats(repository, history, logger) { NOW }

    private fun viewModel() = SavedChatsViewModel(
        chats = repository,
        saved = saved,
        history = history,
        clock = { NOW },
        zone = { BOGOTA },
        skeletonDelay = SKELETON.milliseconds
    )

    private fun TestScope.following(viewModel: SavedChatsViewModel): Job =
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.follow()
        }

    private fun seed(title: String, updatedAt: Long) =
        repository.seed(title, EffortMode.BUSCAR, emptyList(), updatedAt)

    private fun exchange(title: String) = SavedExchange(
        title,
        EffortMode.BUSCAR,
        listOf(ChatMessage(0, MessageRole.USER, "pregunta inventada"))
    )

    private fun SavedChatsViewModel.titles(): List<String> =
        (state.value.list as SavedChatsList.Loaded).sections.flatMap { s ->
            s.entries.map { it.title }
        }

    @Test
    fun beforeAnyReadTheListWaitsAndTheSwitchShowsOn() {
        val state = viewModel().state.value

        assertEquals(SavedChatsList.Waiting, state.list)
        assertTrue(state.saving)
        assertNull(state.failure)
    }

    @Test
    fun chatsComeInGroupsByDayNewestFirstInTheZoneOfTheClock() = runTest {
        seed("viejo", at(11, 1, 9))
        seed("esta semana", at(12, 14, 9))
        seed("ayer", at(12, 16, 19))
        seed("hoy temprano", at(12, 17, 8))
        seed("hoy tarde", at(12, 17, 11))
        val viewModel = viewModel()

        following(viewModel)
        advanceUntilIdle()

        val loaded = viewModel.state.value.list as SavedChatsList.Loaded
        assertEquals(BOGOTA, loaded.zone)
        assertEquals(
            listOf(
                HistoryGroup.TODAY to listOf("hoy tarde", "hoy temprano"),
                HistoryGroup.YESTERDAY to listOf("ayer"),
                HistoryGroup.THIS_WEEK to listOf("esta semana"),
                HistoryGroup.OLDER to listOf("viejo")
            ),
            loaded.sections.map { s -> s.group to s.entries.map { it.title } }
        )
    }

    @Test
    fun anUnknownModeReachesTheRowAsUnknown() = runTest {
        val id = seed("raro", at(12, 17, 9))
        repository.unknownModes += id
        val viewModel = viewModel()

        following(viewModel)
        advanceUntilIdle()

        val row = (viewModel.state.value.list as SavedChatsList.Loaded).sections.single()
            .entries.single()
        assertEquals(false, row.modeKnown)
    }

    @Test
    fun nothingShowsBeforeThreeHundredMillisecondsAndPlaceholdersShowAfter() = runTest {
        repository.listGate = CompletableDeferred()
        val viewModel = viewModel()

        following(viewModel)
        advanceTimeBy(SKELETON - 1)
        runCurrent()
        assertEquals(SavedChatsList.Waiting, viewModel.state.value.list)

        advanceTimeBy(1)
        runCurrent()
        assertEquals(SavedChatsList.Loading, viewModel.state.value.list)

        seed("hoy", at(12, 17, 9))
        repository.listGate?.complete(Unit)
        advanceUntilIdle()
        assertEquals(listOf("hoy"), viewModel.titles())
    }

    @Test
    fun aListThatArrivesInTimeNeverShowsPlaceholders() = runTest {
        seed("hoy", at(12, 17, 9))
        val viewModel = viewModel()

        following(viewModel)
        runCurrent()

        assertEquals(listOf("hoy"), viewModel.titles())
        advanceTimeBy(SKELETON * 2)
        runCurrent()
        assertTrue(viewModel.state.value.list is SavedChatsList.Loaded)
    }

    @Test
    fun noChatsIsEmpty() = runTest {
        val viewModel = viewModel()

        following(viewModel)
        advanceUntilIdle()

        assertEquals(SavedChatsList.Empty, viewModel.state.value.list)
    }

    @Test
    fun aFailedReadIsAnErrorAndReintentarReadsAgain() = runTest {
        repository.failList = ErrorCode.STORAGE
        seed("hoy", at(12, 17, 9))
        val viewModel = viewModel()
        following(viewModel)
        advanceUntilIdle()
        assertEquals(SavedChatsList.Error, viewModel.state.value.list)

        repository.failList = null
        repository.listGate = CompletableDeferred()
        viewModel.refresh()
        runCurrent()
        assertEquals(SavedChatsList.Waiting, viewModel.state.value.list)

        advanceTimeBy(SKELETON)
        runCurrent()
        assertEquals(SavedChatsList.Loading, viewModel.state.value.list)

        repository.listGate?.complete(Unit)
        advanceUntilIdle()
        assertEquals(listOf("hoy"), viewModel.titles())
    }

    @Test
    fun rowsStayWhileTheListIsReadAgainAndTheNewChatAppearsAfter() = runTest {
        seed("primero", at(12, 17, 9))
        val viewModel = viewModel()
        following(viewModel)
        advanceUntilIdle()

        repository.listGate = CompletableDeferred()
        saved.add(null, exchange("segundo"))
        advanceTimeBy(SKELETON * 2)
        runCurrent()
        assertEquals(listOf("primero"), viewModel.titles())

        repository.listGate?.complete(Unit)
        advanceUntilIdle()
        assertEquals(listOf("segundo", "primero"), viewModel.titles())
    }

    @Test
    fun aSaveWhileFollowingRefreshesTheListOnceAndEmptyBecomesLoaded() = runTest {
        val viewModel = viewModel()
        following(viewModel)
        advanceUntilIdle()
        assertEquals(SavedChatsList.Empty, viewModel.state.value.list)
        val reads = repository.listed

        saved.add(null, exchange("nuevo"))
        advanceUntilIdle()

        assertEquals(reads + 1, repository.listed)
        assertEquals(listOf("nuevo"), viewModel.titles())
    }

    @Test
    fun onceFollowingStopsNothingIsRead() = runTest {
        val viewModel = viewModel()
        val job = following(viewModel)
        advanceUntilIdle()
        val reads = repository.listed

        job.cancel()
        saved.add(null, exchange("nuevo"))
        advanceUntilIdle()

        assertEquals(reads, repository.listed)
    }

    @Test
    fun theSwitchFollowsTheStoredValueInBothDirections() = runTest {
        val viewModel = viewModel()
        following(viewModel)
        advanceUntilIdle()
        assertTrue(viewModel.state.value.saving)

        viewModel.setSaving(false)
        advanceUntilIdle()
        assertEquals(false, viewModel.state.value.saving)
        assertEquals("off", settings.stored.values.single())

        viewModel.setSaving(true)
        advanceUntilIdle()
        assertTrue(viewModel.state.value.saving)
        assertNull(viewModel.state.value.failure)
    }

    @Test
    fun anUnreadableSwitchShowsOff() = runTest {
        settings.failReads = true
        val viewModel = viewModel()

        following(viewModel)
        advanceUntilIdle()

        assertEquals(false, viewModel.state.value.saving)

        settings.failReads = false
        viewModel.setSaving(true)
        advanceUntilIdle()
        assertTrue(viewModel.state.value.saving)
    }

    @Test
    fun aChangeThatCannotBeStoredKeepsTheValueAndShowsTheNotice() = runTest {
        val viewModel = viewModel()
        following(viewModel)
        advanceUntilIdle()
        settings.failWrites = true

        viewModel.setSaving(false)
        advanceUntilIdle()

        assertTrue(viewModel.state.value.saving)
        assertEquals(SwitchFailure(target = false, attempt = 1), viewModel.state.value.failure)
    }

    @Test
    fun retryRepeatsTheSameTargetAndASecondFailureShowsAgain() = runTest {
        val viewModel = viewModel()
        following(viewModel)
        advanceUntilIdle()
        settings.failWrites = true
        viewModel.setSaving(false)
        advanceUntilIdle()
        val first = viewModel.state.value.failure

        viewModel.retrySaving()
        advanceUntilIdle()
        val second = viewModel.state.value.failure

        assertEquals(SwitchFailure(target = false, attempt = 2), second)
        assertTrue(first != second)

        settings.failWrites = false
        viewModel.retrySaving()
        advanceUntilIdle()
        assertEquals(false, viewModel.state.value.saving)
        assertNull(viewModel.state.value.failure)
    }

    @Test
    fun dismissingTheNoticeClearsItAndRetryThenDoesNothing() = runTest {
        val viewModel = viewModel()
        following(viewModel)
        advanceUntilIdle()
        settings.failWrites = true
        viewModel.setSaving(false)
        advanceUntilIdle()

        viewModel.dismissFailure()
        viewModel.retrySaving()
        advanceUntilIdle()

        assertNull(viewModel.state.value.failure)
        assertEquals(1, settings.writes)
    }
}
