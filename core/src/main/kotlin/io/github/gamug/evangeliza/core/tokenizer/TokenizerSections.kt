package io.github.gamug.evangeliza.core.tokenizer

private const val SUPPORTED_VERSION = "1.0"
private const val SPACE_RUN_PATTERN = " {2,}"
private const val BOS_TOKEN = "<s>"
private const val EOS_TOKEN = "</s>"
private val ADDED_TOKEN_KEYS =
    setOf("id", "content", "single_word", "lstrip", "rstrip", "normalized", "special")
private val PRE_TOKENIZER_KEYS =
    setOf("type", "replacement", "add_prefix_space", "prepend_scheme", "split")
private val POST_PROCESSOR_KEYS = setOf("type", "single", "pair", "special_tokens")
private val ZERO = JsonNumber("0")

internal fun checkVersion(version: Any?) = requireEqual("version", version, SUPPORTED_VERSION)

/** Reads `added_tokens`: only special, non-normalized, whole-word-free tokens are supported. */
internal fun readAddedTokens(value: Any?): List<AddedToken> =
    value.requireList("added_tokens").mapIndexed { index, item ->
        val path = "added_tokens[$index]"
        val token = item.requireObject(path)
        token.requireKeys(path, ADDED_TOKEN_KEYS)
        requireEqual("$path.special", token.member(path, "special"), true)
        requireEqual("$path.normalized", token.member(path, "normalized"), false)
        requireEqual("$path.single_word", token.member(path, "single_word"), false)
        requireEqual("$path.rstrip", token.member(path, "rstrip"), false)
        val lstrip =
            token.member(path, "lstrip") as? Boolean
                ?: unsupported("$path.lstrip", token["lstrip"], "a boolean")
        val content =
            token.member(path, "content") as? String
                ?: unsupported("$path.content", token["content"], "a string")
        AddedToken(content, token.member(path, "id").requireInt("$path.id"), lstrip)
    }

/** Checks the normalizer is exactly Precompiled then Replace(" {2,}" -> " ") and returns the charsmap text. */
internal fun readCharsMapText(value: Any?): String {
    val normalizer = value.requireObject("normalizer")
    requireEqual("normalizer.type", normalizer.member("normalizer", "type"), "Sequence")
    normalizer.requireKeys("normalizer", setOf("type", "normalizers"))
    val steps = normalizer.member("normalizer", "normalizers").requireList("normalizer.normalizers")
    requireEqual("normalizer.normalizers.size", steps.size, 2)
    val precompiled = steps[0].requireObject("normalizer.normalizers[0]")
    precompiled.requireKeys("normalizer.normalizers[0]", setOf("type", "precompiled_charsmap"))
    requireEqual(
        "normalizer.normalizers[0].type",
        precompiled.member("normalizer.normalizers[0]", "type"),
        "Precompiled"
    )
    val replace = mapOf(
        "type" to "Replace",
        "pattern" to mapOf("Regex" to SPACE_RUN_PATTERN),
        "content" to " "
    )
    requireEqual("normalizer.normalizers[1]", steps[1], replace)
    val charsMap = precompiled.member("normalizer.normalizers[0]", "precompiled_charsmap")
    return charsMap as? String
        ?: unsupported("normalizer.normalizers[0].precompiled_charsmap", charsMap, "a string")
}

/** Checks that the pre-tokenizer is Metaspace with the replacement U+2581 and the prepend scheme "always". */
internal fun checkPreTokenizer(value: Any?) {
    val tokenizer = value.requireObject("pre_tokenizer")
    tokenizer.requireKeys("pre_tokenizer", PRE_TOKENIZER_KEYS)
    requireEqual("pre_tokenizer.type", tokenizer.member("pre_tokenizer", "type"), "Metaspace")
    requireEqual(
        "pre_tokenizer.replacement",
        tokenizer.member("pre_tokenizer", "replacement"),
        MetaspacePreTokenizer.REPLACEMENT.toString()
    )
    requireEqual(
        "pre_tokenizer.prepend_scheme",
        tokenizer.member("pre_tokenizer", "prepend_scheme"),
        "always"
    )
    if (tokenizer.containsKey(
            "split"
        )
    ) {
        requireEqual("pre_tokenizer.split", tokenizer["split"], true)
    }
}

/** Checks the single template is `<s> A </s>` and returns the ids of `<s>` and `</s>`. */
internal fun readTemplateIds(value: Any?): Pair<Int, Int> {
    val processor = value.requireObject("post_processor")
    processor.requireKeys("post_processor", POST_PROCESSOR_KEYS)
    requireEqual(
        "post_processor.type",
        processor.member("post_processor", "type"),
        "TemplateProcessing"
    )
    val expected =
        listOf(
            mapOf("SpecialToken" to mapOf("id" to BOS_TOKEN, "type_id" to ZERO)),
            mapOf("Sequence" to mapOf("id" to "A", "type_id" to ZERO)),
            mapOf("SpecialToken" to mapOf("id" to EOS_TOKEN, "type_id" to ZERO))
        )
    requireEqual("post_processor.single", processor.member("post_processor", "single"), expected)
    val special = processor.member(
        "post_processor",
        "special_tokens"
    ).requireObject("post_processor.special_tokens")
    special.requireKeys("post_processor.special_tokens", setOf(BOS_TOKEN, EOS_TOKEN))
    return Pair(readSpecialId(special, BOS_TOKEN), readSpecialId(special, EOS_TOKEN))
}

private fun readSpecialId(special: Map<*, *>, token: String): Int {
    val path = "post_processor.special_tokens.$token"
    val entry = special.member("post_processor.special_tokens", token).requireObject(path)
    entry.requireKeys(path, setOf("id", "ids", "tokens"))
    requireEqual("$path.id", entry.member(path, "id"), token)
    requireEqual("$path.tokens", entry.member(path, "tokens"), listOf(token))
    val ids = entry.member(path, "ids").requireList("$path.ids")
    requireEqual("$path.ids.size", ids.size, 1)
    return ids[0].requireInt("$path.ids[0]")
}
