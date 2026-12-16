package io.github.gamug.evangeliza.core.tokenizer.parity

import io.github.gamug.evangeliza.core.tokenizer.readJsonDocument
import java.io.StringReader
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

private const val PATH = "oracle/rv.jsonl"

private fun message(text: String, key: String = "verse_id"): String =
    assertThrows(ParityInputException::class.java) {
        parseJsonl(text.toByteArray(), key, PATH)
    }.message.orEmpty()

private const val MANIFEST =
    """{"tokenizers_version":"0.23.3","bos_id":0,"eos_id":2,"max_length":512,
"model_files":[{"file":"a.json","sha256":"aa"},{"file":"b.json","sha256":"bb"}],
"files":{"rv.jsonl":{"rows":2,"sha256":"cc","source":"rv.csv","input_sha256":"dd","texts_sha256":"ee"},
"queries.jsonl":{"rows":1,"sha256":"ff","source":"q.txt","input_sha256":"gg"}}}"""

private fun tree(json: String): Map<*, *> = readJsonDocument(StringReader(json)) as Map<*, *>

class OracleOutputTest {
    @Test
    fun parsesGoodLines() {
        val lines =
            parseJsonl(
                "{\"verse_id\":1,\"ids\":[0,5,2]}\n{\"verse_id\":20,\"ids\":[0,2]}\n".toByteArray(),
                "verse_id",
                PATH
            )
        assertEquals(listOf(1, 20), lines.map { it.first })
        assertEquals(listOf(0, 5, 2), lines[0].second.toList())
    }

    @Test
    fun anEmptyFileHasNoLines() {
        assertEquals(0, parseJsonl(ByteArray(0), "line", PATH).size)
    }

    @Test
    fun rejectsLeadingZerosNegativeNumbersAndSpaces() {
        assertTrue(
            message("{\"verse_id\":1,\"ids\":[0,05,2]}\n").startsWith("FAILED: oracle/rv.jsonl:1:")
        )
        assertTrue(message("{\"verse_id\":1,\"ids\":[0,-5,2]}\n").startsWith("FAILED: "))
        assertTrue(message("{\"verse_id\":1,\"ids\":[0, 5,2]}\n").startsWith("FAILED: "))
        assertTrue(message("{\"verse_id\":01,\"ids\":[0,2]}\n").startsWith("FAILED: "))
    }

    @Test
    fun rejectsAnEmptyIdList() {
        assertTrue(message("{\"verse_id\":1,\"ids\":[]}\n").startsWith("FAILED: "))
    }

    @Test
    fun rejectsAMissingFinalLineFeed() {
        assertEquals(
            "FAILED: oracle/rv.jsonl: the last line has no line feed",
            message("{\"verse_id\":1,\"ids\":[0,2]}")
        )
    }

    @Test
    fun rejectsAnEmptyLineAndNamesIt() {
        assertEquals(
            "FAILED: oracle/rv.jsonl:2: not a strict oracle line",
            message("{\"verse_id\":1,\"ids\":[0,2]}\n\n{\"verse_id\":2,\"ids\":[0,2]}\n")
        )
    }

    @Test
    fun rejectsTheWrongKeyAndCarriageReturns() {
        assertTrue(message("{\"line\":1,\"ids\":[0,2]}\n").startsWith("FAILED: "))
        assertTrue(message("{\"verse_id\":1,\"ids\":[0,2]}\r\n").startsWith("FAILED: "))
    }

    @Test
    fun rejectsIdsAboveTheIntRange() {
        assertTrue(
            message("{\"verse_id\":1,\"ids\":[0,99999999999]}\n").contains("above 2147483647")
        )
    }

    @Test
    fun parsesTheManifest() {
        val manifest = parseManifest(tree(MANIFEST), "manifest.json")
        assertEquals(512, manifest.maxLength)
        assertEquals(mapOf("a.json" to "aa", "b.json" to "bb"), manifest.modelFiles)
        assertEquals(OracleFile(2, "cc", "rv.csv", "dd", "ee"), manifest.files["rv.jsonl"])
        assertEquals(OracleFile(1, "ff", "q.txt", "gg", null), manifest.files["queries.jsonl"])
    }

    @Test
    fun aManifestWithoutModelFilesIsStale() {
        val old = MANIFEST.replace("model_files", "tokenizer_files")
        val text = assertThrows(ParityInputException::class.java) {
            parseManifest(tree(old), "manifest.json")
        }.message.orEmpty()
        assertEquals("STALE: manifest.json: model_files missing\n$REGENERATE_FIX", text)
    }

    @Test
    fun aManifestWithoutInputHashesIsStale() {
        val old = MANIFEST.replace("\"input_sha256\":\"dd\",", "")
        val text = assertThrows(ParityInputException::class.java) {
            parseManifest(tree(old), "manifest.json")
        }.message.orEmpty()
        assertTrue(text.startsWith("STALE: manifest.json: files.rv.jsonl.input_sha256 missing"))
    }

    @Test
    fun aWronglyTypedFieldIsStale() {
        val bad = MANIFEST.replace("\"bos_id\":0", "\"bos_id\":\"0\"")
        val text = assertThrows(ParityInputException::class.java) {
            parseManifest(tree(bad), "manifest.json")
        }.message.orEmpty()
        assertTrue(text.startsWith("STALE: manifest.json: bos_id missing"))
    }
}
