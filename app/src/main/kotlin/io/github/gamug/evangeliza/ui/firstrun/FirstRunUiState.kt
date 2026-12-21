package io.github.gamug.evangeliza.ui.firstrun

/** What the first launch shows: nothing yet, the app itself, or one of the S-01 states. */
sealed interface FirstRunUiState {
    data object Checking : FirstRunUiState

    data object NotNeeded : FirstRunUiState

    /** The states that S-01 draws. */
    sealed interface Screen : FirstRunUiState

    data class Copying(val percent: Int) : Screen

    data class Preparing(val percent: Int) : Screen

    /** [reason] is null when S-01 shows no reason line. */
    data class Failed(val reason: FirstRunFailure?) : Screen

    data object Done : Screen
}

/** The failure reasons that S-01 names. */
enum class FirstRunFailure {
    NoSpace,
    Damaged
}
