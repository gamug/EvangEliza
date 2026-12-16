package io.github.gamug.evangeliza.core.json

import java.io.Reader

/**
 * A strict RFC 8259 pull reader. Pass the reader the document and read it value by value, so that a
 * large array never becomes an object tree. Errors are [JsonException] with the character offset.
 * More operations (peek, nextInt, nextBoolean, nextNull, skipValue, endDocument) are extensions in
 * `JsonReaderExtensions.kt`.
 */
internal class JsonReader(reader: Reader) {
    internal val lexer = JsonLexer(reader)
    internal val structure = JsonStructure(lexer)

    /** Consumes `{`. */
    fun beginObject() {
        structure.beforeValue()
        lexer.expectChar('{')
        structure.enter(Container.OBJECT)
    }

    /** Consumes `}` after the last member. */
    fun endObject() = structure.exit(Container.OBJECT)

    /** Consumes `[`. */
    fun beginArray() {
        structure.beforeValue()
        lexer.expectChar('[')
        structure.enter(Container.ARRAY)
    }

    /** Consumes `]` after the last element. */
    fun endArray() = structure.exit(Container.ARRAY)

    /** True when another member or element follows in the current object or array. */
    fun hasNext(): Boolean = structure.hasNext()

    /** Reads the next member name and its colon. */
    fun nextName(): String {
        structure.beforeName()
        val name = lexer.readString()
        lexer.skipWhitespace()
        lexer.expectChar(':')
        structure.nameRead()
        return name
    }

    /** Reads a string value. */
    fun nextString(): String {
        structure.beforeValue()
        val value = lexer.readString()
        structure.afterValue()
        return value
    }

    /** Reads a number value and returns its literal text. */
    fun nextNumberLiteral(): String {
        structure.beforeValue()
        val value = lexer.readNumber()
        structure.afterValue()
        return value
    }
}
