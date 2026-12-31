package io.github.gamug.evangeliza.ui.charlar

import io.github.gamug.evangeliza.core.bible.VerseId
import io.github.gamug.evangeliza.core.text.WordSpan
import io.github.gamug.evangeliza.domain.RedactingLogger
import io.github.gamug.evangeliza.domain.charlar.AnswerBlock
import io.github.gamug.evangeliza.domain.charlar.AnswerPart
import io.github.gamug.evangeliza.domain.charlar.AnswerSection
import io.github.gamug.evangeliza.domain.charlar.CheckedAnswer
import io.github.gamug.evangeliza.domain.charlar.DetallePhase
import io.github.gamug.evangeliza.domain.charlar.EffortAnswer
import io.github.gamug.evangeliza.domain.charlar.EffortRouting
import io.github.gamug.evangeliza.domain.chats.ChatStore
import io.github.gamug.evangeliza.domain.chats.HistorySetting
import io.github.gamug.evangeliza.domain.chats.OpenSavedChat
import io.github.gamug.evangeliza.domain.chats.SavedChats
import io.github.gamug.evangeliza.domain.download.DownloadState
import io.github.gamug.evangeliza.domain.reading.ResolveReadingVersion
import io.github.gamug.evangeliza.domain.reading.VersionInfo
import io.github.gamug.evangeliza.domain.search.BuscarItem
import io.github.gamug.evangeliza.domain.search.BuscarResult
import io.github.gamug.evangeliza.domain.search.EffortMode
import io.github.gamug.evangeliza.domain.settings.ActiveVersion
import io.github.gamug.evangeliza.domain.settings.AiNotice
import io.github.gamug.evangeliza.domain.settings.SettingKey
import io.github.gamug.evangeliza.domain.settings.SettingsRepository
import io.github.gamug.evangeliza.testing.FakeChatRepository
import io.github.gamug.evangeliza.testing.FakeReadingRepository
import io.github.gamug.evangeliza.testing.FakeSettingsRepository
import io.github.gamug.evangeliza.testing.FakeVectorDownloads
import io.github.gamug.evangeliza.testing.MainDispatcherRule
import io.github.gamug.evangeliza.testing.RecordingLogSink
import io.github.gamug.evangeliza.testing.bookInfo
import io.github.gamug.evangeliza.testing.fakeVersion
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import org.junit.Rule
import org.junit.Test

internal const val RVG = "rvg_2004"
internal const val RV1909 = "rv_1909"
internal const val SKELETON_MILLIS = 300L
internal const val SIZE_1909 = 12_205_312L
internal const val SAVED_AT = 77L

/** Test helper: records the calls and answers what [answer] says, after [gate] opens. */
internal class RecordingRouter : EffortRouting {
    data class Call(val mode: EffortMode, val query: String)

    val calls = mutableListOf<Call>()
    var gate: CompletableDeferred<Unit>? = null
    val repairs = mutableListOf<String>()
    var repairGate: CompletableDeferred<Unit>? = null
    var onPhase: (DetallePhase) -> Unit = {}
    var answer: (EffortMode, VersionInfo) -> EffortAnswer = { mode, version ->
        when (mode) {
            EffortMode.BUSCAR -> EffortAnswer.Buscar(words(version))
            else -> EffortAnswer.Unavailable(mode)
        }
    }

    override suspend fun route(
        mode: EffortMode,
        query: String,
        version: VersionInfo,
        onPhase: (DetallePhase) -> Unit
    ): EffortAnswer {
        calls += Call(mode, query)
        this.onPhase = onPhase
        gate?.await()
        return answer(mode, version)
    }

    override suspend fun repairSearch(versionCode: String) {
        repairs += versionCode
        repairGate?.await()
    }
}

/** Test helper: reads of the notice wait for [gate] while it is set. */
internal class GatedSettings(private val inner: FakeSettingsRepository) : SettingsRepository {
    var gate: CompletableDeferred<Unit>? = null

    override suspend fun <T> get(key: SettingKey<T>): T? {
        val stored = inner.get(key)
        gate?.await()
        return stored
    }

    override suspend fun <T> set(key: SettingKey<T>, value: T) = inner.set(key, value)
}

internal val checked = CheckedAnswer(
    versionCode = RV1909,
    sections = listOf(
        AnswerSection(
            AnswerPart.EXPLANATION,
            listOf(AnswerBlock.Paragraph("Dios amó.", emptyList()))
        )
    ),
    dropped = 0,
    truncated = false
)

internal val item = BuscarItem(
    id = VerseId(43, 11, 35),
    reference = "Juan 11:35",
    text = "Jesús lloró",
    marks = listOf(WordSpan(0, 5)),
    exactMatch = true
)

internal fun words(
    version: VersionInfo,
    items: List<BuscarItem> = listOf(item),
    cutOff: Boolean = false
) = BuscarResult.Words(version, items, cutOff, limit = 15)

/** Test helper: the view model of Charlar over fakes, shared by the view model tests. */
@OptIn(ExperimentalCoroutinesApi::class)
abstract class CharlarViewModelFixture {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    internal val reading = FakeReadingRepository(
        fakeVersion(RVG, listOf(bookInfo(43, chapterCount = 21, name = "Juan"))),
        fakeVersion(RV1909, listOf(bookInfo(43, chapterCount = 21, name = "Juan")))
    )
    internal val active =
        ActiveVersion(FakeSettingsRepository(), RedactingLogger(RecordingLogSink()))
    internal val router = RecordingRouter()
    internal val downloads = FakeVectorDownloads()
    internal val noticeStore = FakeSettingsRepository()
    internal val noticeGate = GatedSettings(noticeStore)
    internal val notice = AiNotice(noticeGate, RedactingLogger(RecordingLogSink()))
    internal val chats = FakeChatRepository()
    internal val saveSwitch =
        HistorySetting(FakeSettingsRepository(), RedactingLogger(RecordingLogSink()))
    internal val savedChats =
        SavedChats(chats, saveSwitch, RedactingLogger(RecordingLogSink())) { SAVED_AT }
    internal val store = ChatStore(
        savedChats,
        OpenSavedChat(chats, reading, RedactingLogger(RecordingLogSink()), Dispatchers.Unconfined)
    )

    internal fun TestScope.viewModel(): CharlarViewModel {
        val viewModel = CharlarViewModel(
            router = router,
            version = CurrentVersion(ResolveReadingVersion(reading, active), active),
            vectorDownloads = downloads,
            aiNotice = notice,
            store = store,
            display = BuscarDisplay(skeletonDelay = SKELETON_MILLIS.milliseconds)
        )
        advanceUntilIdle()
        return viewModel
    }

    internal fun TestScope.events(viewModel: CharlarViewModel): List<CharlarEvent> {
        val seen = mutableListOf<CharlarEvent>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.events.collect { seen += it }
        }
        return seen
    }

    internal fun TestScope.send(viewModel: CharlarViewModel, text: String) {
        viewModel.onDraftChange(text)
        viewModel.submit()
        advanceUntilIdle()
    }

    internal fun CharlarViewModel.block(): ChatMessage.Block =
        state.value.messages.filterIsInstance<ChatMessage.Block>().last()

    internal fun TestScope.emit(code: String, state: DownloadState) {
        downloads.emit(code, state)
        advanceUntilIdle()
    }

    internal fun TestScope.viewing1909(seen: Boolean = true): CharlarViewModel {
        val viewModel = viewModel()
        if (seen) viewModel.acknowledgeNotice()
        downloads.emit(RV1909, DownloadState.Idle(SIZE_1909))
        launch { active.select(RV1909) }
        advanceUntilIdle()
        return viewModel
    }
}
