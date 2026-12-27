package io.github.gamug.evangeliza

import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Test

@Serializable
private data class Sample(val name: String, val note: String = "default")

/** Proves the serialization plugin and library work together (adr-021). */
class SerializationSetupTest {
    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun anUnknownFieldIsIgnoredAndADefaultIsFilled() {
        val sample = json.decodeFromString<Sample>("""{"name":"a","extra":1}""")
        assertEquals(Sample("a"), sample)
    }

    @Test
    fun aDefaultedFieldIsOmittedWhenEncoding() {
        assertEquals("""{"name":"a"}""", json.encodeToString(Sample("a")))
    }
}
