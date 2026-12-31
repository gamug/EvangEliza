package io.github.gamug.evangeliza.ui.charlar

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import io.github.gamug.evangeliza.R

/**
 * The notice over the text field when a reply could not be saved (answer 73): "No se pudo guardar" with Reintentar,
 * or "No se pudo abrir el chat" when a saved chat could not be opened (answer 71), the snackbar of the reader. It
 * stays 10 seconds, or until it is closed when TalkBack is on. A new [failure] shows it again; a tap on Reintentar
 * calls [NoticeActions.onRetryFailure] and any other end calls [NoticeActions.onDismissFailure]. The notice itself is
 * [FailureNotice].
 */
@Composable
internal fun ChatFailureNotice(
    failure: ChatFailure?,
    actions: NoticeActions,
    modifier: Modifier = Modifier
) {
    val openFailed = failure is ChatFailure.Open
    val message = stringResource(
        if (openFailed) R.string.charlar_open_failed else R.string.charlar_save_failed
    )
    FailureNotice(failure, message, actions.onRetryFailure, actions.onDismissFailure, modifier)
}
