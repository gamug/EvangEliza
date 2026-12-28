package io.github.gamug.evangeliza

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Debug and CI builds never carry the included AI key, even if `LLM_API_KEY` is set in the
 * environment (adr-023). Only the release build injects it.
 */
class DefaultKeyBuildConfigTest {
    @Test
    fun debugBuildHasNoDefaultKey() {
        assertEquals("", BuildConfig.DEFAULT_LLM_KEY)
    }
}
