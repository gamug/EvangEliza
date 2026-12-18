package io.github.gamug.evangeliza.spike

import android.os.Bundle

/** Instrumentation arguments of the RSK-001 benchmark; see docs/ENVIRONMENT.md, "Search latency benchmark". */
class BenchmarkArguments(bundle: Bundle) {
    val enabled: Boolean = bundle.getString("rsk001") == "true"
    val modelDir: String = bundle.getString("modelDir") ?: DEFAULT_MODEL_DIR
    val rounds: Int = bundle.getString("rounds")?.toInt() ?: DEFAULT_ROUNDS
    val ballastTargetAvailMb: Long = bundle.getString("ballastTargetAvailMb")?.toLong() ?: 0L
    val ballastMaxMb: Long = bundle.getString("ballastMaxMb")?.toLong() ?: DEFAULT_BALLAST_MAX_MB
    val ortThreads: Int = bundle.getString("ortThreads")?.toInt() ?: 0
    val seed: Long = bundle.getString("seed")?.toLong() ?: DEFAULT_SEED
    val runLabel: String = bundle.getString("runLabel") ?: "run"

    init {
        require(rounds >= 1) { "rounds must be at least 1" }
    }

    private companion object {
        const val DEFAULT_MODEL_DIR = "/data/local/tmp/evangeliza-models"
        const val DEFAULT_ROUNDS = 5
        const val DEFAULT_BALLAST_MAX_MB = 3072L
        const val DEFAULT_SEED = 20261218L
    }
}
