package io.github.gamug.evangeliza.core.tokenizer.parity

import io.github.gamug.evangeliza.core.tokenizer.E5Tokenizer
import java.io.File

private const val PINNED_TOKENIZERS_VERSION = "0.23.3"

/** The inputs of one oracle file: a bible version (`<stem>.csv`) or the test queries. */
internal class ParitySource(
    val name: String,
    val sourceName: String,
    val sourceBytes: ByteArray,
    val key: String,
    val rows: List<ParityRow>,
    val withTexts: Boolean
) {
    val jsonlName: String get() = "$name.jsonl"
}

private fun stale(path: String, what: String): Nothing =
    throw ParityInputException("STALE: $path: $what\n$REGENERATE_FIX")

/** Fails when the manifest does not describe the tokenizer and the model files that the test uses. */
internal fun checkManifestAgainstTokenizer(
    manifest: OracleManifest,
    tokenizer: E5Tokenizer,
    fixtureModelFiles: Map<String, String>,
    path: String
) {
    val problems = ArrayList<String>()
    if (manifest.tokenizersVersion != PINNED_TOKENIZERS_VERSION) {
        problems.add(
            "tokenizers_version ${manifest.tokenizersVersion}, expected $PINNED_TOKENIZERS_VERSION"
        )
    }
    if (manifest.bosId !=
        tokenizer.bosId
    ) {
        problems.add("bos_id ${manifest.bosId}, tokenizer ${tokenizer.bosId}")
    }
    if (manifest.eosId !=
        tokenizer.eosId
    ) {
        problems.add("eos_id ${manifest.eosId}, tokenizer ${tokenizer.eosId}")
    }
    if (manifest.maxLength != tokenizer.maxLength) {
        problems.add("max_length ${manifest.maxLength}, tokenizer ${tokenizer.maxLength}")
    }
    if (manifest.modelFiles != fixtureModelFiles) {
        problems.add("model_files differ from the committed fixture manifest")
    }
    if (problems.isNotEmpty()) {
        throw ParityInputException(
            "MISMATCH: $path: ${problems.joinToString("; ")}\n$REGENERATE_FIX"
        )
    }
}

/** Fails with STALE when a CSV listed in the manifest is missing from [sourceNames]. */
internal fun checkListedSources(manifest: OracleManifest, sourceNames: Set<String>, path: String) {
    for ((name, entry) in manifest.files) {
        if (name != "queries.jsonl" && entry.source !in sourceNames) {
            stale(path, "$name lists the source ${entry.source}, which is not in the bible folder")
        }
    }
}

/** Checks the oracle output of [source] against its inputs and returns the expected ids in input order. */
internal fun loadExpected(
    source: ParitySource,
    manifest: OracleManifest,
    oracleDir: File
): List<IntArray> {
    val manifestPath = File(oracleDir, "manifest.json").path
    val entry = manifest.files[source.jsonlName]
        ?: stale(manifestPath, "no entry for ${source.jsonlName}")
    if (entry.source != source.sourceName) {
        stale(
            manifestPath,
            "${source.jsonlName} comes from ${entry.source}, not from ${source.sourceName}"
        )
    }
    val file = requireFile(source.jsonlName, File(oracleDir, source.jsonlName), REGENERATE_FIX)
    val bytes = file.readBytes()
    val digest = sha256Hex(bytes)
    if (digest != entry.sha256) {
        throw ParityInputException(
            "CORRUPT: ${file.path} has SHA-256 $digest; the manifest says ${entry.sha256}\n$REGENERATE_FIX"
        )
    }
    val lines = parseJsonl(bytes, source.key, file.path)
    checkRows(source, entry, lines.size, file.path)
    checkInputHashes(source, entry)
    val wrong = lines.indices.firstOrNull { lines[it].first != source.rows[it].number }
    if (wrong != null) {
        throw ParityInputException(
            "INPUT: ${file.path}:${wrong + 1} has ${source.key} ${lines[wrong].first}, " +
                "the input has ${source.rows[wrong].number}\n$REGENERATE_FIX"
        )
    }
    return lines.map { it.second }
}

private fun checkRows(source: ParitySource, entry: OracleFile, jsonlLines: Int, path: String) {
    if (entry.rows != jsonlLines) {
        throw ParityInputException(
            "CORRUPT: $path has $jsonlLines lines; the manifest says ${entry.rows} rows\n$REGENERATE_FIX"
        )
    }
    if (entry.rows != source.rows.size) {
        throw ParityInputException(
            "INPUT: ${source.sourceName} has ${source.rows.size} rows; " +
                "the manifest says ${entry.rows}\n" +
                REGENERATE_FIX
        )
    }
}

private fun checkInputHashes(source: ParitySource, entry: OracleFile) {
    val input = sha256Hex(source.sourceBytes)
    if (input != entry.inputSha256) {
        throw ParityInputException(
            "INPUT: ${source.sourceName} has SHA-256 $input; " +
                "the manifest says ${entry.inputSha256}\n" +
                REGENERATE_FIX
        )
    }
    if (!source.withTexts) return
    val texts = textsSha256(source.rows.map { it.text })
    if (entry.textsSha256 ==
        null
    ) {
        stale(source.jsonlName, "files.${source.jsonlName}.texts_sha256 missing")
    }
    if (texts != entry.textsSha256) {
        throw ParityInputException(
            "INPUT: the texts parsed from ${source.sourceName} have SHA-256 $texts; " +
                "the manifest says ${entry.textsSha256}\n$REGENERATE_FIX"
        )
    }
}

/** SHA-256 of the texts without prefix, each followed by LF, as UTF-8 (the `texts_sha256` of the oracle). */
internal fun textsSha256(texts: List<String>): String {
    val joined = StringBuilder()
    for (text in texts) joined.append(text).append('\n')
    return sha256Hex(joined.toString().toByteArray(Charsets.UTF_8))
}
