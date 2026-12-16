package io.github.gamug.evangeliza.core.json

import java.io.StringReader
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class JsonReaderTest {
    private fun reader(text: String) = JsonReader(StringReader(text))

    private fun assertFails(text: String, block: (JsonReader) -> Unit): String {
        try {
            block(reader(text))
        } catch (e: JsonException) {
            return e.message.orEmpty()
        }
        fail("expected a JsonException for: $text")
        return ""
    }

    @Test
    fun readsAllValueTypes() {
        val json = reader("""{"s":"x","n":-12.5e2,"t":true,"f":false,"z":null,"a":[1,2],"o":{}}""")
        json.beginObject()
        assertEquals("s", json.nextName())
        assertEquals("x", json.nextString())
        assertTrue(json.hasNext())
        assertEquals("n", json.nextName())
        assertEquals("-12.5e2", json.nextNumberLiteral())
        json.hasNext()
        json.nextName()
        assertTrue(json.nextBoolean())
        json.hasNext()
        json.nextName()
        assertFalse(json.nextBoolean())
        json.hasNext()
        json.nextName()
        json.nextNull()
        json.hasNext()
        json.nextName()
        json.beginArray()
        assertTrue(json.hasNext())
        assertEquals(1, json.nextInt())
        assertTrue(json.hasNext())
        assertEquals(2, json.nextInt())
        assertFalse(json.hasNext())
        json.endArray()
        json.hasNext()
        json.nextName()
        json.beginObject()
        assertFalse(json.hasNext())
        json.endObject()
        assertFalse(json.hasNext())
        json.endObject()
        json.endDocument()
    }

    @Test
    fun readsEscapesAndSurrogatePairs() {
        val json = reader("\"a\\\"\\\\\\/\\b\\f\\n\\r\\t\\u00e9\\uD83D\\uDE00z\"")
        assertEquals("a\"\\/\b\u000C\n\r\t\u00e9\uD83D\uDE00z", json.nextString())
    }

    @Test
    fun acceptsNumberForms() {
        for (literal in listOf("0", "-0", "7", "-7", "0.5", "1e3", "1E+3", "1e-3", "123.456e2")) {
            assertEquals(literal, reader(literal).nextNumberLiteral())
        }
    }

    @Test
    fun peekNamesTheNextValue() {
        assertEquals(JsonToken.BEGIN_OBJECT, reader("{}").peek())
        assertEquals(JsonToken.BEGIN_ARRAY, reader(" []").peek())
        assertEquals(JsonToken.STRING, reader("\"x\"").peek())
        assertEquals(JsonToken.NUMBER, reader("-1").peek())
        assertEquals(JsonToken.NUMBER, reader("4").peek())
        assertEquals(JsonToken.BOOLEAN, reader("true").peek())
        assertEquals(JsonToken.BOOLEAN, reader("false").peek())
        assertEquals(JsonToken.NULL, reader("null").peek())
        assertEquals(JsonToken.END_DOCUMENT, reader("  ").peek())
        val json = reader("[]")
        json.beginArray()
        assertEquals(JsonToken.END_ARRAY, json.peek())
        val obj = reader("{}")
        obj.beginObject()
        assertEquals(JsonToken.END_OBJECT, obj.peek())
        assertTrue(assertFails("?") { it.peek() }.contains("offset 0"))
    }

    @Test
    fun skipValueSkipsNestedContainers() {
        val json = reader("""[{"a":[1,{"b":null}],"c":"x"},[true,[]],"s",-1.5,false,null,7]""")
        json.beginArray()
        var count = 0
        while (json.hasNext()) {
            json.skipValue()
            count++
        }
        json.endArray()
        json.endDocument()
        assertEquals(7, count)
    }

    @Test
    fun readsAcrossTheInternalBuffer() {
        val long = "x".repeat(20000)
        val json = reader("[\"$long\",\"y\"]")
        json.beginArray()
        json.hasNext()
        assertEquals(long, json.nextString())
        json.hasNext()
        assertEquals("y", json.nextString())
        json.endArray()
        json.endDocument()
    }

    @Test
    fun rejectsAnUnterminatedString() {
        assertTrue(assertFails("\"abc") { it.nextString() }.contains("unterminated"))
    }

    @Test
    fun rejectsABadEscape() {
        assertTrue(assertFails("\"\\q\"") { it.nextString() }.contains("invalid escape"))
        assertTrue(assertFails("\"\\u12G4\"") { it.nextString() }.contains("hexadecimal"))
    }

    @Test
    fun rejectsUnpairedSurrogateEscapes() {
        assertTrue(assertFails("\"\\uDE00\"") { it.nextString() }.contains("low surrogate"))
        assertTrue(assertFails("\"\\uD83Dx\"") { it.nextString() }.isNotEmpty())
        assertTrue(assertFails("\"\\uD83D\\u0041\"") { it.nextString() }.contains("low surrogate"))
    }

    @Test
    fun rejectsAControlCharacterInAString() {
        assertTrue(assertFails("\"a\nb\"") { it.nextString() }.contains("control"))
    }

    @Test
    fun rejectsATrailingComma() {
        val message =
            assertFails("[1,]") {
                it.beginArray()
                it.hasNext()
                it.nextInt()
                it.hasNext()
            }
        assertTrue(message.contains("trailing comma"))
        val objectMessage =
            assertFails("""{"a":1,}""") {
                it.beginObject()
                it.hasNext()
                it.nextName()
                it.nextInt()
                it.hasNext()
            }
        assertTrue(objectMessage.contains("trailing comma"))
    }

    @Test
    fun rejectsTrailingData() {
        assertTrue(
            assertFails("1 2") {
                it.nextInt()
                it.endDocument()
            }.contains("trailing data")
        )
        assertTrue(assertFails("  ") { it.endDocument() }.contains("no value"))
    }

    @Test
    fun rejectsTheWrongTokenType() {
        assertTrue(assertFails("1") { it.nextString() }.contains("expected '\"'"))
        assertTrue(assertFails("\"x\"") { it.nextNumberLiteral() }.isNotEmpty())
        assertTrue(assertFails("[]") { it.beginObject() }.contains("expected '{'"))
        assertTrue(assertFails("{}") { it.beginArray() }.contains("expected '['"))
        assertTrue(assertFails("1.5") { it.nextInt() }.contains("integer"))
        assertTrue(assertFails("nul") { it.nextNull() }.isNotEmpty())
        assertTrue(assertFails("x") { it.nextBoolean() }.isNotEmpty())
    }

    @Test
    fun rejectsBadNumbers() {
        assertTrue(assertFails("-") { it.nextNumberLiteral() }.contains("digit"))
        assertTrue(assertFails("1.") { it.nextNumberLiteral() }.contains("digit"))
        assertTrue(assertFails("1e") { it.nextNumberLiteral() }.contains("digit"))
        assertTrue(
            assertFails("01") {
                it.nextNumberLiteral()
                it.endDocument()
            }.isNotEmpty()
        )
        assertTrue(assertFails(".5") { it.nextNumberLiteral() }.contains("digit"))
    }

    @Test
    fun rejectsMisplacedStructure() {
        assertTrue(
            assertFails("[1 2]") {
                it.beginArray()
                it.hasNext()
                it.nextInt()
                it.hasNext()
            }.isNotEmpty()
        )
        assertTrue(
            assertFails("""{"a" 1}""") {
                it.beginObject()
                it.hasNext()
                it.nextName()
            }.contains("':'")
        )
        assertTrue(
            assertFails("""{"a":1}""") {
                it.beginObject()
                it.nextInt()
            }.contains("not allowed")
        )
        assertTrue(
            assertFails("[1]") {
                it.beginArray()
                it.nextName()
            }.contains("not allowed")
        )
        assertTrue(
            assertFails("[1]") {
                it.beginArray()
                it.nextInt()
                it.endObject()
            }.isNotEmpty()
        )
        assertTrue(
            assertFails("[}") {
                it.beginArray()
                it.hasNext()
                it.endArray()
            }.isNotEmpty()
        )
        assertTrue(assertFails("1") { it.hasNext() }.contains("not allowed"))
    }

    @Test
    fun rejectsDeepNesting() {
        assertTrue(
            assertFails("[".repeat(300)) { r ->
                repeat(300) { r.beginArray() }
            }.contains("deeper")
        )
    }
}
