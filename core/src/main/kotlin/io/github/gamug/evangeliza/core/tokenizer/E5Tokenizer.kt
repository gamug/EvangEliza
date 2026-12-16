package io.github.gamug.evangeliza.core.tokenizer

/** Special tokens add this many ids to every encoded text: one at the start and one at the end. */
private const val SPECIAL_TOKEN_COUNT = 2

/**
 * The tokenizer of the pinned multilingual-e5-small export, in pure Kotlin: it gives the same token
 * ids as the Python `tokenizers` oracle (adr-005, adr-014). Build it with [E5TokenizerLoader].
 *
 * The text is encoded as given, so the caller adds "query: " or "passage: " first (see `E5Input.kt`).
 * An instance does not change after construction, so many threads can call [encode] at once.
 */
class E5Tokenizer internal constructor(val maxLength: Int, definition: TokenizerDefinition) {
    /** The id of the token that starts every encoded text. */
    val bosId: Int = definition.bosId

    /** The id of the token that ends every encoded text. */
    val eosId: Int = definition.eosId

    /** The number of pieces in the vocabulary. */
    val vocabSize: Int = definition.vocabulary.pieces.size

    private val splitter = AddedTokenSplitter(definition.addedTokens)
    private val normalizer = Normalizer(definition.charsMap)
    private val model = UnigramModel(definition.vocabulary)

    /** Returns the ids of [text] with the start and end tokens, cut to [maxLength] ids on the right. */
    fun encode(text: String): IntArray {
        val ids = ArrayList<Int>()
        for (segment in splitter.split(text)) addSegment(segment, ids)
        val kept = minOf(ids.size, maxLength - SPECIAL_TOKEN_COUNT)
        val result = IntArray(kept + SPECIAL_TOKEN_COUNT)
        result[0] = bosId
        for (index in 0 until kept) result[index + 1] = ids[index]
        result[kept + 1] = eosId
        return result
    }

    private fun addSegment(segment: Segment, ids: MutableList<Int>) {
        if (segment.isSpecial) {
            ids.add(segment.specialId)
            return
        }
        for (piece in MetaspacePreTokenizer.split(normalizer.normalize(segment.text))) {
            for (id in model.encode(piece)) ids.add(id)
        }
    }
}
