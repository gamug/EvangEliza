package io.github.gamug.evangeliza.core.json

/** The kind of the next value or closer, without consuming it. */
internal fun JsonReader.peek(): JsonToken {
    lexer.skipWhitespace()
    return when (lexer.peek()) {
        '{'.code -> JsonToken.BEGIN_OBJECT

        '}'.code -> JsonToken.END_OBJECT

        '['.code -> JsonToken.BEGIN_ARRAY

        ']'.code -> JsonToken.END_ARRAY

        '"'.code -> JsonToken.STRING

        't'.code, 'f'.code -> JsonToken.BOOLEAN

        'n'.code -> JsonToken.NULL

        EOF -> JsonToken.END_DOCUMENT

        else -> if (isNumberStart(
                lexer.peek()
            )
        ) {
            JsonToken.NUMBER
        } else {
            lexer.fail("unexpected character")
        }
    }
}

private fun isNumberStart(c: Int): Boolean = c == '-'.code || c in '0'.code..'9'.code

/** Reads `true` or `false`. */
internal fun JsonReader.nextBoolean(): Boolean {
    structure.beforeValue()
    val value = lexer.peek() == 't'.code
    lexer.expectWord(if (value) "true" else "false")
    structure.afterValue()
    return value
}

/** Reads `null`. */
internal fun JsonReader.nextNull() {
    structure.beforeValue()
    lexer.expectWord("null")
    structure.afterValue()
}

/** Reads a number that must be an integer in the Int range. */
internal fun JsonReader.nextInt(): Int {
    val literal = nextNumberLiteral()
    return literal.toIntOrNull() ?: lexer.fail("expected an integer, found $literal")
}

/** Reads and discards the next value, including nested containers. */
internal fun JsonReader.skipValue() {
    when (peek()) {
        JsonToken.BEGIN_OBJECT -> {
            beginObject()
            while (hasNext()) {
                nextName()
                skipValue()
            }
            endObject()
        }

        JsonToken.BEGIN_ARRAY -> {
            beginArray()
            while (hasNext()) skipValue()
            endArray()
        }

        JsonToken.STRING -> nextString()

        JsonToken.NUMBER -> nextNumberLiteral()

        JsonToken.BOOLEAN -> nextBoolean()

        JsonToken.NULL -> nextNull()

        else -> lexer.fail("expected a value")
    }
}

/** Checks that a single value was read and that only whitespace follows. */
internal fun JsonReader.endDocument() = structure.endDocument()
