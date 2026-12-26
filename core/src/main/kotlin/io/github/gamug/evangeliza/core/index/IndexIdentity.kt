package io.github.gamug.evangeliza.core.index

import io.github.gamug.evangeliza.core.tokenizer.PASSAGE_PREFIX
import io.github.gamug.evangeliza.core.tokenizer.QUERY_PREFIX

/** What produced the vectors: the model, and how the text was prepared (adr-019, preprocessing version 1). */
data class IndexIdentity(
    val modelId: String,
    /** Lower-case hex SHA-256 of the model file. */
    val modelSha256: String,
    val preprocessingVersion: Int,
    val normalizationVersion: Int,
    val passagePrefix: String,
    val queryPrefix: String
)

/** What a reader demands of an index before it uses it. */
data class IndexExpectation(
    val identity: IndexIdentity,
    val dimension: Int,
    val bibleVersion: String
)

/** The identity pinned by adr-020 and adr-019. */
object PinnedIndexIdentity {
    const val MODEL_ID = "Xenova/multilingual-e5-base@1ec9243030a27d1a115d5c340572074c125b58b2"
    const val MODEL_SHA256 = "df7a9a29309e3ad491e1783adf8baee710262cc06079c7cbab63c630277fac94"
    const val DIMENSION = 768

    val V1: IndexIdentity =
        IndexIdentity(
            modelId = MODEL_ID,
            modelSha256 = MODEL_SHA256,
            preprocessingVersion = 1,
            normalizationVersion = 0,
            passagePrefix = PASSAGE_PREFIX,
            queryPrefix = QUERY_PREFIX
        )
}
