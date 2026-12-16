package io.github.gamug.evangeliza.core.tokenizer.parity

import java.nio.ByteBuffer
import java.nio.charset.CharacterCodingException
import java.nio.charset.CodingErrorAction

/**
 * Splits strict UTF-8 [bytes] into lines like `read_lines` of scripts/tokenizer_oracle.py: it rejects a BOM,
 * any CR, invalid UTF-8 and empty lines. The message texts are the Python ones, followed by the [path].
 */
internal fun readQueryLines(bytes: ByteArray, path: String): List<String> {
    val problem = checkBytes(bytes)
    if (problem != null) throw ParityInputException("FAILED: $problem [$path]")
    val text = decodeStrict(bytes, path)
    if (text.isEmpty()) return emptyList()
    val lines = text.split("\n").toMutableList()
    if (lines.last().isEmpty()) lines.removeAt(lines.size - 1)
    val empty = lines.indexOfFirst { it.isEmpty() }
    if (empty >=
        0
    ) {
        throw ParityInputException("FAILED: line ${empty + 1} of the input is empty [$path]")
    }
    return lines
}

private fun checkBytes(bytes: ByteArray): String? = when {
    bytes.size >= 3 &&
        bytes[0] == 0xEF.toByte() && bytes[1] == 0xBB.toByte() && bytes[2] == 0xBF.toByte() ->
        "the input starts with a byte order mark"

    bytes.contains('\r'.code.toByte()) ->
        "the input contains a carriage return; use LF line endings"

    else -> null
}

private fun decodeStrict(bytes: ByteArray, path: String): String {
    val decoder =
        Charsets.UTF_8.newDecoder()
            .onMalformedInput(CodingErrorAction.REPORT)
            .onUnmappableCharacter(CodingErrorAction.REPORT)
    return try {
        decoder.decode(ByteBuffer.wrap(bytes)).toString()
    } catch (error: CharacterCodingException) {
        throw ParityInputException(
            "FAILED: the input is not valid UTF-8: ${error.message} [$path]",
            error
        )
    }
}
