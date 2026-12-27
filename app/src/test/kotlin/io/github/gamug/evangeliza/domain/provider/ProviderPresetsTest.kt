package io.github.gamug.evangeliza.domain.provider

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ProviderPresetsTest {
    private fun repositoryRoot(): File {
        var dir: File? = File("").absoluteFile
        while (dir != null && !File(dir, "settings.gradle.kts").isFile) dir = dir.parentFile
        return requireNotNull(dir) { "settings.gradle.kts not found above the working directory" }
    }

    @Test
    fun theTableHoldsTheApprovedValues() {
        val expected = listOf(
            ProviderPreset(
                "deepseek",
                AdapterKind.OPENAI_COMPATIBLE,
                "https://api.deepseek.com/chat/completions",
                "deepseek-flash"
            ),
            ProviderPreset(
                "openai",
                AdapterKind.OPENAI_COMPATIBLE,
                "https://api.openai.com/v1/chat/completions",
                "gpt-6-luna"
            ),
            ProviderPreset(
                "gemini",
                AdapterKind.OPENAI_COMPATIBLE,
                "https://generativelanguage.googleapis.com/v1beta/openai/chat/completions",
                "gemini-3.8-flash"
            ),
            ProviderPreset(
                "anthropic",
                AdapterKind.ANTHROPIC,
                "https://api.anthropic.com/v1/messages",
                "claude-haiku-5-5"
            )
        )
        assertEquals(expected, ProviderPresets.all)
    }

    @Test
    fun everyAddressIsHttps() {
        assertTrue(ProviderPresets.all.all { it.url.startsWith("https://") })
    }

    @Test
    fun codesAreUnique() {
        val codes = ProviderPresets.all.map { it.code }
        assertEquals(codes.size, codes.toSet().size)
    }

    @Test
    fun theDefaultIsDeepSeek() {
        assertEquals("deepseek", ProviderPresets.default.code)
    }

    @Test
    fun theDefaultMatchesTheExampleEnvironmentFile() {
        val line = File(repositoryRoot(), ".env.example").readLines()
            .first { it.startsWith("DEFAULT_LLM_PROVIDER=") }
        assertEquals(line.substringAfter("=").trim(), ProviderPresets.default.code)
    }

    @Test
    fun aCodeFindsItsPreset() {
        ProviderPresets.all.forEach { assertEquals(it, ProviderPresets.byCode(it.code)) }
        assertNull(ProviderPresets.byCode("other"))
        assertNull(ProviderPresets.byCode(""))
    }
}
