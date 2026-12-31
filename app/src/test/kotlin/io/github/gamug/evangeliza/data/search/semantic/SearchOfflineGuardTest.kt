package io.github.gamug.evangeliza.data.search.semantic

import io.github.gamug.evangeliza.core.bible.VerseId
import io.github.gamug.evangeliza.data.search.semantic.FakeSearchAssets.Companion.INDEX
import io.github.gamug.evangeliza.data.search.semantic.FakeSearchAssets.Companion.INDEX_FILE
import io.github.gamug.evangeliza.data.search.semantic.FakeSearchAssets.Companion.ONNX_SHA256
import io.github.gamug.evangeliza.domain.charlar.EffortAnswer
import io.github.gamug.evangeliza.domain.charlar.EffortRouter
import io.github.gamug.evangeliza.domain.reading.Verse
import io.github.gamug.evangeliza.domain.search.EffortMode
import io.github.gamug.evangeliza.domain.search.ExactTextRepository
import io.github.gamug.evangeliza.domain.search.ResolveReference
import io.github.gamug.evangeliza.domain.search.SearchBuscar
import io.github.gamug.evangeliza.domain.search.SearchExactText
import io.github.gamug.evangeliza.domain.search.semantic.DefaultSemanticSearch
import io.github.gamug.evangeliza.domain.search.semantic.FakeModelLoader
import io.github.gamug.evangeliza.domain.search.semantic.SearchLoaders
import io.github.gamug.evangeliza.domain.search.semantic.SearchSemantic
import io.github.gamug.evangeliza.domain.search.semantic.SemanticSearchResult
import io.github.gamug.evangeliza.domain.settings.ActiveVersion
import io.github.gamug.evangeliza.domain.settings.SearchPreferences
import io.github.gamug.evangeliza.testing.FakeReadingRepository
import io.github.gamug.evangeliza.testing.FakeSettingsRepository
import io.github.gamug.evangeliza.testing.FakeVectorDownloads
import io.github.gamug.evangeliza.testing.RecordingAppLogger
import io.github.gamug.evangeliza.testing.TestIndexes
import io.github.gamug.evangeliza.testing.bookInfo
import io.github.gamug.evangeliza.testing.fakeVersion
import io.github.gamug.evangeliza.testing.versionInfo
import java.io.File
import java.io.IOException
import java.net.ProxySelector
import java.net.SocketAddress
import java.net.URI
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

private const val ROOMY = 1L shl 40
private const val VERSION = "rvg_2004"

/** Test helper: records every connection the JVM tries to route and refuses none. */
private class RecordingProxySelector(private val original: ProxySelector?) : ProxySelector() {
    val selected = mutableListOf<URI>()

    override fun select(uri: URI): List<java.net.Proxy> {
        selected.add(uri)
        return original?.select(uri) ?: listOf(java.net.Proxy.NO_PROXY)
    }

    override fun connectFailed(uri: URI, address: SocketAddress, failure: IOException) = Unit
}

/**
 * AC-FR014-02, run-time part: a meaning search and an exact search ask the JVM's [ProxySelector] for no route, which is
 * the first step of every `java.net` connection. The chain is real: [SearchSemantic], [DefaultSemanticSearch] and the
 * index loader over [SearchAssetInstaller] with temp files; only the query encoder (no ONNX Runtime here) and the
 * database are fakes.
 *
 * What this cannot prove: a JVM test cannot show that the operating system sends nothing, DNS lookups made outside
 * `java.net` URL handling are not intercepted, and ONNX Runtime native code is not covered. The real proof is the
 * airplane-mode step of the phone checklist (AC-FR014-01). [SearchSourcesHaveNoNetworkTest] covers the sources.
 */
class SearchOfflineGuardTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val original: ProxySelector? = ProxySelector.getDefault()
    private val guard = RecordingProxySelector(original)

    @Before
    fun install() {
        ProxySelector.setDefault(guard)
    }

    @After
    fun restore() {
        ProxySelector.setDefault(original)
    }

    @Test
    fun theGuardSeesAConnectionAttempt() {
        // Proves the guard works: a URL connection is routed through the selector before anything is sent.
        val url = java.net.URL("http://127.0.0.1:9/")
        val outcome = runCatching { url.openConnection().connect() }
        assertTrue(outcome.isSuccess || outcome.isFailure)

        assertTrue(guard.selected.isNotEmpty())
        guard.selected.clear()
    }

    @Test
    fun aMeaningSearchOverTheRealLoadingChainOpensNoConnection() = runTest {
        val assets = FakeSearchAssets.complete().apply {
            put(INDEX, INDEX_FILE, TestIndexes.bytes())
        }
        val logger = RecordingAppLogger()
        val installer = SearchAssetInstaller(
            assets,
            folder.root,
            { ROOMY },
            logger,
            ONNX_SHA256
        )
        val downloaded = { code: String -> File(folder.root, "$code.vec") }
        val index =
            FileSearchIndexLoader(
                installer,
                InstalledIndexFiles(installer, downloaded),
                Dispatchers.Unconfined,
                { FakeVectorDownloads() }
            )
        val engine = DefaultSemanticSearch(
            SearchLoaders(FakeModelLoader(), index),
            ActiveVersion(FakeSettingsRepository(), logger),
            backgroundScope,
            logger
        )
        val reading = FakeReadingRepository(fakeVersion(VERSION, listOf(bookInfo(43, 3)), 16))
        val search = SearchSemantic(
            engine,
            reading,
            SearchPreferences(FakeSettingsRepository(), logger),
            logger
        )

        val result = search("una consulta inventada", VERSION)

        assertEquals(
            listOf(VerseId(43, 3, 16)),
            (result as SemanticSearchResult.Found).matches.map { it.id }
        )
        assertEquals(emptyList<URI>(), guard.selected)
    }

    @Test
    fun anExactSearchOpensNoConnection() = runTest {
        val repository = object : ExactTextRepository {
            override suspend fun findVerses(versionCode: String, words: List<String>, limit: Int) =
                listOf(Verse(VerseId(1, 1, 1), "texto inventado"))
        }

        val result = SearchExactText(repository)(VERSION, "texto")

        assertEquals(1, result.matches.size)
        assertEquals(emptyList<URI>(), guard.selected)
    }

    private fun router(): EffortRouter {
        val logger = RecordingAppLogger()
        val reading =
            FakeReadingRepository(fakeVersion(VERSION, listOf(bookInfo(43, 3, "Juan")), 16))
        val repository = object : ExactTextRepository {
            override suspend fun findVerses(versionCode: String, words: List<String>, limit: Int) =
                listOf(Verse(VerseId(43, 1, 1), "texto inventado"))
        }
        val buscar = SearchBuscar(
            ResolveReference(reading, logger),
            SearchExactText(repository),
            reading,
            SearchPreferences(FakeSettingsRepository(), logger),
            logger
        )
        return EffortRouter(buscar, reading, logger)
    }

    @Test
    fun aBuscarWordQueryOpensNoConnection() = runTest {
        val answer = router().route(EffortMode.BUSCAR, "texto", versionInfo(VERSION)) { }

        assertTrue(answer is EffortAnswer.Buscar)
        assertEquals(emptyList<URI>(), guard.selected)
    }

    @Test
    fun aBuscarReferenceOpensNoConnection() = runTest {
        val answer = router().route(EffortMode.BUSCAR, "Juan 3:16", versionInfo(VERSION)) { }

        assertTrue(answer is EffortAnswer.Buscar)
        assertEquals(emptyList<URI>(), guard.selected)
    }

    @Test
    fun anAiModeRouteOpensNoConnection() = runTest {
        val answer = router().route(EffortMode.BUSCAR_EN_DETALLE, "texto", versionInfo(VERSION)) { }

        assertEquals(EffortAnswer.Unavailable(EffortMode.BUSCAR_EN_DETALLE), answer)
        assertEquals(emptyList<URI>(), guard.selected)
    }
}
