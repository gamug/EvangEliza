package io.github.gamug.evangeliza.ui.reader

import io.github.gamug.evangeliza.AppContainer
import io.github.gamug.evangeliza.data.DefaultDispatcherProvider
import io.github.gamug.evangeliza.domain.AppLogger
import io.github.gamug.evangeliza.domain.DispatcherProvider
import io.github.gamug.evangeliza.domain.KnownSecrets
import io.github.gamug.evangeliza.domain.Secret
import io.github.gamug.evangeliza.domain.annotations.Annotations
import io.github.gamug.evangeliza.domain.bible.BibleImport
import io.github.gamug.evangeliza.domain.bible.FirstRunState
import io.github.gamug.evangeliza.domain.charlar.AnswerInDetail
import io.github.gamug.evangeliza.domain.charlar.AskInDetail
import io.github.gamug.evangeliza.domain.charlar.BuildPassages
import io.github.gamug.evangeliza.domain.charlar.EffortRouter
import io.github.gamug.evangeliza.domain.charlar.EffortRouting
import io.github.gamug.evangeliza.domain.charlar.QuestionReferences
import io.github.gamug.evangeliza.domain.charlar.RetrieveVerses
import io.github.gamug.evangeliza.domain.charlar.SelectedProvider
import io.github.gamug.evangeliza.domain.chats.AddResult
import io.github.gamug.evangeliza.domain.chats.ChatRepository
import io.github.gamug.evangeliza.domain.chats.HistorySetting
import io.github.gamug.evangeliza.domain.chats.OpenedChat
import io.github.gamug.evangeliza.domain.chats.SavedChats
import io.github.gamug.evangeliza.domain.chats.SavedConversation
import io.github.gamug.evangeliza.domain.chats.SavedExchange
import io.github.gamug.evangeliza.domain.download.DownloadState
import io.github.gamug.evangeliza.domain.download.VectorDownloads
import io.github.gamug.evangeliza.domain.provider.AiProviderFactory
import io.github.gamug.evangeliza.domain.provider.ProviderKeys
import io.github.gamug.evangeliza.domain.provider.ProviderSelection
import io.github.gamug.evangeliza.domain.provider.UserKeyRepository
import io.github.gamug.evangeliza.domain.reading.ReadingProgress
import io.github.gamug.evangeliza.domain.reading.ReadingRepository
import io.github.gamug.evangeliza.domain.search.ResolveReference
import io.github.gamug.evangeliza.domain.search.SearchBuscar
import io.github.gamug.evangeliza.domain.search.SearchExactText
import io.github.gamug.evangeliza.domain.search.semantic.SearchEngineState
import io.github.gamug.evangeliza.domain.search.semantic.SearchSemantic
import io.github.gamug.evangeliza.domain.search.semantic.SemanticSearch
import io.github.gamug.evangeliza.domain.settings.ActiveVersion
import io.github.gamug.evangeliza.domain.settings.AiNotice
import io.github.gamug.evangeliza.domain.settings.ReadingPreferences
import io.github.gamug.evangeliza.domain.settings.SearchPreferences
import io.github.gamug.evangeliza.domain.settings.SettingsRepository
import io.github.gamug.evangeliza.domain.settings.TabsCardNotice
import io.github.gamug.evangeliza.domain.versions.InstalledVersion
import io.github.gamug.evangeliza.domain.versions.VersionIntegrity
import io.github.gamug.evangeliza.domain.versions.VersionRepository
import io.github.gamug.evangeliza.ui.firstrun.FakeBibleImport
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** Test helper: a container over a fake repository that logs nothing. */
class FakeAppContainer(
    override val readingRepository: ReadingRepository,
    override val tabsCard: TabsCardNotice = quietTabsCard(),
    override val readingProgress: ReadingProgress = quietReadingProgress(),
    override val readingPreferences: ReadingPreferences = quietReadingPreferences(),
    override val versionRepository: VersionRepository =
        readingRepository as? VersionRepository ?: NoVersions,
    override val annotations: Annotations = quietAnnotations(readingRepository)
) : AppContainer {
    override val dispatchers: DispatcherProvider = DefaultDispatcherProvider()
    override val logger: AppLogger = quietLogger()
    override val activeVersion: ActiveVersion = quietActiveVersion()
    override val bibleImport: BibleImport = FakeBibleImport(FirstRunState.NotNeeded)
    override val semanticSearch: SemanticSearch = IdleSemanticSearch
    override val searchPreferences: SearchPreferences =
        SearchPreferences(FakeSettingsRepository(), logger)
    override val searchSemantic: SearchSemantic =
        SearchSemantic(semanticSearch, readingRepository, searchPreferences, logger)
    private val exact by lazy { SearchExactText(ScanningExactText(readingRepository)) }
    private val resolve by lazy { ResolveReference(readingRepository, logger) }

    /** Answers in place of the router, when a test sets it before the Charlar screen starts. */
    var routing: EffortRouting? = null
    private val defaultRouting: EffortRouting by lazy {
        val buscar = SearchBuscar(resolve, exact, readingRepository, searchPreferences, logger)
        EffortRouter(buscar, readingRepository, logger, answerInDetail)
    }
    override val effortRouting: EffortRouting get() = routing ?: defaultRouting
    override var vectorDownloads: VectorDownloads = NoVectorDownloads
    override val providerKeys: ProviderKeys =
        ProviderKeys(NoUserKeys, defaultKey = "", logger = logger, knownSecrets = KnownSecrets())
    override val providerSelection: ProviderSelection =
        ProviderSelection(FakeSettingsRepository())
    override val selectedProvider: SelectedProvider by lazy {
        val noProvider = AiProviderFactory { error("no provider in this test") }
        SelectedProvider(providerSelection, providerKeys, noProvider, dispatchers.io)
    }
    override val answerInDetail: AnswerInDetail by lazy {
        val ask = AskInDetail(
            RetrieveVerses(searchSemantic, exact, searchPreferences),
            BuildPassages(readingRepository),
            QuestionReferences(resolve, readingRepository),
            logger
        )
        AnswerInDetail(ask, selectedProvider, dispatchers.io)
    }
    override val aiNotice: AiNotice by lazy { AiNotice(FakeSettingsRepository(), logger) }

    /** The saved chats; a test sets it before the Charlar screen starts. */
    override var chats: ChatRepository = NoChats

    /** Where the switch "Guardar historial" is kept; a test sets it before the first save. */
    var historyStore: SettingsRepository = FakeSettingsRepository()
    override val historySetting: HistorySetting by lazy { HistorySetting(historyStore, logger) }
    override val savedChats: SavedChats by lazy { SavedChats(chats, historySetting, logger) }
    override val debugDiagnostics: Boolean = false
}

/** Test helper: no key is ever saved. */
private object NoUserKeys : UserKeyRepository {
    override suspend fun get(providerCode: String): Secret? = null

    override suspend fun put(providerCode: String, key: Secret) = Unit

    override suspend fun remove(providerCode: String) = Unit
}

/** Test helper: every exchange is accepted and no chat is stored; the chat it is added to always exists. */
private object NoChats : ChatRepository {
    override suspend fun add(conversationId: Long?, exchange: SavedExchange, at: Long) =
        AddResult.Added(conversationId ?: 1L)

    override suspend fun list(): List<SavedConversation> = emptyList()

    override suspend fun open(id: Long): OpenedChat? = null

    override suspend fun rename(id: Long, title: String) = false

    override suspend fun delete(id: Long) = false

    override suspend fun deleteAll() = Unit

    override suspend fun count() = 0

    override suspend fun exists(id: Long) = true
}

/** Test helper: nothing is downloadable. */
private object NoVectorDownloads : VectorDownloads {
    private val notDownloadable = MutableStateFlow<DownloadState>(DownloadState.NotDownloadable)

    override fun state(versionCode: String): StateFlow<DownloadState> = notDownloadable

    override fun start(versionCode: String): Boolean = false

    override fun pause(versionCode: String) = Unit

    override fun cancel(versionCode: String) = Unit

    override fun discard(versionCode: String) = Unit
}

/** Test helper: meaning search that never loads. */
private object IdleSemanticSearch : SemanticSearch {
    override val state: StateFlow<SearchEngineState> = MutableStateFlow(SearchEngineState.Idle)

    override fun start() = Unit

    override suspend fun repair(versionCode: String) = Unit

    override suspend fun awaitEngine(versionCode: String): SearchEngineState = state.value
}

/** Test helper: a version repository that holds nothing. */
private object NoVersions : VersionRepository {
    override suspend fun installed(): List<InstalledVersion> = emptyList()

    override suspend fun integrity(code: String): VersionIntegrity? = null
}

/** Test helper: a repository with an invented two-chapter Génesis. */
fun twoChapterRepository(): FakeReadingRepository = FakeReadingRepository(
    fakeVersion("rvg_2004", listOf(bookInfo(1, chapterCount = 2, name = "Génesis")))
)
