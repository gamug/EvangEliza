package io.github.gamug.evangeliza.ui.charlar

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import io.github.gamug.evangeliza.R

/**
 * The banner of an AI question that failed (FR-021): the title, the reason of [failure], its advice and its
 * buttons. A button that asks again is dimmed while another question runs ([enabled] is false); the way to the
 * AI settings never is.
 */
@Composable
internal fun FailureBanner(
    blockId: Int,
    failure: AnswerFailure,
    actions: CharlarActions,
    enabled: Boolean,
    modifier: Modifier = Modifier
) {
    ErrorBanner(
        text = BannerText(R.string.charlar_failure_title, failure.body, failure.reason),
        tag = CharlarTags.FAILURE,
        modifier = modifier
    ) {
        failure.actions.forEachIndexed { index, action ->
            val tap = when (action) {
                FailureAction.RETRY -> ({ actions.banner.onRetry(blockId) })
                FailureAction.SEARCH_OFFLINE -> ({ actions.banner.onUseBuscar(blockId) })
                FailureAction.AI_SETTINGS -> actions.settings.onOpenAi
            }
            val active = enabled || action == FailureAction.AI_SETTINGS
            if (index == 0) {
                BannerPrimaryButton(action.label, action.icon, action.tag, active, tap)
            } else {
                BannerButton(action.label, action.tag, active, bold = true, onClick = tap)
            }
        }
    }
}
