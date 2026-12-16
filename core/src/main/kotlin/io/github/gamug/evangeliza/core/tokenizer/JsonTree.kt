package io.github.gamug.evangeliza.core.tokenizer

import io.github.gamug.evangeliza.core.json.JsonReader
import io.github.gamug.evangeliza.core.json.JsonToken
import io.github.gamug.evangeliza.core.json.endDocument
import io.github.gamug.evangeliza.core.json.nextBoolean
import io.github.gamug.evangeliza.core.json.nextNull
import io.github.gamug.evangeliza.core.json.peek
import java.io.Reader

/**
 * Reads one value into plain Kotlin values: Map for an object, List for an array, String,
 * [JsonNumber], Boolean and null. Use it for small sections only; the vocabulary is read as a stream.
 */
internal fun JsonReader.readTree(): Any? = when (peek()) {
    JsonToken.BEGIN_OBJECT -> readObjectTree()

    JsonToken.BEGIN_ARRAY -> readArrayTree()

    JsonToken.STRING -> nextString()

    JsonToken.NUMBER -> JsonNumber(nextNumberLiteral())

    JsonToken.BOOLEAN -> nextBoolean()

    JsonToken.NULL -> {
        nextNull()
        null
    }

    else -> lexer.fail("expected a value")
}

private fun JsonReader.readObjectTree(): Map<String, Any?> {
    val members = LinkedHashMap<String, Any?>()
    beginObject()
    while (hasNext()) {
        val name = nextName()
        members[name] = readTree()
    }
    endObject()
    return members
}

private fun JsonReader.readArrayTree(): List<Any?> {
    val items = ArrayList<Any?>()
    beginArray()
    while (hasNext()) items.add(readTree())
    endArray()
    return items
}

/** Reads the whole [reader] as one JSON document into a tree, see [readTree]. */
internal fun readJsonDocument(reader: Reader): Any? {
    val json = JsonReader(reader)
    val tree = json.readTree()
    json.endDocument()
    return tree
}
