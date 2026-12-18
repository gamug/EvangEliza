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

/** The identity pinned by adr-012 and adr-019. */
object PinnedIndexIdentity {
    const val MODEL_ID =
        "hotchpotch/vespa-onnx-intfloat-multilingual-e5-small@fae64dd042f95db0eaafb81a7ee69b23357a9095"
    const val MODEL_SHA256 = "4a9854ba406d98231645c4b8df1525f6e21f03a2e13d56ffaea6d9e44b5e3d38"
    const val DIMENSION = 384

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
