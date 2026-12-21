package io.github.gamug.evangeliza.spike

import android.os.Bundle

/** Arguments of the rerank benchmark; see docs/ENVIRONMENT.md, "Rerank benchmark". */
class RerankArguments(bundle: Bundle) {
    val enabled: Boolean = bundle.getString("rerank") == "true"
    val rerankDir: String = bundle.getString("rerankDir") ?: DEFAULT_DIR
    val candidates: List<Int> =
        (bundle.getString("candidates") ?: DEFAULT_CANDIDATES).split(',').map { it.trim().toInt() }
    val rerankBatch: Int = bundle.getString("rerankBatch")?.toInt() ?: 0
    val rerankMaxLength: Int = bundle.getString("rerankMaxLength")?.toInt() ?: DEFAULT_MAX_LENGTH
    val passageStride: Int = bundle.getString("passageStride")?.toInt() ?: 1
    val alsoLoadEmbedder: Boolean = bundle.getString("alsoLoadEmbedder") == "true"

    init {
        require(candidates.isNotEmpty() && candidates.all { it >= 1 }) {
            "candidates must be a list of numbers, each at least 1"
        }
        require(rerankBatch >= 0) { "rerankBatch must not be negative" }
        require(rerankMaxLength >= MIN_MAX_LENGTH) {
            "rerankMaxLength must be at least $MIN_MAX_LENGTH"
        }
        require(passageStride >= 1) { "passageStride must be at least 1" }
    }

    companion object {
        const val MODEL_FILE = "model_quint8_avx2.onnx"
        const val MODEL_BYTES = 118_620_016L
        private const val DEFAULT_DIR = "/data/local/tmp/evangeliza-rerank"
        private const val DEFAULT_CANDIDATES = "20,50"
        private const val DEFAULT_MAX_LENGTH = 256
        private const val MIN_MAX_LENGTH = 6
    }
}
