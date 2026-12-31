package io.github.gamug.evangeliza.ui.charlar

import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import io.github.gamug.evangeliza.R
import io.github.gamug.evangeliza.ui.reader.CopiedNotice
import io.github.gamug.evangeliza.ui.reader.menu.MarkNoticeVisuals
import io.github.gamug.evangeliza.ui.reader.menu.failureDuration
import io.github.gamug.evangeliza.ui.reader.menu.talkBackOn

/**
 * The notice of a failure with Reintentar, the snackbar of the reader: it stays 10 seconds, or until it is closed when
 * TalkBack is on. A new [key] shows [message] again and a null one shows nothing. A tap on Reintentar calls [onRetry];
 * any other end calls [onDismiss]. A notice that leaves the screen while it shows calls neither.
 */
@Composable
internal fun FailureNotice(
    key: Any?,
    message: String,
    onRetry: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val host = remember { SnackbarHostState() }
    val retry = stringResource(R.string.charlar_retry)
    val talkBack = LocalContext.current.talkBackOn()
    val retried by rememberUpdatedState(onRetry)
    val dismissed by rememberUpdatedState(onDismiss)
    LaunchedEffect(key) {
        if (key != null) {
            host.currentSnackbarData?.dismiss()
            val visuals = MarkNoticeVisuals(message, retry, failureDuration(talkBack))
            when (host.showSnackbar(visuals)) {
                SnackbarResult.ActionPerformed -> retried()
                SnackbarResult.Dismissed -> dismissed()
            }
        }
    }
    CopiedNotice(host, modifier)
}
