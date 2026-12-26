package io.github.gamug.evangeliza.core.tokenizer

import io.github.gamug.evangeliza.core.json.JsonReader
import io.github.gamug.evangeliza.core.json.endDocument
import io.github.gamug.evangeliza.core.json.skipValue
import java.io.Reader

private val SKIPPED_KEYS = setOf("truncation", "padding", "decoder")
private val TOP_LEVEL_KEYS =
    setOf("version", "added_tokens", "normalizer", "pre_tokenizer", "post_processor", "model")
private val MODEL_KEYS = setOf("type", "unk_id", "byte_fallback")

/** What the Kotlin tokenizer needs from tokenizer.json. */
internal class TokenizerDefinition(
    val addedTokens: List<AddedToken>,
    val charsMap: PrecompiledCharsMap,
    val vocabulary: UnigramVocabulary,
    val bosId: Int,
    val eosId: Int,
    val layout: TokenizerLayout
)

/**
 * Parses a tokenizer.json in a single pass. The small sections become trees and are checked; the
 * vocabulary is streamed. Any feature that is not implemented throws [TokenizerFormatException].
 */
internal fun parseTokenizerDefinition(source: Reader): TokenizerDefinition {
    val reader = JsonReader(source)
    val sections = LinkedHashMap<String, Any?>()
    var vocabulary: UnigramVocabulary? = null
    reader.beginObject()
    while (reader.hasNext()) {
        when (val name = reader.nextName()) {
            in SKIPPED_KEYS -> reader.skipValue()
            "model" -> vocabulary = readModel(reader)
            in TOP_LEVEL_KEYS -> sections[name] = reader.readTree()
            else -> unsupported(name, "present", "absent")
        }
    }
    reader.endObject()
    reader.endDocument()
    return buildDefinition(sections, vocabulary ?: unsupported("model", "missing", "present"))
}

private fun buildDefinition(
    sections: Map<String, Any?>,
    vocabulary: UnigramVocabulary
): TokenizerDefinition {
    val top = sections.requireAll()
    checkVersion(top.getValue("version"))
    val addedTokens = readAddedTokens(top.getValue("added_tokens"))
    for ((index, token) in addedTokens.withIndex()) {
        val piece = vocabulary.pieces.getOrNull(token.id)
        if (piece !=
            token.content
        ) {
            unsupported(
                "added_tokens[$index] (id ${token.id}) vocabulary piece",
                piece,
                describe(token.content)
            )
        }
    }
    val normalizer = readNormalizer(top.getValue("normalizer"))
    val charsMap = PrecompiledCharsMap.fromBase64(normalizer.charsMapText)
    val layout = selectLayout(normalizer, readPreTokenizer(top.getValue("pre_tokenizer")))
    val (bosId, eosId) = readTemplateIds(top.getValue("post_processor"))
    for (id in listOf(bosId, eosId)) {
        if (id !in
            vocabulary.pieces.indices
        ) {
            unsupported("post_processor special token id", id, "an id inside the vocabulary")
        }
    }
    return TokenizerDefinition(addedTokens, charsMap, vocabulary, bosId, eosId, layout)
}

private fun Map<String, Any?>.requireAll(): Map<String, Any?> {
    for (key in TOP_LEVEL_KEYS - "model") {
        if (!containsKey(
                key
            )
        ) {
            unsupported(key, "missing", "present")
        }
    }
    return this
}

private fun readModel(reader: JsonReader): UnigramVocabulary {
    val members = LinkedHashMap<String, Any?>()
    val pieces = ArrayList<String>()
    val scores = ArrayList<Double>()
    reader.beginObject()
    while (reader.hasNext()) {
        when (val name = reader.nextName()) {
            "vocab" -> readVocab(reader, pieces, scores)
            in MODEL_KEYS -> members[name] = reader.readTree()
            else -> unsupported("model.$name", "present", "absent")
        }
    }
    reader.endObject()
    requireEqual("model.type", members.member("model", "type"), "Unigram")
    val unkId = members.member("model", "unk_id").requireInt("model.unk_id")
    if (unkId !in
        pieces.indices
    ) {
        unsupported(
            "model.unk_id",
            unkId,
            "an id inside the vocabulary of ${pieces.size} pieces"
        )
    }
    if (members.containsKey(
            "byte_fallback"
        )
    ) {
        requireEqual("model.byte_fallback", members["byte_fallback"], false)
    }
    return UnigramVocabulary(pieces, scores.toDoubleArray(), unkId)
}

private fun readVocab(
    reader: JsonReader,
    pieces: MutableList<String>,
    scores: MutableList<Double>
) {
    reader.beginArray()
    while (reader.hasNext()) {
        val path = "model.vocab[${pieces.size}]"
        reader.beginArray()
        if (!reader.hasNext()) unsupported(path, "an empty array", "[string, number]")
        val piece = reader.nextString()
        if (!reader.hasNext()) unsupported(path, "an array with one item", "[string, number]")
        val score = reader.nextNumberLiteral().toDouble()
        if (!score.isFinite()) unsupported("$path score", score, "a finite number")
        if (reader.hasNext()) {
            unsupported(
                path,
                "an array with more than two items",
                "[string, number]"
            )
        }
        reader.endArray()
        pieces.add(piece)
        scores.add(score)
    }
    reader.endArray()
}
