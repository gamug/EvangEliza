package io.github.gamug.evangeliza.ui.settings

import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarVisuals

/** What a settings notice shows; an [error] notice also shows the error icon. */
class NoticeVisuals(
    override val message: String,
    override val actionLabel: String?,
    val error: Boolean,
    override val duration: SnackbarDuration
) : SnackbarVisuals {
    override val withDismissAction: Boolean = false
}
