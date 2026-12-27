package io.github.gamug.evangeliza.data.provider

import io.github.gamug.evangeliza.domain.provider.AdapterKind
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

private val KIND = AdapterKind.ANTHROPIC

private const val TEXT_OK = """{"type":"text","text":"ok"}"""

/**
 * Tests of the Anthropic adapter for Claude: the shared contract plus the request shape and the
 * joining of text blocks. The fixtures are written by hand from the documented shapes; they are
 * not live recordings (FR-023, FR-025).
 */
class AnthropicProviderTest : ProviderContractTest(KIND) {
    override val unfinishedBodies = listOf(
        "",
        ",\"stop_reason\":null",
        ",\"stop_reason\":\"refusal\"",
        ",\"stop_reason\":\"stop_sequence\"",
        ",\"stop_reason\":\"pause_turn\"",
        ",\"stop_reason\":\"tool_use\"",
        ",\"stop_reason\":\"model_context_window_exceeded\"",
        ",\"stop_reason\":\"something_new\""
    ).map { reason -> """{"content":[$TEXT_OK]$reason}""" }

    override val emptyBodies = listOf(
        "{}",
        """{"content":[],"stop_reason":"end_turn"}""",
        """{"content":[{"type":"text","text":"   "}],"stop_reason":"end_turn"}""",
        """{"content":[{"type":"text"}],"stop_reason":"end_turn"}""",
        """{"content":[{"type":"other","text":"ignored"}],"stop_reason":"end_turn"}""",
        """{"content":null}"""
    )

    override val malformedBody = """{"content":[{"type":"text","text":"$ANSWER_TEXT"""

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
        assertEquals(fixture.code, "/v1/messages", sent.requestUrl?.encodedPath)
        assertEquals(fixture.code, FAKE_KEY, sent.getHeader("x-api-key"))
        assertEquals(fixture.code, "2026-10-21", sent.getHeader("anthropic-version"))
        assertNull(fixture.code, sent.getHeader("Authorization"))
        assertEquals(fixture.code, "application/json", sent.getHeader("Content-Type"))
        assertEquals(fixture.code, "Evangeliza", sent.getHeader("User-Agent"))
        val expected = buildJsonObject {
            put("model", fixture.preset.model)
            put("max_tokens", 4096)
            put("system", INSTRUCTIONS)
            putJsonArray("messages") {
                add(message("user", QUESTION))
            }
        }
        assertEquals(fixture.code, expected, Json.parseToJsonElement(sent.body.readUtf8()))
    }

    @Test
    fun onlyTheTextBlocksAreJoinedInOrder() = eachPresetOf(KIND) { fixture ->
        fixture.enqueue(
            body = """{"content":[""" +
                """{"type":"thinking","thinking":"hmm","signature":"fixture"},""" +
                """{"type":"text","text":"uno "},""" +
                """{"type":"unknown_block","text":"no"},""" +
                """{"type":"text","text":"dos"}""" +
                """],"stop_reason":"end_turn"}"""
        )

        val answer = fixture.ask()

        assertEquals(fixture.code, "uno dos", answer.text)
        assertFalse(fixture.code, answer.truncated)
    }
}
