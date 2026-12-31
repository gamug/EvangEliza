package io.github.gamug.evangeliza.ui.charlar

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import io.github.gamug.evangeliza.R
import io.github.gamug.evangeliza.domain.ErrorCode

/** A button of the banner of a failed answer; [icon] is null for a text button. */
internal enum class FailureAction(
    @StringRes val label: Int,
    @DrawableRes val icon: Int?,
    val tag: String
) {
    RETRY(R.string.charlar_retry, R.drawable.ic_retry, CharlarTags.FAILURE_RETRY),
    SEARCH_OFFLINE(R.string.charlar_search_offline, null, CharlarTags.FAILURE_SEARCH_OFFLINE),
    AI_SETTINGS(
        R.string.charlar_open_ai_settings,
        R.drawable.ic_key,
        CharlarTags.FAILURE_AI_SETTINGS
    )
}

/**
 * What the Reader is told when an AI question fails (FR-021): the reason, a line of advice and the buttons.
 * The first action is the filled button; the others are text buttons without an icon.
 */
internal enum class AnswerFailure(
    @StringRes val reason: Int,
    @StringRes val body: Int,
    val actions: List<FailureAction>
) {
    NO_CONNECTION(
        R.string.charlar_failure_reason_network,
        R.string.charlar_failure_body_network,
        listOf(FailureAction.RETRY, FailureAction.SEARCH_OFFLINE)
    ),
    TIMED_OUT(
        R.string.charlar_failure_reason_timeout,
        R.string.charlar_failure_body_timeout,
        listOf(FailureAction.RETRY)
    ),
    KEY_REJECTED(
        R.string.charlar_failure_reason_auth,
        R.string.charlar_failure_body_auth,
        listOf(FailureAction.AI_SETTINGS, FailureAction.RETRY)
    ),
    USAGE_LIMIT(
        R.string.charlar_failure_reason_rate_limit,
        R.string.charlar_failure_body_rate_limit,
        listOf(FailureAction.RETRY)
    ),
    PROVIDER_ERROR(
        R.string.charlar_failure_reason_server,
        R.string.charlar_failure_body_server,
        listOf(FailureAction.RETRY)
    ),
    UNEXPECTED(
        R.string.charlar_failure_reason_unexpected,
        R.string.charlar_failure_body_unexpected,
        listOf(FailureAction.RETRY)
    )
}

/** The failure the Reader sees for an error code; a missing or unreadable key is an [ErrorCode.AUTHENTICATION]. */
internal fun ErrorCode.toAnswerFailure(): AnswerFailure = when (this) {
    ErrorCode.NETWORK -> AnswerFailure.NO_CONNECTION

    ErrorCode.TIMEOUT -> AnswerFailure.TIMED_OUT

    ErrorCode.AUTHENTICATION -> AnswerFailure.KEY_REJECTED

    ErrorCode.RATE_LIMIT -> AnswerFailure.USAGE_LIMIT

    ErrorCode.SERVER -> AnswerFailure.PROVIDER_ERROR

    ErrorCode.UNKNOWN,
    ErrorCode.VALIDATION,
    ErrorCode.STORAGE,
    ErrorCode.STORAGE_FULL,
    ErrorCode.DATA_DAMAGED -> AnswerFailure.UNEXPECTED
}
