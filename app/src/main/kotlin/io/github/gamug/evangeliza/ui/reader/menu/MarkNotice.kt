package io.github.gamug.evangeliza.ui.reader.menu

import android.content.Context
import android.view.accessibility.AccessibilityManager
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarData
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SnackbarVisuals
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import io.github.gamug.evangeliza.R
import io.github.gamug.evangeliza.ui.theme.EvangelizaTheme

private val NOTICE_RADIUS = Dp(value = 12f)
private val ICON_SIZE = Dp(value = 20f)
private val ICON_GAP = Dp(value = 8f)

/** What to tell the reader after a write ended. */
internal enum class Notice { NONE, SAVED_ONE, SAVED_MANY, NOTE_SAVED, FAILED }

/** A failure notice: an error icon, the [message] and the retry action [actionLabel]. */
internal class MarkNoticeVisuals(
    override val message: String,
    override val actionLabel: String,
    override val duration: SnackbarDuration
) : SnackbarVisuals {
    override val withDismissAction: Boolean get() = duration == SnackbarDuration.Indefinite
}

/** The words of the notices of the menu. */
internal class NoticeTexts(
    val savedOne: String,
    val savedMany: String,
    val noteSaved: String,
    val failed: String,
    val retry: String
)

@Composable
internal fun rememberNoticeTexts(): NoticeTexts {
    val savedOne = stringResource(R.string.marks_saved_one)
    val savedMany = stringResource(R.string.marks_saved_many)
    val noteSaved = stringResource(R.string.note_saved)
    val failed = stringResource(R.string.reading_save_failed)
    val retry = stringResource(R.string.marks_retry)
    return remember(savedOne, savedMany, noteSaved, failed, retry) {
        NoticeTexts(savedOne, savedMany, noteSaved, failed, retry)
    }
}

/** True while a screen reader that explores by touch is on: a failure then waits to be dismissed. */
internal fun Context.talkBackOn(): Boolean =
    getSystemService(AccessibilityManager::class.java)?.isTouchExplorationEnabled == true

/**
 * Shows [notice] in this host. A failure has the retry action, which calls [onRetry]; it does not
 * disappear on its own when [talkBack] is on. Suspends until the notice is gone.
 */
internal suspend fun SnackbarHostState.showNotice(
    notice: Notice,
    texts: NoticeTexts,
    talkBack: Boolean,
    onRetry: () -> Unit
) {
    val message = when (notice) {
        Notice.NONE -> return
        Notice.SAVED_ONE -> texts.savedOne
        Notice.SAVED_MANY -> texts.savedMany
        Notice.NOTE_SAVED -> texts.noteSaved
        Notice.FAILED -> texts.failed
    }
    currentSnackbarData?.dismiss()
    if (notice != Notice.FAILED) {
        showSnackbar(message)
    } else {
        val visuals = MarkNoticeVisuals(message, texts.retry, failureDuration(talkBack))
        if (showSnackbar(visuals) == SnackbarResult.ActionPerformed) onRetry()
    }
}

/** The failure snackbar: inverse colors, 12 dp radius, and announced politely. */
@Composable
internal fun MarkSnackbar(data: SnackbarData) {
    val colors = EvangelizaTheme.colors
    val visuals = data.visuals
    Snackbar(
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        action = {
            visuals.actionLabel?.let { label ->
                TextButton(onClick = data::performAction) {
                    Text(text = label, color = colors.onInverse)
                }
            }
        },
        dismissAction = if (visuals.withDismissAction) {
            {
                IconButton(onClick = data::dismiss) {
                    Icon(
                        painter = painterResource(R.drawable.ic_close),
                        contentDescription = stringResource(R.string.drawer_close),
                        tint = colors.onInverse
                    )
                }
            }
        } else {
            null
        },
        shape = RoundedCornerShape(NOTICE_RADIUS),
        containerColor = colors.inverseSurface,
        contentColor = colors.onInverse
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                painter = painterResource(R.drawable.ic_error),
                contentDescription = null,
                tint = colors.error,
                modifier = Modifier.size(ICON_SIZE)
            )
            Text(text = visuals.message, modifier = Modifier.padding(start = ICON_GAP))
        }
    }
}
