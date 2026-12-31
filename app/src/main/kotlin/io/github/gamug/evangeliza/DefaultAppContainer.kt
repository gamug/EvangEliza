package io.github.gamug.evangeliza

import android.app.Application
import android.content.pm.ApplicationInfo
import io.github.gamug.evangeliza.data.AndroidLogSink
import io.github.gamug.evangeliza.data.DefaultDispatcherProvider
import io.github.gamug.evangeliza.data.annotations.RoomBookmarkRepository
import io.github.gamug.evangeliza.data.annotations.RoomHighlightRepository
import io.github.gamug.evangeliza.data.annotations.RoomNoteRepository
import io.github.gamug.evangeliza.data.bible.ApplicationAssets
import io.github.gamug.evangeliza.data.bible.AssetBibleSource
import io.github.gamug.evangeliza.data.bible.RoomBibleStore
import io.github.gamug.evangeliza.data.chats.RoomChatRepository
import io.github.gamug.evangeliza.data.db.DatabaseFactory
import io.github.gamug.evangeliza.data.download.DefaultVectorDownloads
import io.github.gamug.evangeliza.data.download.OkHttpRangeSource
import io.github.gamug.evangeliza.data.download.VectorDownloader
import io.github.gamug.evangeliza.data.download.VectorFileLayout
import io.github.gamug.evangeliza.data.download.VectorManifest
import io.github.gamug.evangeliza.data.keys.AesGcmSecretCipher
import io.github.gamug.evangeliza.data.keys.AndroidKeystoreKeySource
import io.github.gamug.evangeliza.data.keys.RoomUserKeyRepository
import io.github.gamug.evangeliza.data.provider.DefaultAiProviderFactory
import io.github.gamug.evangeliza.data.reading.RoomReadingProgressRepository
import io.github.gamug.evangeliza.data.reading.RoomReadingRepository
import io.github.gamug.evangeliza.data.search.RoomExactTextRepository
import io.github.gamug.evangeliza.data.search.semantic.FileSearchIndexLoader
import io.github.gamug.evangeliza.data.search.semantic.FileSearchModelLoader
import io.github.gamug.evangeliza.data.search.semantic.InstalledIndexFiles
import io.github.gamug.evangeliza.data.search.semantic.SearchAssetInstaller
import io.github.gamug.evangeliza.data.search.semantic.availableBytes
import io.github.gamug.evangeliza.data.settings.RoomSettingsRepository
import io.github.gamug.evangeliza.data.versions.RoomVersionRepository
import io.github.gamug.evangeliza.domain.AppLogger
import io.github.gamug.evangeliza.domain.DispatcherProvider
import io.github.gamug.evangeliza.domain.KnownSecrets
import io.github.gamug.evangeliza.domain.RedactingLogger
import io.github.gamug.evangeliza.domain.Secret
import io.github.gamug.evangeliza.domain.SecretCipher
import io.github.gamug.evangeliza.domain.annotations.AnnotationWrites
import io.github.gamug.evangeliza.domain.annotations.Annotations
import io.github.gamug.evangeliza.domain.annotations.Bookmarks
import io.github.gamug.evangeliza.domain.annotations.GetChapterAnnotations
import io.github.gamug.evangeliza.domain.annotations.Highlights
import io.github.gamug.evangeliza.domain.annotations.ListAnnotations
import io.github.gamug.evangeliza.domain.annotations.Notes
import io.github.gamug.evangeliza.domain.bible.BibleImport
import io.github.gamug.evangeliza.domain.bible.BibleImporter
import io.github.gamug.evangeliza.domain.bible.DefaultBibleImport
import io.github.gamug.evangeliza.domain.charlar.AnswerInDetail
import io.github.gamug.evangeliza.domain.charlar.AskInDetail
import io.github.gamug.evangeliza.domain.charlar.BuildPassages
import io.github.gamug.evangeliza.domain.charlar.EffortRouter
import io.github.gamug.evangeliza.domain.charlar.EffortRouting
import io.github.gamug.evangeliza.domain.charlar.QuestionReferences
import io.github.gamug.evangeliza.domain.charlar.RetrieveVerses
import io.github.gamug.evangeliza.domain.charlar.SelectedProvider
import io.github.gamug.evangeliza.domain.chats.ChatRepository
import io.github.gamug.evangeliza.domain.chats.HistorySetting
import io.github.gamug.evangeliza.domain.chats.SavedChats
import io.github.gamug.evangeliza.domain.download.VectorDownloads
import io.github.gamug.evangeliza.domain.provider.AiProviderFactory
import io.github.gamug.evangeliza.domain.provider.ProviderKeys
import io.github.gamug.evangeliza.domain.provider.ProviderSelection
import io.github.gamug.evangeliza.domain.reading.ReadingProgress
import io.github.gamug.evangeliza.domain.reading.ReadingRepository
import io.github.gamug.evangeliza.domain.search.ResolveReference
import io.github.gamug.evangeliza.domain.search.SearchBuscar
import io.github.gamug.evangeliza.domain.search.SearchExactText
import io.github.gamug.evangeliza.domain.search.semantic.DefaultSemanticSearch
import io.github.gamug.evangeliza.domain.search.semantic.SearchLoaders
import io.github.gamug.evangeliza.domain.search.semantic.SearchSemantic
import io.github.gamug.evangeliza.domain.search.semantic.SemanticSearch
import io.github.gamug.evangeliza.domain.settings.ActiveVersion
import io.github.gamug.evangeliza.domain.settings.AiNotice
import io.github.gamug.evangeliza.domain.settings.ReadingPreferences
import io.github.gamug.evangeliza.domain.settings.SearchPreferences
import io.github.gamug.evangeliza.domain.settings.SettingsRepository
import io.github.gamug.evangeliza.domain.settings.TabsCardNotice
import io.github.gamug.evangeliza.domain.versions.VersionRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob

/** Composition root: the only place that wires data implementations to domain interfaces. */
class DefaultAppContainer(
    private val application: Application,
    private val defaultKey: String = BuildConfig.DEFAULT_LLM_KEY,
    // A seam for tests: the real cipher needs the Android Keystore, which Robolectric lacks.
    private val secretCipher: SecretCipher = AesGcmSecretCipher(AndroidKeystoreKeySource())
) : AppContainer {
    override val dispatchers: DispatcherProvider = DefaultDispatcherProvider()

    // Shared by the logger and the keys: a key the keys class hands out is masked in every log.
    private val knownSecrets = KnownSecrets().also { it.register(Secret(defaultKey)) }

    override val logger: AppLogger = RedactingLogger(AndroidLogSink(), knownSecrets::snapshot)

    private val database by lazy { DatabaseFactory.build(application) }

    // Lives as long as the process, so leaving a screen does not stop an import.
    private val applicationScope by lazy { CoroutineScope(SupervisorJob() + dispatchers.io) }

    // Downloaded indexes live here, outside the folder that the bundled-asset installer cleans.
    private val vectorFiles by lazy { VectorFileLayout(application.filesDir) }

    override val bibleImport: BibleImport by lazy {
        val source = AssetBibleSource(ApplicationAssets(application))
        val importer = BibleImporter(source, RoomBibleStore(database), logger)
        DefaultBibleImport(importer, applicationScope)
    }

    override val readingRepository: ReadingRepository by lazy { RoomReadingRepository(database) }

    override val readingProgress: ReadingProgress by lazy {
        ReadingProgress(RoomReadingProgressRepository(database), logger)
    }

    // One store for every setting, so the notices below see the same rows.
    private val settings: SettingsRepository by lazy { RoomSettingsRepository(database) }

    override val tabsCard: TabsCardNotice by lazy { TabsCardNotice(settings, logger) }

    override val readingPreferences: ReadingPreferences by lazy {
        ReadingPreferences(settings, logger)
    }

    override val activeVersion: ActiveVersion by lazy { ActiveVersion(settings, logger) }

    override val versionRepository: VersionRepository by lazy { RoomVersionRepository(database) }

    override val annotations: Annotations by lazy {
        val bookmarks = RoomBookmarkRepository(database)
        val highlights = RoomHighlightRepository(database)
        val notes = RoomNoteRepository(database)
        // One instance, so that all annotation writes run one at a time.
        val writes = AnnotationWrites(logger)
        Annotations(
            chapter = GetChapterAnnotations(bookmarks, highlights, notes),
            bookmarks = Bookmarks(bookmarks, writes),
            highlights = Highlights(highlights, readingRepository, writes),
            notes = Notes(notes, writes),
            list = ListAnnotations(bookmarks, notes, readingRepository)
        )
    }

    override val semanticSearch: SemanticSearch by lazy {
        val installer = SearchAssetInstaller(
            assets = ApplicationAssets(application),
            root = application.filesDir,
            freeSpace = ::availableBytes,
            logger = logger
        )
        val loaders = SearchLoaders(
            model = FileSearchModelLoader(installer, dispatchers.io, dispatchers.default),
            index = FileSearchIndexLoader(
                installer,
                InstalledIndexFiles(installer, vectorFiles::finalFile),
                dispatchers.io,
                { vectorDownloads }
            )
        )
        DefaultSemanticSearch(loaders, activeVersion, applicationScope, logger)
    }

    override val searchPreferences: SearchPreferences by lazy {
        SearchPreferences(settings, logger)
    }

    override val searchSemantic: SearchSemantic by lazy {
        SearchSemantic(semanticSearch, readingRepository, searchPreferences, logger)
    }

    private val exactText by lazy { SearchExactText(RoomExactTextRepository(database)) }
    private val resolveReference by lazy { ResolveReference(readingRepository, logger) }

    override val effortRouting: EffortRouting by lazy {
        val buscar = SearchBuscar(
            resolveReference,
            exactText,
            readingRepository,
            searchPreferences,
            logger
        )
        EffortRouter(buscar, readingRepository, logger, answerInDetail, semanticSearch::repair)
    }

    override val vectorDownloads: VectorDownloads by lazy {
        val downloader = VectorDownloader(
            OkHttpRangeSource.create(dispatchers.io),
            vectorFiles,
            ::availableBytes
        )
        DefaultVectorDownloads(
            VectorManifest.read(ApplicationAssets(application)),
            downloader,
            vectorFiles,
            applicationScope,
            logger
        )
    }

    override val providerKeys: ProviderKeys by lazy {
        ProviderKeys(
            repository = RoomUserKeyRepository(database.settingDao(), secretCipher),
            defaultKey = defaultKey,
            logger = logger,
            knownSecrets = knownSecrets
        )
    }

    override val providerSelection: ProviderSelection by lazy { ProviderSelection(settings) }

    private val aiProviders: AiProviderFactory by lazy { DefaultAiProviderFactory(dispatchers.io) }

    override val selectedProvider: SelectedProvider by lazy {
        SelectedProvider(providerSelection, providerKeys, aiProviders, dispatchers.io)
    }

    override val answerInDetail: AnswerInDetail by lazy {
        val ask = AskInDetail(
            RetrieveVerses(searchSemantic, exactText, searchPreferences),
            BuildPassages(readingRepository),
            QuestionReferences(resolveReference, readingRepository),
            logger
        )
        AnswerInDetail(ask, selectedProvider, dispatchers.io)
    }

    override val aiNotice: AiNotice by lazy { AiNotice(settings, logger) }

    override val chats: ChatRepository by lazy { RoomChatRepository(database, logger) }

    override val historySetting: HistorySetting by lazy { HistorySetting(settings, logger) }

    // One instance, so that all chat writes run one at a time.
    override val savedChats: SavedChats by lazy { SavedChats(chats, historySetting, logger) }

    override val debugDiagnostics: Boolean =
        application.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0
}
