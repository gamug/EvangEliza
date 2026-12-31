package io.github.gamug.evangeliza

import io.github.gamug.evangeliza.domain.AppLogger
import io.github.gamug.evangeliza.domain.DispatcherProvider
import io.github.gamug.evangeliza.domain.annotations.Annotations
import io.github.gamug.evangeliza.domain.bible.BibleImport
import io.github.gamug.evangeliza.domain.charlar.AnswerInDetail
import io.github.gamug.evangeliza.domain.charlar.EffortRouting
import io.github.gamug.evangeliza.domain.charlar.SelectedProvider
import io.github.gamug.evangeliza.domain.chats.ChatRepository
import io.github.gamug.evangeliza.domain.chats.HistorySetting
import io.github.gamug.evangeliza.domain.chats.SavedChats
import io.github.gamug.evangeliza.domain.download.VectorDownloads
import io.github.gamug.evangeliza.domain.provider.ProviderKeys
import io.github.gamug.evangeliza.domain.provider.ProviderSelection
import io.github.gamug.evangeliza.domain.reading.ReadingProgress
import io.github.gamug.evangeliza.domain.reading.ReadingRepository
import io.github.gamug.evangeliza.domain.search.semantic.SearchSemantic
import io.github.gamug.evangeliza.domain.search.semantic.SemanticSearch
import io.github.gamug.evangeliza.domain.settings.ActiveVersion
import io.github.gamug.evangeliza.domain.settings.AiNotice
import io.github.gamug.evangeliza.domain.settings.ReadingPreferences
import io.github.gamug.evangeliza.domain.settings.SearchPreferences
import io.github.gamug.evangeliza.domain.settings.TabsCardNotice
import io.github.gamug.evangeliza.domain.versions.VersionRepository

/** Composition root: exposes only domain types to the rest of the app. */
interface AppContainer {
    val dispatchers: DispatcherProvider
    val logger: AppLogger
    val bibleImport: BibleImport
    val readingRepository: ReadingRepository
    val readingProgress: ReadingProgress
    val tabsCard: TabsCardNotice
    val readingPreferences: ReadingPreferences
    val activeVersion: ActiveVersion
    val versionRepository: VersionRepository
    val annotations: Annotations
    val semanticSearch: SemanticSearch
    val searchPreferences: SearchPreferences
    val searchSemantic: SearchSemantic
    val effortRouting: EffortRouting
    val vectorDownloads: VectorDownloads
    val providerKeys: ProviderKeys
    val providerSelection: ProviderSelection
    val selectedProvider: SelectedProvider
    val answerInDetail: AnswerInDetail
    val aiNotice: AiNotice
    val chats: ChatRepository
    val historySetting: HistorySetting
    val savedChats: SavedChats

    /** True in debug builds, which may log timings. */
    val debugDiagnostics: Boolean
}
