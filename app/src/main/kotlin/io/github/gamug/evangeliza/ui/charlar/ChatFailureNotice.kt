package io.github.gamug.evangeliza.ui.charlar

import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import io.github.gamug.evangeliza.R
import io.github.gamug.evangeliza.ui.reader.CopiedNotice
import io.github.gamug.evangeliza.ui.reader.menu.MarkNoticeVisuals
import io.github.gamug.evangeliza.ui.reader.menu.failureDuration
import io.github.gamug.evangeliza.ui.reader.menu.talkBackOn

/**
 * The notice over the text field when a reply could not be saved (answer 73): "No se pudo guardar" with Reintentar,
 * or "No se pudo abrir el chat" when a saved chat could not be opened (answer 71), the snackbar of the reader. It
 * stays 10 seconds, or until it is closed when TalkBack is on. A new [failure] shows it again; a tap on Reintentar
 * calls [NoticeActions.onRetryFailure] and any other end calls [NoticeActions.onDismissFailure].
 */
@Composable
internal fun ChatFailureNotice(
    failure: ChatFailure?,
    actions: NoticeActions,
    modifier: Modifier = Modifier
) {
    val host = remember { SnackbarHostState() }
    val saveFailed = stringResource(R.string.charlar_save_failed)
    val openFailed = stringResource(R.string.charlar_open_failed)
    val message = if (failure is ChatFailure.Open) openFailed else saveFailed
    val retry = stringResource(R.string.charlar_retry)
    val talkBack = LocalContext.current.talkBackOn()
    LaunchedEffect(failure) {
        if (failure != null) {
            host.currentSnackbarData?.dismiss()
            val visuals = MarkNoticeVisuals(message, retry, failureDuration(talkBack))
            when (host.showSnackbar(visuals)) {
                SnackbarResult.ActionPerformed -> actions.onRetryFailure()
                SnackbarResult.Dismissed -> actions.onDismissFailure()
            }
        }
    }
    CopiedNotice(host, modifier)
}
