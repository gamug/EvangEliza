package io.github.gamug.evangeliza.core.tokenizer

import java.io.File
import java.io.FileNotFoundException
import java.io.StringReader
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class E5TokenizerLoaderTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val sections = TinyTokenizerJson.sections

    private fun assertRejected(
        expected: String,
        json: String,
        tokenizerConfig: String = TinyTokenizerJson.tokenizerConfig(),
        config: String = TinyTokenizerJson.config()
    ) {
        try {
            TinyTokenizerJson.load(json, tokenizerConfig, config)
            fail("expected a TokenizerFormatException containing: $expected")
        } catch (e: TokenizerFormatException) {
            assertTrue(
                "${e.message} should contain $expected",
                e.message.orEmpty().contains(expected)
            )
        }
    }

    private fun assertUnsupported(path: String, json: String) {
        assertRejected("UNSUPPORTED tokenizer.json: $path is ", json)
        assertRejected("Stop and report back to Design.", json)
    }

    private fun section(name: String, change: (String) -> String) =
        TinyTokenizerJson.json(mapOf(name to change(sections.getValue(name))))

    @Test
    fun loadsTheTinyTokenizer() {
        assertEquals(listOf(0, 5, 2), TinyTokenizerJson.load().encode("a").toList())
    }

    @Test
    fun loadsTheBaseLayout() {
        val tokenizer = TinyTokenizerJson.load(TinyTokenizerJson.baseJson())
        assertEquals(listOf(0, 5, 7, 2), tokenizer.encode(" a  b ").toList())
    }

    @Test
    fun rejectsABaseNormalizerWithAnExtraKey() {
        val json = TinyTokenizerJson.baseJson(
            mapOf(
                "normalizer" to TinyTokenizerJson.baseJson()
                    .substringAfter("\"normalizer\":")
                    .substringBefore(",\"pre_tokenizer\"")
                    .replaceFirst("\"type\":", "\"extra\":1,\"type\":")
            )
        )
        assertUnsupported("normalizer.extra", json)
    }

    private fun basePreTokenizerRejected(path: String, change: (String) -> String) {
        val original = TinyTokenizerJson.baseJson()
            .substringAfter("\"pre_tokenizer\":")
            .substringBefore(",\"post_processor\"")
        assertUnsupported(
            path,
            TinyTokenizerJson.baseJson(mapOf("pre_tokenizer" to change(original)))
        )
    }

    @Test
    fun rejectsABasePreTokenizerThatIsNotThePinnedSequence() {
        basePreTokenizerRejected("pre_tokenizer.pretokenizers.size") {
            it.replace("]}", ",{\"type\":\"WhitespaceSplit\"}]}")
        }
        basePreTokenizerRejected("pre_tokenizer.pretokenizers[0]") {
            it.replace("\"WhitespaceSplit\"", "\"Whitespace\"")
        }
        basePreTokenizerRejected("pre_tokenizer.pretokenizers[1].prepend_scheme") {
            it.replace(
                "\"add_prefix_space\"",
                "\"prepend_scheme\":\"first\",\"add_prefix_space\""
            )
        }
        basePreTokenizerRejected("pre_tokenizer.pretokenizers[1].add_prefix_space") {
            it.replace("\"add_prefix_space\":true", "\"add_prefix_space\":false")
        }
        basePreTokenizerRejected("pre_tokenizer.pretokenizers[1].add_prefix_space") {
            it.replace(",\"add_prefix_space\":true", "")
        }
        basePreTokenizerRejected("pre_tokenizer.extra") {
            it.replaceFirst("\"type\":", "\"extra\":1,\"type\":")
        }
    }

    @Test
    fun rejectsMixedLayouts() {
        val baseJson = TinyTokenizerJson.baseJson()
        val baseNormalizer = baseJson.substringAfter("\"normalizer\":")
            .substringBefore(",\"pre_tokenizer\"")
        val basePreTokenizer = baseJson.substringAfter("\"pre_tokenizer\":")
            .substringBefore(",\"post_processor\"")
        assertUnsupported(
            "normalizer and pre_tokenizer",
            TinyTokenizerJson.json(mapOf("pre_tokenizer" to basePreTokenizer))
        )
        assertUnsupported(
            "normalizer and pre_tokenizer",
            TinyTokenizerJson.json(mapOf("normalizer" to baseNormalizer))
        )
    }

    @Test
    fun acceptsSectionsInAnyOrder() {
        val reordered = sections.entries.reversed().joinToString(",", "{", "}") {
            "\"${it.key}\":${it.value}"
        }
        assertEquals(listOf(0, 5, 2), TinyTokenizerJson.load(reordered).encode("a").toList())
    }

    @Test
    fun rejectsAnotherVersion() {
        assertUnsupported("version", section("version") { "\"2.0\"" })
    }

    @Test
    fun rejectsAnUnknownTopLevelKey() {
        assertUnsupported("surprise", TinyTokenizerJson.json(extraMembers = "\"surprise\":1"))
    }

    @Test
    fun rejectsAMissingSection() {
        assertUnsupported("normalizer", TinyTokenizerJson.json(mapOf("normalizer" to null)))
        assertUnsupported("model", TinyTokenizerJson.json(mapOf("model" to null)))
    }

    @Test
    fun rejectsAddedTokenProblems() {
        val added = sections.getValue("added_tokens")
        assertUnsupported(
            "added_tokens[0].special",
            section("added_tokens") {
                added.replaceFirst("\"special\":true", "\"special\":false")
            }
        )
        assertUnsupported(
            "added_tokens[0].normalized",
            section("added_tokens") {
                added.replaceFirst("\"normalized\":false", "\"normalized\":true")
            }
        )
        assertUnsupported(
            "added_tokens[0].single_word",
            section("added_tokens") {
                added.replaceFirst("\"single_word\":false", "\"single_word\":true")
            }
        )
        assertUnsupported(
            "added_tokens[0].rstrip",
            section("added_tokens") {
                added.replaceFirst("\"rstrip\":false", "\"rstrip\":true")
            }
        )
        assertUnsupported(
            "added_tokens[0].extra",
            section("added_tokens") {
                added.replaceFirst("\"id\":0,", "\"id\":0,\"extra\":1,")
            }
        )
        assertUnsupported(
            "added_tokens[0].lstrip",
            section("added_tokens") {
                added.replaceFirst("\"lstrip\":false", "\"lstrip\":1")
            }
        )
        assertUnsupported(
            "added_tokens[0].content",
            section("added_tokens") {
                added.replaceFirst("\"content\":\"<s>\"", "\"content\":5")
            }
        )
        assertUnsupported(
            "added_tokens[0].id",
            section("added_tokens") {
                added.replaceFirst("\"id\":0", "\"id\":\"zero\"")
            }
        )
        assertUnsupported("added_tokens", section("added_tokens") { "{}" })
        assertUnsupported("added_tokens[0]", section("added_tokens") { "[1]" })
    }

    @Test
    fun rejectsAnAddedTokenThatDiffersFromTheVocabulary() {
        val added = sections.getValue("added_tokens")
        assertUnsupported(
            "added_tokens[0] (id 0) vocabulary piece",
            section("added_tokens") {
                added.replaceFirst("\"content\":\"<s>\"", "\"content\":\"<x>\"")
            }
        )
        assertUnsupported(
            "added_tokens[4] (id 99) vocabulary piece",
            section("added_tokens") {
                added.replace("\"id\":10", "\"id\":99")
            }
        )
    }

    @Test
    fun rejectsANormalizerThatIsNotThePinnedSequence() {
        val normalizer = sections.getValue("normalizer")
        assertUnsupported(
            "normalizer.type",
            section("normalizer") {
                it.replaceFirst("\"Sequence\"", "\"NFKC\"")
            }
        )
        assertUnsupported("normalizer", section("normalizer") { "[]" })
        assertUnsupported(
            "normalizer.normalizers.size",
            section("normalizer") {
                normalizer.replaceFirst(
                    ",{\"type\":\"Replace\"",
                    ",{\"type\":\"Replace\"},{\"type\":\"Replace\""
                )
            }
        )
        assertUnsupported(
            "normalizer.normalizers[0].type",
            section("normalizer") {
                it.replaceFirst("\"Precompiled\"", "\"Lowercase\"")
            }
        )
        assertUnsupported(
            "normalizer.normalizers[1]",
            section("normalizer") {
                it.replace(" {2,}", " {3,}")
            }
        )
        assertUnsupported(
            "normalizer.normalizers[0].extra",
            section("normalizer") {
                it.replaceFirst("\"type\":\"Precompiled\"", "\"extra\":1,\"type\":\"Precompiled\"")
            }
        )
        assertUnsupported(
            "normalizer.extra",
            section("normalizer") {
                it.replaceFirst("\"type\":\"Sequence\"", "\"extra\":1,\"type\":\"Sequence\"")
            }
        )
        assertUnsupported(
            "normalizer.normalizers[0].precompiled_charsmap",
            section("normalizer") {
                it.replaceFirst(
                    Regex("\"precompiled_charsmap\":\"[^\"]*\""),
                    "\"precompiled_charsmap\":5"
                )
            }
        )
    }

    @Test
    fun rejectsAMalformedCharsmap() {
        val bad =
            section("normalizer") {
                it.replaceFirst(
                    Regex("\"precompiled_charsmap\":\"[^\"]*\""),
                    "\"precompiled_charsmap\":\"AAAA\""
                )
            }
        assertRejected("charsmap", bad)
    }

    @Test
    fun rejectsAPreTokenizerThatIsNotThePinnedMetaspace() {
        assertUnsupported(
            "pre_tokenizer.type",
            section("pre_tokenizer") {
                it.replace("\"Metaspace\"", "\"Whitespace\"")
            }
        )
        assertUnsupported(
            "pre_tokenizer.replacement",
            section("pre_tokenizer") {
                it.replace("\"replacement\":\"\u2581\"", "\"replacement\":\"_\"")
            }
        )
        assertUnsupported(
            "pre_tokenizer.prepend_scheme",
            section("pre_tokenizer") {
                it.replace(",\"prepend_scheme\":\"always\"", "")
            }
        )
        assertUnsupported(
            "pre_tokenizer.prepend_scheme",
            section("pre_tokenizer") {
                it.replace("\"always\"", "\"first\"")
            }
        )
        assertUnsupported(
            "pre_tokenizer.split",
            section("pre_tokenizer") {
                it.replace("\"prepend_scheme\"", "\"split\":false,\"prepend_scheme\"")
            }
        )
        assertUnsupported(
            "pre_tokenizer.extra",
            section("pre_tokenizer") {
                it.replace("\"prepend_scheme\"", "\"extra\":1,\"prepend_scheme\"")
            }
        )
    }

    @Test
    fun acceptsSplitTrueInThePreTokenizer() {
        val json =
            section("pre_tokenizer") {
                it.replace("\"prepend_scheme\"", "\"split\":true,\"prepend_scheme\"")
            }
        assertEquals(listOf(0, 5, 2), TinyTokenizerJson.load(json).encode("a").toList())
    }

    @Test
    fun rejectsAPostProcessorThatIsNotThePinnedTemplate() {
        assertUnsupported(
            "post_processor.type",
            section("post_processor") {
                it.replace("TemplateProcessing", "BertProcessing")
            }
        )
        assertUnsupported(
            "post_processor.single",
            section("post_processor") {
                it.replaceFirst("{\"SpecialToken\":{\"id\":\"<s>\",\"type_id\":0}},", "")
            }
        )
        assertUnsupported(
            "post_processor.extra",
            section("post_processor") {
                it.replaceFirst("\"type\":\"Template", "\"extra\":1,\"type\":\"Template")
            }
        )
        assertUnsupported(
            "post_processor.special_tokens.<s>.ids.size",
            section("post_processor") {
                it.replace("\"ids\":[0]", "\"ids\":[0,1]")
            }
        )
        assertUnsupported(
            "post_processor.special_tokens.</s>.tokens",
            section("post_processor") {
                it.replace("\"tokens\":[\"</s>\"]", "\"tokens\":[\"x\"]")
            }
        )
        assertUnsupported(
            "post_processor.special_tokens.extra",
            section("post_processor") {
                it.replace("\"special_tokens\":{", "\"special_tokens\":{\"extra\":{},")
            }
        )
        assertUnsupported(
            "post_processor.special_tokens.<s>.ids[0]",
            section("post_processor") {
                it.replace("\"ids\":[0]", "\"ids\":[\"x\"]")
            }
        )
        assertUnsupported(
            "post_processor special token id",
            section("post_processor") {
                it.replace("\"ids\":[0]", "\"ids\":[500]")
            }
        )
    }

    @Test
    fun rejectsAModelThatIsNotThePinnedUnigram() {
        assertUnsupported("model.type", section("model") { it.replace("\"Unigram\"", "\"BPE\"") })
        assertUnsupported(
            "model.byte_fallback",
            section("model") {
                it.replace("\"byte_fallback\":false", "\"byte_fallback\":true")
            }
        )
        assertUnsupported(
            "model.extra",
            section("model") {
                it.replace("\"unk_id\":3", "\"unk_id\":3,\"extra\":1")
            }
        )
        assertUnsupported(
            "model.unk_id",
            section("model") {
                it.replace("\"unk_id\":3", "\"unk_id\":99")
            }
        )
        assertUnsupported(
            "model.unk_id",
            section("model") {
                it.replace("\"unk_id\":3", "\"unk_id\":\"3\"")
            }
        )
    }

    @Test
    fun acceptsAModelWithoutByteFallback() {
        val json = section("model") { it.replace(",\"byte_fallback\":false", "") }
        assertEquals(listOf(0, 5, 2), TinyTokenizerJson.load(json).encode("a").toList())
    }

    @Test
    fun rejectsVocabularyEntriesThatAreNotStringNumberPairs() {
        assertUnsupported(
            "model.vocab[0]",
            section("model") {
                it.replace("[\"<s>\",0.0]", "[\"<s>\",0.0,1]")
            }
        )
        assertUnsupported(
            "model.vocab[0]",
            section("model") {
                it.replace("[\"<s>\",0.0]", "[\"<s>\"]")
            }
        )
        assertUnsupported("model.vocab[0]", section("model") { it.replace("[\"<s>\",0.0]", "[]") })
        assertUnsupported(
            "model.vocab[0] score",
            section("model") {
                it.replace("[\"<s>\",0.0]", "[\"<s>\",1e999]")
            }
        )
    }

    @Test
    fun rejectsJsonThatIsNotValid() {
        assertRejected("not valid JSON", TinyTokenizerJson.json().dropLast(1))
        assertRejected("not valid JSON", TinyTokenizerJson.json() + "x")
        assertRejected(
            "not valid JSON",
            section("model") {
                it.replace("\"vocab\":[[", "\"vocab\":[1,[")
            }
        )
    }

    @Test
    fun readsTheMaximumLengthFromTheConfigFiles() {
        assertEquals(8, TinyTokenizerJson.load().maxLength)
        val tokenizer = TinyTokenizerJson.load(
            tokenizerConfig = TinyTokenizerJson.tokenizerConfig("5")
        )
        assertEquals(5, tokenizer.maxLength)
        assertEquals(5, tokenizer.encode("a b b b b b").size)
    }

    @Test
    fun rejectsABadMaximumLength() {
        val json = TinyTokenizerJson.json()
        assertRejected(
            "model_max_length is 2",
            json,
            tokenizerConfig = TinyTokenizerJson.tokenizerConfig("2")
        )
        assertRejected(
            "model_max_length is 1.5",
            json,
            tokenizerConfig = TinyTokenizerJson.tokenizerConfig("1.5")
        )
        assertRejected(
            "model_max_length is null",
            json,
            tokenizerConfig = TinyTokenizerJson.tokenizerConfig("null")
        )
        assertRejected("model_max_length is null", json, tokenizerConfig = "{}")
        assertRejected(
            "model_max_length 9 is above max_position_embeddings 8",
            json,
            tokenizerConfig = TinyTokenizerJson.tokenizerConfig("9")
        )
        assertRejected("max_position_embeddings is 0", json, config = TinyTokenizerJson.config("0"))
        assertRejected("max_position_embeddings is null", json, config = "{}")
    }

    @Test
    fun rejectsConfigFilesThatAreNotJsonObjects() {
        assertRejected(
            "tokenizer_config.json is not valid JSON",
            TinyTokenizerJson.json(),
            tokenizerConfig = "{"
        )
        assertRejected("config.json is not valid JSON", TinyTokenizerJson.json(), config = "{} x")
        assertRejected(
            "UNSUPPORTED tokenizer.json: tokenizer_config.json is []",
            TinyTokenizerJson.json(),
            tokenizerConfig = "[]"
        )
    }

    private fun writeModelDir(dir: File, skip: String? = null) {
        val files =
            mapOf(
                "tokenizer.json" to TinyTokenizerJson.json(),
                "tokenizer_config.json" to TinyTokenizerJson.tokenizerConfig(),
                "config.json" to TinyTokenizerJson.config()
            )
        for ((name, text) in files) {
            if (name !=
                skip
            ) {
                File(dir, name).writeText(text, Charsets.UTF_8)
            }
        }
    }

    @Test
    fun loadsFromAModelDirectory() {
        val dir = folder.newFolder("model")
        writeModelDir(dir)
        assertEquals(listOf(0, 5, 7, 2), E5TokenizerLoader.fromModelDir(dir).encode("a b").toList())
    }

    @Test
    fun aMissingFileIsReportedWithItsPath() {
        val dir = folder.newFolder("partial")
        writeModelDir(dir, skip = "config.json")
        try {
            E5TokenizerLoader.fromModelDir(dir)
            fail("expected a FileNotFoundException")
        } catch (e: FileNotFoundException) {
            assertTrue(e.message.orEmpty().startsWith("MISSING: config.json at "))
        }
    }

    @Test
    fun aFileThatIsNotUtf8IsRejected() {
        val dir = folder.newFolder("latin1")
        writeModelDir(dir)
        File(
            dir,
            "tokenizer.json"
        ).writeBytes(
            TinyTokenizerJson.json().toByteArray(Charsets.UTF_8) + byteArrayOf(0xE9.toByte())
        )
        try {
            E5TokenizerLoader.fromModelDir(dir)
            fail("expected a TokenizerFormatException")
        } catch (e: TokenizerFormatException) {
            assertTrue(e.message.orEmpty(), e.message.orEmpty().contains("UTF-8"))
        }
        File(dir, "tokenizer.json").writeText(TinyTokenizerJson.json(), Charsets.UTF_8)
        File(
            dir,
            "config.json"
        ).writeBytes(byteArrayOf('{'.code.toByte(), 0xE9.toByte(), '}'.code.toByte()))
        try {
            E5TokenizerLoader.fromModelDir(dir)
            fail("expected a TokenizerFormatException")
        } catch (e: TokenizerFormatException) {
            assertTrue(
                e.message.orEmpty(),
                e.message.orEmpty().contains("config.json is not valid UTF-8")
            )
        }
    }

    @Test
    fun theLoaderDoesNotCloseTheReadersItWasGiven() {
        val reader = StringReader(TinyTokenizerJson.json())
        E5TokenizerLoader.fromReaders(
            reader,
            StringReader(TinyTokenizerJson.tokenizerConfig()),
            StringReader(TinyTokenizerJson.config())
        )
        assertEquals(-1, reader.read())
    }
}
