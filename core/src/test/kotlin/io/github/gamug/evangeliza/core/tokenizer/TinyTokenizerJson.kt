package io.github.gamug.evangeliza.core.tokenizer

import java.io.StringReader

/** A tiny but complete tokenizer.json, with the sections of the real one, for the tokenizer tests. */
internal object TinyTokenizerJson {
    private const val SPACE_MARK = "\u2581"
    const val MAX_LENGTH = 8
    const val MASK_ID = 10

    val pieces =
        listOf(
            "<s>" to 0.0,
            "<pad>" to 0.0,
            "</s>" to 0.0,
            "<unk>" to 0.0,
            SPACE_MARK to -3.0,
            SPACE_MARK + "a" to -2.0,
            "b" to -2.0,
            SPACE_MARK + "b" to -2.5,
            "c" to -2.0,
            SPACE_MARK + "fi" to -2.0,
            "<mask>" to 0.0
        )

    private val charsMap =
        DoubleArrayBuilder.charsMapBase64(linkedMapOf("\u00A0" to " ", "\uFB01" to "fi"))

    private fun added(id: Int, content: String, lstrip: Boolean = false) =
        """{"id":$id,"content":"$content","single_word":false,"lstrip":$lstrip,""" +
            """"rstrip":false,"normalized":false,"special":true}"""

    private fun addedTokens() = listOf(
        added(0, "<s>"),
        added(1, "<pad>"),
        added(2, "</s>"),
        added(3, "<unk>"),
        added(MASK_ID, "<mask>", true)
    ).joinToString(",", "[", "]")

    private fun normalizer() = """{"type":"Sequence","normalizers":[""" +
        """{"type":"Precompiled","precompiled_charsmap":"$charsMap"},""" +
        """{"type":"Replace","pattern":{"Regex":" {2,}"},"content":" "}]}"""

    private fun baseNormalizer() = """{"type":"Precompiled","precompiled_charsmap":"$charsMap"}"""

    private fun basePreTokenizer() = """{"type":"Sequence","pretokenizers":[""" +
        """{"type":"WhitespaceSplit"},""" +
        """{"type":"Metaspace","replacement":"$SPACE_MARK","add_prefix_space":true}]}"""

    private fun preTokenizer() = """{"type":"Metaspace","replacement":"$SPACE_MARK",""" +
        """"add_prefix_space":true,"prepend_scheme":"always"}"""

    private fun special(token: String, id: Int) =
        """"$token":{"id":"$token","ids":[$id],"tokens":["$token"]}"""

    private fun postProcessor() = """{"type":"TemplateProcessing","single":[""" +
        """{"SpecialToken":{"id":"<s>","type_id":0}},""" +
        """{"Sequence":{"id":"A","type_id":0}},""" +
        """{"SpecialToken":{"id":"</s>","type_id":0}}],""" +
        """"pair":[{"Sequence":{"id":"A","type_id":0}}],""" +
        """"special_tokens":{${special("<s>", 0)},${special("</s>", 2)}}}"""

    fun vocabJson(entries: List<Pair<String, Double>> = pieces): String =
        entries.joinToString(",", "[", "]") { """["${it.first}",${it.second}]""" }

    private fun model() =
        """{"type":"Unigram","unk_id":3,"vocab":${vocabJson()},"byte_fallback":false}"""

    val sections: Map<String, String> =
        linkedMapOf(
            "version" to "\"1.0\"",
            "truncation" to "null",
            "padding" to "null",
            "added_tokens" to addedTokens(),
            "normalizer" to normalizer(),
            "pre_tokenizer" to preTokenizer(),
            "post_processor" to postProcessor(),
            "decoder" to """{"type":"Metaspace","replacement":"$SPACE_MARK"}""",
            "model" to model()
        )

    /** The document; [overrides] replace whole sections, and a null value drops the section. */
    fun json(overrides: Map<String, String?> = emptyMap(), extraMembers: String = ""): String {
        val merged = LinkedHashMap<String, String?>(sections)
        merged.putAll(overrides)
        val members = merged.filterValues { it != null }.map { (key, value) -> "\"$key\":$value" }
        return members.plus(extraMembers).filter { it.isNotEmpty() }.joinToString(",", "{", "}")
    }

    /** The document in the base layout (adr-020); [overrides] work as in [json]. */
    fun baseJson(overrides: Map<String, String?> = emptyMap()): String = json(
        mapOf(
            "normalizer" to baseNormalizer(),
            "pre_tokenizer" to basePreTokenizer()
        ) + overrides
    )

    fun tokenizerConfig(maxLength: String = MAX_LENGTH.toString()) =
        """{"model_max_length":$maxLength}"""

    fun config(limit: String = MAX_LENGTH.toString()) = """{"max_position_embeddings":$limit}"""

    fun load(
        json: String = json(),
        tokenizerConfig: String = tokenizerConfig(),
        config: String = config()
    ): E5Tokenizer = E5TokenizerLoader.fromReaders(
        StringReader(json),
        StringReader(tokenizerConfig),
        StringReader(config)
    )
}
