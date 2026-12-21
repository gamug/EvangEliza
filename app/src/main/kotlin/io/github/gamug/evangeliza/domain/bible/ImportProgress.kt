package io.github.gamug.evangeliza.domain.bible

import io.github.gamug.evangeliza.domain.ErrorCode

/** Domain layer: the progress of one import run. Percentages are for the whole run and never go back. */
sealed interface ImportProgress {
    /** Step 1: storing the verses. */
    data class Copying(val percent: Int) : ImportProgress

    /** Step 2: preparing the stored data. */
    data class Preparing(val percent: Int) : ImportProgress

    /** The run ended well. All three lists hold version codes. */
    data class Done(
        val imported: List<String>,
        val skipped: List<String>,
        val unavailable: List<String>
    ) : ImportProgress

    /** The run stopped at the first failure; [versionCode] is null when no single version was the cause. */
    data class Failed(val code: ErrorCode, val versionCode: String? = null) : ImportProgress
}
