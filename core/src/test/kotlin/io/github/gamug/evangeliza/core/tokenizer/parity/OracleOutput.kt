package io.github.gamug.evangeliza.core.tokenizer.parity

import io.github.gamug.evangeliza.core.tokenizer.JsonNumber

internal const val REGENERATE_FIX =
    "Fix: python scripts/tokenizer_oracle.py corpus --queries core/src/test/resources/tokenizer/parity-queries.txt"

/** One entry of `files` in the oracle manifest. [textsSha256] is null for the queries entry. */
internal data class OracleFile(
    val rows: Int,
    val sha256: String,
    val source: String,
    val inputSha256: String,
    val textsSha256: String?
)

/** The oracle manifest of tokenizer-oracle/manifest.json (written by `scripts/tokenizer_oracle.py corpus`). */
internal data class OracleManifest(
    val bosId: Int,
    val eosId: Int,
    val maxLength: Int,
    val tokenizersVersion: String,
    val modelFiles: Map<String, String>,
    val files: Map<String, OracleFile>
)

private class ManifestReader(private val path: String) {
    fun stale(field: String): Nothing =
        throw ParityInputException("STALE: $path: $field missing\n$REGENERATE_FIX")

    fun string(map: Map<*, *>, key: String, field: String = key): String =
        map[key] as? String ?: stale(field)

    fun int(map: Map<*, *>, key: String, field: String = key): Int =
        (map[key] as? JsonNumber)?.literal?.toIntOrNull() ?: stale(field)

    fun entries(map: Map<*, *>, key: String, field: String = key): Map<*, *> =
        map[key] as? Map<*, *> ?: stale(field)
}

/** Reads the manifest tree; a missing or wrongly typed field is STALE output of an older script. */
internal fun parseManifest(json: Map<*, *>, path: String): OracleManifest {
    val reader = ManifestReader(path)
    val version = reader.string(json, "tokenizers_version")
    val bosId = reader.int(json, "bos_id")
    val eosId = reader.int(json, "eos_id")
    val maxLength = reader.int(json, "max_length")
    val modelFiles = parseModelFiles(json, reader)
    val files = reader.entries(json, "files")
    val parsed = LinkedHashMap<String, OracleFile>()
    for (name in files.keys) {
        val key = name as String
        val entry = reader.entries(files, key, "files.$key")
        parsed[key] = parseFile(entry, key, reader)
    }
    return OracleManifest(bosId, eosId, maxLength, version, modelFiles, parsed)
}

private fun parseModelFiles(json: Map<*, *>, reader: ManifestReader): Map<String, String> {
    val list = json["model_files"] as? List<*> ?: reader.stale("model_files")
    val result = LinkedHashMap<String, String>()
    for (item in list) {
        val map = item as? Map<*, *> ?: reader.stale("model_files")
        result[reader.string(map, "file", "model_files.file")] =
            reader.string(map, "sha256", "model_files.sha256")
    }
    return result
}

private fun parseFile(entry: Map<*, *>, name: String, reader: ManifestReader): OracleFile {
    val prefix = "files.$name."
    val texts = if (entry.containsKey("texts_sha256")) {
        reader.string(entry, "texts_sha256", prefix + "texts_sha256")
    } else {
        null
    }
    return OracleFile(
        rows = reader.int(entry, "rows", prefix + "rows"),
        sha256 = reader.string(entry, "sha256", prefix + "sha256"),
        source = reader.string(entry, "source", prefix + "source"),
        inputSha256 = reader.string(entry, "input_sha256", prefix + "input_sha256"),
        textsSha256 = texts
    )
}

/**
 * Parses the oracle lines `{"<key>":N,"ids":[i,j,...]}` with canonical decimal numbers, LF line endings,
 * a final LF and no empty line. Returns the number N and the ids of each line.
 */
internal fun parseJsonl(bytes: ByteArray, key: String, path: String): List<Pair<Int, IntArray>> {
    if (bytes.isEmpty()) return emptyList()
    if (bytes.last() != '\n'.code.toByte()) {
        throw ParityInputException("FAILED: $path: the last line has no line feed")
    }
    val prefix = Regex("""^\{"$key":(0|[1-9][0-9]*),"ids":\[""")
    val lines = String(bytes, Charsets.UTF_8).removeSuffix("\n").split("\n")
    return lines.mapIndexed { index, line -> parseJsonlLine(line, prefix, "$path:${index + 1}") }
}

private fun parseJsonlLine(line: String, prefix: Regex, where: String): Pair<Int, IntArray> {
    val match = prefix.find(line)
    if (match == null || !line.endsWith("]}") || line.length < match.range.last + 4) {
        throw ParityInputException("FAILED: $where: not a strict oracle line")
    }
    val number = match.groupValues[1].toIntOrNull()
        ?: throw ParityInputException("FAILED: $where: the number is above ${Int.MAX_VALUE}")
    val body = line.substring(match.range.last + 1, line.length - 2)
    return number to parseIds(body, where)
}

private fun parseIds(body: String, where: String): IntArray {
    val tokens = body.split(",")
    return IntArray(tokens.size) { index ->
        val token = tokens[index]
        val canonical = token.isNotEmpty() && token.all { it in '0'..'9' } &&
            (token.length == 1 || token[0] != '0')
        if (!canonical) throw ParityInputException("FAILED: $where: not a strict oracle line")
        token.toIntOrNull()
            ?: throw ParityInputException("FAILED: $where: an id is above ${Int.MAX_VALUE}")
    }
}
