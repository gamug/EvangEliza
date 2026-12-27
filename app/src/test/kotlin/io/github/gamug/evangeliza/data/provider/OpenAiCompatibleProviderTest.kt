package io.github.gamug.evangeliza.data.provider

import io.github.gamug.evangeliza.domain.provider.AdapterKind
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import org.junit.Assert.assertEquals
import org.junit.Test

private val KIND = AdapterKind.OPENAI_COMPATIBLE

private const val BLANK_TEXT = """{"choices":[{"message":{"content":"   "}}]}"""

/**
 * Tests of the OpenAI-compatible adapter for DeepSeek, OpenAI and Gemini: the shared contract plus
 * the request shape. The fixtures are written by hand from the documented shapes; they are not
 * live recordings (FR-023, FR-025).
 */
class OpenAiCompatibleProviderTest : ProviderContractTest(KIND) {
    override val unfinishedBodies = listOf(
        "",
        ",\"finish_reason\":null",
        ",\"finish_reason\":\"content_filter\"",
        ",\"finish_reason\":\"something_new\""
    ).map { reason -> """{"choices":[{"message":{"content":"ok"}$reason}]}""" }

    override val emptyBodies = listOf("""{"choices":[]}""", BLANK_TEXT)

    override val malformedBody = """{"choices":[{"message":{"content":"$ANSWER_TEXT"""

    private fun message(role: String, content: String) = buildJsonObject {
        put("role", role)
        put("content", content)
    }

    @Test
    fun theRequestHasTheDocumentedShape() = eachPresetOf(KIND) { fixture ->
        fixture.enqueueFixture("success")
        fixture.ask()

        val sent = fixture.takeRequest()

        assertEquals(fixture.code, "POST", sent.method)
        assertEquals(fixture.code, fixture.path, sent.requestUrl?.encodedPath)
        assertEquals(fixture.code, "Bearer $FAKE_KEY", sent.getHeader("Authorization"))
        assertEquals(fixture.code, "application/json", sent.getHeader("Content-Type"))
        assertEquals(fixture.code, "Evangeliza", sent.getHeader("User-Agent"))
        val expected = buildJsonObject {
            put("model", fixture.preset.model)
            putJsonArray("messages") {
                add(message("system", INSTRUCTIONS))
                add(message("user", QUESTION))
            }
            put("stream", false)
        }
        assertEquals(fixture.code, expected, Json.parseToJsonElement(sent.body.readUtf8()))
    }
}
