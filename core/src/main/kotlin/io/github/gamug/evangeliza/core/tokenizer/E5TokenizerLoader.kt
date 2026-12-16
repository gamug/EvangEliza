package io.github.gamug.evangeliza.core.tokenizer

import io.github.gamug.evangeliza.core.json.JsonException
import java.io.BufferedReader
import java.io.File
import java.io.FileInputStream
import java.io.FileNotFoundException
import java.io.InputStreamReader
import java.io.Reader
import java.nio.charset.CharacterCodingException
import java.nio.charset.CodingErrorAction

private const val MIN_MAX_LENGTH = 3

/** Builds an [E5Tokenizer] from the tokenizer files of the model folder. */
object E5TokenizerLoader {
    /**
     * Reads `tokenizer.json`, `tokenizer_config.json` and `config.json` in [dir] as strict UTF-8.
     * Throws [FileNotFoundException] for a missing file and [TokenizerFormatException] for any
     * invalid file or unsupported feature.
     */
    fun fromModelDir(dir: File): E5Tokenizer {
        val files = listOf("tokenizer.json", "tokenizer_config.json", "config.json").map {
            File(dir, it)
        }
        files.forEach { requireFile(it) }
        val tokenizer = open(files[0])
        val tokenizerConfig = open(files[1])
        val config = open(files[2])
        return tokenizer.use { t ->
            tokenizerConfig.use { c -> config.use { m -> fromReaders(t, c, m) } }
        }
    }

    /** Builds the tokenizer from three open readers; the caller closes them. */
    fun fromReaders(
        tokenizerJson: Reader,
        tokenizerConfigJson: Reader,
        configJson: Reader
    ): E5Tokenizer {
        val maxLength =
            readMaxLength(
                parseDocument("tokenizer_config.json", tokenizerConfigJson),
                parseDocument("config.json", configJson)
            )
        val definition =
            try {
                parseTokenizerDefinition(tokenizerJson)
            } catch (e: JsonException) {
                tokenizerFormatError(
                    "tokenizer.json is not valid JSON: ${e.message}. Stop and report back to Design.",
                    e
                )
            } catch (e: CharacterCodingException) {
                tokenizerFormatError(
                    "tokenizer.json is not valid UTF-8. Stop and report back to Design.",
                    e
                )
            }
        return E5Tokenizer(maxLength, definition)
    }

    private fun requireFile(file: File) {
        if (!file.isFile) throw FileNotFoundException("MISSING: ${file.name} at ${file.path}")
    }

    private fun open(file: File): Reader {
        val decoder =
            Charsets.UTF_8.newDecoder()
                .onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT)
        return BufferedReader(InputStreamReader(FileInputStream(file), decoder))
    }

    private fun parseDocument(name: String, reader: Reader): Map<*, *> = try {
        readJsonDocument(reader).requireObject(name)
    } catch (e: JsonException) {
        tokenizerFormatError(
            "$name is not valid JSON: ${e.message}. Stop and report back to Design.",
            e
        )
    } catch (e: CharacterCodingException) {
        tokenizerFormatError("$name is not valid UTF-8. Stop and report back to Design.", e)
    }

    // The same checks as read_max_length in scripts/tokenizer_oracle.py,
    // plus room for the two special tokens.
    private fun readMaxLength(tokenizerConfig: Map<*, *>, config: Map<*, *>): Int {
        val value = (tokenizerConfig["model_max_length"] as? JsonNumber)?.literal?.toIntOrNull()
        val limit = (config["max_position_embeddings"] as? JsonNumber)?.literal?.toIntOrNull()
        val problem =
            when {
                value == null || value < MIN_MAX_LENGTH ->
                    "model_max_length is ${tokenizerConfig["model_max_length"]}, " +
                        "not an integer of at least 3"

                limit == null || limit <= 0 ->
                    "max_position_embeddings is ${config["max_position_embeddings"]}, " +
                        "not a positive integer"

                value > limit -> "model_max_length $value is above max_position_embeddings $limit"

                else -> null
            }
        if (problem != null ||
            value == null
        ) {
            tokenizerFormatError("FAILED: $problem. Stop and report back to Design.")
        }
        return value
    }
}
