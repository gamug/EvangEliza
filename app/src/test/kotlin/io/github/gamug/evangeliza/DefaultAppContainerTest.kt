package io.github.gamug.evangeliza

import io.github.gamug.evangeliza.data.DefaultDispatcherProvider
import io.github.gamug.evangeliza.data.reading.RoomReadingRepository
import io.github.gamug.evangeliza.domain.RedactingLogger
import io.github.gamug.evangeliza.domain.bible.DefaultBibleImport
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
    fun returnsSameInstancesOnEachRead() {
        assertSame(container.dispatchers, container.dispatchers)
        assertSame(container.logger, container.logger)
    }
}
