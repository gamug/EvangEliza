package io.github.gamug.evangeliza

import io.github.gamug.evangeliza.data.DefaultDispatcherProvider
import io.github.gamug.evangeliza.data.chats.RoomChatRepository
import io.github.gamug.evangeliza.data.reading.RoomReadingRepository
import io.github.gamug.evangeliza.domain.DomainException
import io.github.gamug.evangeliza.domain.ErrorCode
import io.github.gamug.evangeliza.domain.LogLevel
import io.github.gamug.evangeliza.domain.RedactingLogger
import io.github.gamug.evangeliza.domain.Secret
import io.github.gamug.evangeliza.domain.SecretCipher
import io.github.gamug.evangeliza.domain.bible.DefaultBibleImport
import io.github.gamug.evangeliza.domain.charlar.DetalleOutcome
import io.github.gamug.evangeliza.domain.charlar.EffortAnswer
import io.github.gamug.evangeliza.domain.download.DownloadState
import io.github.gamug.evangeliza.domain.provider.ChatRequest
import io.github.gamug.evangeliza.domain.provider.ProviderPresets
import io.github.gamug.evangeliza.domain.search.EffortMode
import io.github.gamug.evangeliza.domain.search.semantic.DefaultSemanticSearch
import io.github.gamug.evangeliza.domain.search.semantic.SearchEngineState
import io.github.gamug.evangeliza.domain.settings.AiNoticeStatus
import io.github.gamug.evangeliza.testing.versionInfo
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.shadows.ShadowLog

@RunWith(RobolectricTestRunner::class)
class DefaultAppContainerTest {
    private val container = DefaultAppContainer(RuntimeEnvironment.getApplication())

    @Test
    fun wiresDefaultDispatcherProvider() {
        assertTrue(container.dispatchers is DefaultDispatcherProvider)
    }

    @Test
    fun wiresRedactingLogger() {
        assertTrue(container.logger is RedactingLogger)
    }

    @Test
    fun wiresTheBibleImport() {
        assertTrue(container.bibleImport is DefaultBibleImport)
        assertSame(container.bibleImport, container.bibleImport)
    }

    @Test
    fun wiresTheSavedChatsOverOneRoomRepositoryAndOneSwitch() {
        assertTrue(container.chats is RoomChatRepository)
        assertSame(container.chats, container.chats)
        assertSame(container.historySetting, container.historySetting)
        assertSame(container.savedChats, container.savedChats)
    }

    @Test
    fun wiresTheReadingRepository() {
        assertTrue(container.readingRepository is RoomReadingRepository)
        assertSame(container.readingRepository, container.readingRepository)
    }

    @Test
    fun wiresTheProviderKeysOnce() {
        assertSame(container.providerKeys, container.providerKeys)
    }

    @Test
    fun wiresTheProviderSelectionOverTheSettingStore() = runBlocking {
        assertSame(container.providerSelection, container.providerSelection)
        assertEquals(ProviderPresets.default, container.providerSelection.current())

        val openai = ProviderPresets.byCode("openai")!!
        container.providerSelection.choose(openai)

        assertEquals(openai, container.providerSelection.current())
    }

    @Test
    fun wiresTheSelectedProviderOverTheKeyStore() = runBlocking {
        val noKey = DefaultAppContainer(RuntimeEnvironment.getApplication(), defaultKey = "")
        assertSame(noKey.selectedProvider, noKey.selectedProvider)

        val error = runCatching { noKey.selectedProvider.forRun()(ChatRequest("a", "b")) }
            .exceptionOrNull()

        assertEquals(ErrorCode.AUTHENTICATION, (error as DomainException).code)
    }

    @Test
    fun wiresAnswerInDetail() = runBlocking {
        val noKey = DefaultAppContainer(RuntimeEnvironment.getApplication(), defaultKey = "")
        assertSame(noKey.answerInDetail, noKey.answerInDetail)

        val outcome = noKey.answerInDetail(" \n ", "rvg_2004") { }

        assertEquals(DetalleOutcome.NoVerses, outcome)
    }

    @Test
    fun theRouterIsGivenAnswerInDetail() = runBlocking {
        val noKey = DefaultAppContainer(RuntimeEnvironment.getApplication(), defaultKey = "")

        // A blank question ends before any search or request; a router without answerInDetail says Unavailable.
        val answer = noKey.effortRouting.route(
            EffortMode.BUSCAR_EN_DETALLE,
            " \n ",
            versionInfo("rvg_2004")
        ) { }

        assertEquals(EffortAnswer.NoVerses, answer)
    }

    @Test
    fun pensamientoProfundoStaysUnavailable() = runBlocking {
        val noKey = DefaultAppContainer(RuntimeEnvironment.getApplication(), defaultKey = "")

        val answer = noKey.effortRouting.route(
            EffortMode.PENSAMIENTO_PROFUNDO,
            " \n ",
            versionInfo("rvg_2004")
        ) { }

        assertEquals(EffortAnswer.Unavailable(EffortMode.PENSAMIENTO_PROFUNDO), answer)
    }

    @Test
    fun wiresTheAiNotice() = runBlocking {
        assertSame(container.aiNotice, container.aiNotice)

        container.aiNotice.load()

        assertEquals(AiNoticeStatus.PENDING, container.aiNotice.status.value)
    }

    @Test
    fun wiresTheReadingProgress() {
        assertSame(container.readingProgress, container.readingProgress)
    }

    @Test
    fun wiresTheTabsCardNotice() {
        assertSame(container.tabsCard, container.tabsCard)
        assertFalse(container.tabsCard.visible.value)
    }

    @Test
    fun wiresTheReadingPreferences() {
        assertSame(container.readingPreferences, container.readingPreferences)
        assertNull(container.readingPreferences.style.value)
    }

    @Test
    fun wiresTheAnnotations() {
        assertSame(container.annotations, container.annotations)
    }

    @Test
    fun wiresTheSemanticSearchWithoutLoadingIt() {
        assertTrue(container.semanticSearch is DefaultSemanticSearch)
        assertSame(container.semanticSearch, container.semanticSearch)
        assertEquals(SearchEngineState.Idle, container.semanticSearch.state.value)
    }

    @Test
    fun theRouterRepairsTheSemanticSearch() = runBlocking {
        // Unit tests have no bundled search files, so the engine is unavailable and a repair loads it again.
        val before = container.semanticSearch.awaitEngine("rvg_2004")
        assertTrue(before is SearchEngineState.Unavailable)
        ShadowLog.clear()

        container.effortRouting.repairSearch("rvg_2004")

        val written = ShadowLog.getLogs().count { it.msg.contains("semantic search unavailable") }
        assertEquals(1, written)
    }

    @Test
    fun wiresTheVectorDownloadsWithoutStartingAnything() {
        assertSame(container.vectorDownloads, container.vectorDownloads)
        // Unit tests have no merged assets, so the manifest is empty here; VectorManifestTest reads the real one.
        assertEquals(
            DownloadState.NotDownloadable,
            container.vectorDownloads.state("rvg_2004").value
        )
    }

    @Test
    fun theLoggerMasksTheDefaultKeyFromStartUp() {
        val key = "fake-default-key-for-tests-redaction"
        val withKey = DefaultAppContainer(RuntimeEnvironment.getApplication(), defaultKey = key)
        ShadowLog.clear()

        // Not even providerKeys is read: the key is masked before anything resolves it.
        withKey.logger.log(LogLevel.ERROR, "tag-$key", "message $key", mapOf("f" to key))

        val written = ShadowLog.getLogs().joinToString("\n") { "${it.tag} ${it.msg}" }
        assertTrue(written.contains("message ***"))
        assertFalse(written.contains(key))
    }

    @Test
    fun theLoggerMasksAUserKeySavedThroughTheContainer() = runBlocking {
        val key = "fake-user-key-for-tests-redaction"
        val withCipher =
            DefaultAppContainer(RuntimeEnvironment.getApplication(), secretCipher = PlainCipher)
        withCipher.providerKeys.save(ProviderPresets.default, key)
        ShadowLog.clear()

        withCipher.logger.log(LogLevel.ERROR, "tag", "message $key", mapOf("f" to key))

        val written = ShadowLog.getLogs().joinToString("\n") { "${it.tag} ${it.msg}" }
        assertTrue(written.contains("message ***"))
        assertFalse(written.contains(key))
    }

    @Test
    fun returnsSameInstancesOnEachRead() {
        assertSame(container.dispatchers, container.dispatchers)
        assertSame(container.logger, container.logger)
    }
}

/** Test helper: keeps the text readable, so the container wiring runs without the Keystore. */
private object PlainCipher : SecretCipher {
    override suspend fun encrypt(plain: Secret, context: String) = plain.reveal()

    override suspend fun decrypt(stored: String, context: String) = Secret(stored)
}
