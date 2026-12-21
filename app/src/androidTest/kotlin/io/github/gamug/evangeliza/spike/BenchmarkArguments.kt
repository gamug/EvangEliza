package io.github.gamug.evangeliza.spike

import android.os.Bundle

/** Instrumentation arguments of the RSK-001 benchmark; see docs/ENVIRONMENT.md, "Search latency benchmark". */
class BenchmarkArguments(bundle: Bundle) {
    val enabled: Boolean = bundle.getString("rsk001") == "true"
    val model: ModelProfile = ModelProfile.parse(bundle.getString("model") ?: "small")
    val modelDir: String = bundle.getString("modelDir") ?: model.defaultDir
    val tokenizerDir: String =
        bundle.getString("tokenizerDir")
            ?: if (model == ModelProfile.SMALL) modelDir else ModelProfile.SMALL.defaultDir
    val rounds: Int = bundle.getString("rounds")?.toInt() ?: DEFAULT_ROUNDS
    val ballastTargetAvailMb: Long = bundle.getString("ballastTargetAvailMb")?.toLong() ?: 0L
    val ballastMaxMb: Long = bundle.getString("ballastMaxMb")?.toLong() ?: DEFAULT_BALLAST_MAX_MB
    val ortThreads: Int = bundle.getString("ortThreads")?.toInt() ?: 0
    val seed: Long = bundle.getString("seed")?.toLong() ?: DEFAULT_SEED
    val runLabel: String = bundle.getString("runLabel") ?: "run"
    val sustained: Int = bundle.getString("sustained")?.toInt() ?: 0
    val sustainedWindow: Int = bundle.getString("sustainedWindow")?.toInt() ?: DEFAULT_WINDOW
    val sustainedRerank: Int = bundle.getString("sustainedRerank")?.toInt() ?: 0

    init {
        require(rounds >= 1) { "rounds must be at least 1" }
        require(sustainedWindow >= 1) { "sustainedWindow must be at least 1" }
        require(sustained == 0 || sustained >= 2 * sustainedWindow) {
            "sustained must be 0 or at least twice sustainedWindow"
        }
        require(sustainedRerank >= 0) { "sustainedRerank must not be negative" }
        require(sustainedRerank == 0 || sustained > 0) {
            "sustainedRerank needs sustained to be above 0"
        }
    }

    private companion object {
        const val DEFAULT_ROUNDS = 5
        const val DEFAULT_WINDOW = 50
        const val DEFAULT_BALLAST_MAX_MB = 3072L
        const val DEFAULT_SEED = 20261218L
    }
}
