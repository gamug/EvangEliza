package io.github.gamug.evangeliza.core.json

private const val FIRST_CONTROL_LIMIT = 0x20
private const val HEX_RADIX = 16
private const val HEX_DIGITS = 4
private const val LETTER_OFFSET = 10

/** Reads a JSON string with its escapes, including \uXXXX and surrogate pairs. */
internal fun JsonLexer.readString(): String {
    expectChar('"')
    val out = StringBuilder()
    while (true) {
        val c = next()
        when {
            c == EOF -> fail("unterminated string")
            c == '"'.code -> return out.toString()
            c == '\\'.code -> readEscape(out)
            c < FIRST_CONTROL_LIMIT -> fail("unescaped control character in a string")
            else -> out.append(c.toChar())
        }
    }
}

private fun JsonLexer.readEscape(out: StringBuilder) {
    when (next()) {
        '"'.code -> out.append('"')
        '\\'.code -> out.append('\\')
        '/'.code -> out.append('/')
        'b'.code -> out.append('\b')
        'f'.code -> out.append('\u000C')
        'n'.code -> out.append('\n')
        'r'.code -> out.append('\r')
        't'.code -> out.append('\t')
        'u'.code -> out.append(readUnicodeEscape())
        else -> fail("invalid escape in a string")
    }
}

private fun JsonLexer.readUnicodeEscape(): String {
    val first = readHex4()
    if (Character.isLowSurrogate(first)) fail("unpaired low surrogate escape")
    if (!Character.isHighSurrogate(first)) return first.toString()
    expectChar('\\')
    expectChar('u')
    val second = readHex4()
    if (!Character.isLowSurrogate(second)) fail("high surrogate escape without a low surrogate")
    return "$first$second"
}

private fun JsonLexer.readHex4(): Char {
    var value = 0
    repeat(HEX_DIGITS) {
        val digit = hexValue(next())
        if (digit < 0) fail("invalid hexadecimal digit in a \\u escape")
        value = value * HEX_RADIX + digit
    }
    return value.toChar()
}

private fun hexValue(c: Int): Int = when (c) {
    in '0'.code..'9'.code -> c - '0'.code
    in 'a'.code..'f'.code -> c - 'a'.code + LETTER_OFFSET
    in 'A'.code..'F'.code -> c - 'A'.code + LETTER_OFFSET
    else -> -1
}

/** Reads a JSON number and returns its literal text, for example `-1.5e3`. */
internal fun JsonLexer.readNumber(): String {
    val out = StringBuilder()
    if (peek() == '-'.code) out.append(next().toChar())
    readIntegerPart(out)
    if (peek() == '.'.code) {
        out.append(next().toChar())
        readDigits(out)
    }
    if (peek() == 'e'.code || peek() == 'E'.code) {
        out.append(next().toChar())
        if (peek() == '+'.code || peek() == '-'.code) out.append(next().toChar())
        readDigits(out)
    }
    return out.toString()
}

private fun JsonLexer.readIntegerPart(out: StringBuilder) {
    when (peek()) {
        '0'.code -> out.append(next().toChar())
        in '1'.code..'9'.code -> readDigits(out)
        else -> fail("expected a digit")
    }
}

private fun JsonLexer.readDigits(out: StringBuilder) {
    if (peek() !in '0'.code..'9'.code) fail("expected a digit")
    while (peek() in '0'.code..'9'.code) out.append(next().toChar())
}
