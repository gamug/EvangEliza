package io.github.gamug.evangeliza.ui.settings

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import io.github.gamug.evangeliza.R
import io.github.gamug.evangeliza.ui.theme.EvangelizaTheme

internal const val NT_DIALOG_TAG = "versions_nt_dialog"
internal const val NT_DIALOG_CONFIRM_TAG = "versions_nt_confirm"
internal const val NT_DIALOG_CANCEL_TAG = "versions_nt_cancel"

private val TARGET = Dp(value = 48f)
private val SPACE_SM = Dp(value = 8f)

/**
 * The question before switching to a version that holds only the New Testament. When [moves] is
 * true it also says that the reading place goes to Mateo 1. Dismissing it keeps the version.
 */
@Composable
fun NewTestamentDialog(moves: Boolean, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    val colors = EvangelizaTheme.colors
    val styles = EvangelizaTheme.textStyles
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag(NT_DIALOG_TAG),
        containerColor = colors.surface,
        title = {
            Text(
                text = stringResource(R.string.versions_nt_title),
                style = styles.subtitle,
                color = colors.ink,
                modifier = Modifier.semantics { heading() }
            )
        },
        text = {
            Column {
                Text(
                    text = stringResource(R.string.versions_nt_body),
                    style = styles.body,
                    color = colors.ink
                )
                if (moves) {
                    Text(
                        text = stringResource(R.string.versions_nt_moves),
                        style = styles.body,
                        fontWeight = FontWeight.Bold,
                        color = colors.ink,
                        modifier = Modifier.padding(top = SPACE_SM)
                    )
                }
            }
        },
        dismissButton = {
            DialogButton(R.string.versions_nt_cancel, NT_DIALOG_CANCEL_TAG, false, onDismiss)
        },
        confirmButton = {
            DialogButton(R.string.versions_nt_confirm, NT_DIALOG_CONFIRM_TAG, true, onConfirm)
        }
    )
}

@Composable
private fun DialogButton(@StringRes label: Int, tag: String, bold: Boolean, onClick: () -> Unit) {
    TextButton(
        onClick = onClick,
        modifier = Modifier
            .heightIn(min = TARGET)
            .testTag(tag)
    ) {
        Text(
            text = stringResource(label),
            style = EvangelizaTheme.textStyles.body,
            fontWeight = if (bold) FontWeight.Bold else null,
            color = EvangelizaTheme.colors.accent
        )
    }
}
