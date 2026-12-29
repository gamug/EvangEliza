package io.github.gamug.evangeliza.domain.provider

import io.github.gamug.evangeliza.domain.DomainException
import io.github.gamug.evangeliza.domain.ErrorCode
import io.github.gamug.evangeliza.testing.FakeSettingsRepository
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class ProviderSelectionTest {
    private val settings = FakeSettingsRepository()
    private val selection = ProviderSelection(settings)
    private val openai = ProviderPresets.byCode("openai")!!

    @Test
    fun anAbsentRowReadsAsDeepSeek() = runBlocking {
        assertEquals(ProviderPresets.default, selection.current())
    }

    @Test
    fun anUnknownCodeReadsAsDeepSeek() = runBlocking {
        settings.stored["ai.provider"] = "not-a-provider"

        assertEquals(ProviderPresets.default, selection.current())
    }

    @Test
    fun aStoredCodeReadsAsThatPreset() = runBlocking {
        settings.stored["ai.provider"] = "openai"

        assertEquals(openai, selection.current())
    }

    @Test
    fun chooseSavesTheCodeInTheAiProviderRow() = runBlocking {
        selection.choose(openai)

        assertEquals("openai", settings.stored["ai.provider"])
        assertEquals(openai, selection.current())
    }

    @Test
    fun aFailedReadFailsWithStorage() {
        settings.failReads = true

        val failure = assertThrows(DomainException::class.java) {
            runBlocking { selection.current() }
        }
        assertEquals(ErrorCode.STORAGE, failure.code)
    }

    @Test
    fun aFailedWriteFailsWithStorageAndKeepsTheChoice() = runBlocking {
        selection.choose(openai)
        settings.failWrites = true

        val failure = assertThrows(DomainException::class.java) {
            runBlocking { selection.choose(ProviderPresets.default) }
        }
        assertEquals(ErrorCode.STORAGE, failure.code)
        assertEquals(openai, selection.current())
    }
}
