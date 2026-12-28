package io.github.gamug.evangeliza

import io.github.gamug.evangeliza.data.DefaultDispatcherProvider
import io.github.gamug.evangeliza.data.reading.RoomReadingRepository
import io.github.gamug.evangeliza.domain.RedactingLogger
import io.github.gamug.evangeliza.domain.bible.DefaultBibleImport
import io.github.gamug.evangeliza.domain.download.DownloadState
import io.github.gamug.evangeliza.domain.search.semantic.DefaultSemanticSearch
import io.github.gamug.evangeliza.domain.search.semantic.SearchEngineState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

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
    fun wiresTheReadingRepository() {
        assertTrue(container.readingRepository is RoomReadingRepository)
        assertSame(container.readingRepository, container.readingRepository)
    }

    @Test
    fun wiresTheProviderKeysWithoutTouchingTheKeystore() {
        assertSame(container.providerKeys, container.providerKeys)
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
    fun wiresTheVectorDownloadsWithoutStartingAnything() {
        assertSame(container.vectorDownloads, container.vectorDownloads)
        // Unit tests have no merged assets, so the manifest is empty here; VectorManifestTest reads the real one.
        assertEquals(
            DownloadState.NotDownloadable,
            container.vectorDownloads.state("rvg_2004").value
        )
    }

    @Test
    fun returnsSameInstancesOnEachRead() {
        assertSame(container.dispatchers, container.dispatchers)
        assertSame(container.logger, container.logger)
    }
}
