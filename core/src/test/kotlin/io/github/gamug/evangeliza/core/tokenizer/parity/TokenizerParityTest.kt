package io.github.gamug.evangeliza.core.tokenizer.parity

import io.github.gamug.evangeliza.core.tokenizer.E5Tokenizer
import io.github.gamug.evangeliza.core.tokenizer.E5TokenizerLoader
import io.github.gamug.evangeliza.core.tokenizer.FixtureData
import io.github.gamug.evangeliza.core.tokenizer.passageInput
import io.github.gamug.evangeliza.core.tokenizer.queryInput
import io.github.gamug.evangeliza.core.tokenizer.readJsonDocument
import java.io.File
import java.io.StringReader
import org.junit.Assert.fail
import org.junit.Test

private const val TASK = "tokenizerParity"
private const val FIX_BIBLE =
    "Fix: put the licensed bible CSV files in bible/ (docs/ENVIRONMENT.md, Tokenizer oracle)"
private const val LICENSED = "rvg_2004"

/**
 * LOCAL ONLY: compares the Kotlin tokenizer with the full oracle output over bible/ and the test queries.
 * Run it with `./gradlew :core:tokenizerParity`. The `test` task skips it (core/build.gradle.kts), so CI never needs
 * the model files or the licensed Bible text. It never skips silently: missing or stale inputs fail it.
 * The output holds labels, indices and token ids only, never verse text.
 */
class TokenizerParityTest {
    @Test
    fun kotlinTokenizerMatchesTheFullOracle() {
        val modelDir = modelDir(TASK)
        checkModelFiles(modelDir)
        val tokenizer = E5TokenizerLoader.fromModelDir(modelDir)
        val oracleDir =
            requireDir(
                "oracle folder",
                File(requireProperty("evangeliza.oracleDir", TASK)),
                REGENERATE_FIX
            )
        val manifestFile =
            requireFile("manifest.json", File(oracleDir, "manifest.json"), REGENERATE_FIX)
        val manifest = readManifest(manifestFile, tokenizer)
        val sources = loadSources(
            requireDir(
                "bible folder",
                File(requireProperty("evangeliza.bibleDir", TASK)),
                FIX_BIBLE
            ),
            requireFile(
                "parity queries",
                File(requireProperty("evangeliza.parityQueries", TASK)),
                "Fix: restore core/src/test/resources/tokenizer/parity-queries.txt from Git"
            )
        )
        checkListedSources(
            manifest,
            sources.filter {
                it.withTexts
            }.map { it.sourceName }.toSet(),
            manifestFile.path
        )
        val results = sources.map { compare(it, manifest, oracleDir, tokenizer) }
        val header = headerLines(manifest, manifestFile, oracleDir, sources)
        println(formatReport(header, results))
        writeReport(
            File(requireProperty("evangeliza.parityReport", TASK)),
            formatReport(header, results, setOf(LICENSED))
        )
        val differing = results.sumOf { it.mismatches }
        if (differing >
            0
        ) {
            fail("$differing of ${results.sumOf { it.compared }} lines differ; Verdict: FAIL")
        }
    }

    private fun readManifest(file: File, tokenizer: E5Tokenizer): OracleManifest {
        val tree = readJsonDocument(StringReader(file.readText(Charsets.UTF_8))) as? Map<*, *>
            ?: throw ParityInputException(
                "STALE: ${file.path}: the manifest is not a JSON object\n$REGENERATE_FIX"
            )
        val manifest = parseManifest(tree, file.path)
        val fixtureFiles = (FixtureData.manifest()["model_files"] as List<*>).associate { entry ->
            val map = entry as Map<*, *>
            map["file"] as String to map["sha256"] as String
        }
        checkManifestAgainstTokenizer(manifest, tokenizer, fixtureFiles, file.path)
        return manifest
    }

    private fun compare(
        source: ParitySource,
        manifest: OracleManifest,
        oracleDir: File,
        tokenizer: E5Tokenizer
    ): SourceResult {
        val expected = loadExpected(source, manifest, oracleDir)
        return compareSource(
            source.name,
            source.rows,
            expected,
            manifest.maxLength,
            tokenizer::encode
        )
    }

    private fun headerLines(
        manifest: OracleManifest,
        manifestFile: File,
        oracleDir: File,
        sources: List<ParitySource>
    ): List<String> {
        val header = ArrayList<String>()
        header.add("Kotlin tokenizer parity (FR-013, WI-009, TASK-025)")
        header.add(
            "tokenizers ${manifest.tokenizersVersion}, max_length ${manifest.maxLength}, " +
                "bos_id ${manifest.bosId}, eos_id ${manifest.eosId}"
        )
        header.add("${sha256Hex(manifestFile.readBytes())}  manifest.json")
        for (source in sources) {
            header.add(
                "${sha256Hex(File(oracleDir, source.jsonlName).readBytes())}  ${source.jsonlName}"
            )
            header.add("${sha256Hex(source.sourceBytes)}  ${source.sourceName}")
        }
        return header
    }

    private fun writeReport(file: File, text: String) {
        file.absoluteFile.parentFile?.mkdirs()
        file.writeText(text, Charsets.UTF_8)
    }
}

private fun loadSources(bibleDir: File, queriesFile: File): List<ParitySource> {
    val csvFiles = bibleDir.listFiles { file ->
        file.isFile &&
            file.name.lowercase().endsWith(".csv")
    }
        ?.sortedBy { it.name }.orEmpty()
    if (csvFiles.isEmpty()) {
        throw ParityInputException(
            "MISSING: no CSV file in ${bibleDir.path}\n$FIX_BIBLE"
        )
    }
    val sources = ArrayList<ParitySource>()
    for (file in csvFiles) sources.add(bibleSource(file))
    sources.add(querySource(queriesFile))
    return sources
}

private fun bibleSource(file: File): ParitySource {
    val bytes = file.readBytes()
    val name = file.nameWithoutExtension
    val rows = BibleCsv.parse(bytes, file.path).map {
        val label = "$name verse_id ${it.id} (${it.book} ${it.chapter}:${it.verse})"
        ParityRow(it.id, label, it.text, passageInput(it.text))
    }
    return ParitySource(name, file.name, bytes, "verse_id", rows, true)
}

private fun querySource(file: File): ParitySource {
    val bytes = file.readBytes()
    val rows = readQueryLines(bytes, file.path).mapIndexed { index, line ->
        ParityRow(index + 1, "queries line ${index + 1}", line, queryInput(line))
    }
    return ParitySource(
        "queries",
        file.name,
        bytes,
        "line",
        rows,
        false
    )
}
