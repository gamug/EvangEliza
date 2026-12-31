package io.github.gamug.evangeliza.ui.charlar

import io.github.gamug.evangeliza.R
import io.github.gamug.evangeliza.domain.ErrorCode
import org.junit.Assert.assertEquals
import org.junit.Test

class AnswerFailureTest {
    private fun actionsOf(code: ErrorCode) = code.toAnswerFailure().actions

    private val retryOnly = listOf(FailureAction.RETRY)

    @Test
    fun networkIsNoConnectionWithTheWayOutThroughBuscar() {
        val failure = ErrorCode.NETWORK.toAnswerFailure()

        assertEquals(AnswerFailure.NO_CONNECTION, failure)
        assertEquals(R.string.charlar_failure_reason_network, failure.reason)
        assertEquals(R.string.charlar_failure_body_network, failure.body)
        assertEquals(listOf(FailureAction.RETRY, FailureAction.SEARCH_OFFLINE), failure.actions)
    }

    @Test
    fun timeoutIsTimedOut() {
        val failure = ErrorCode.TIMEOUT.toAnswerFailure()

        assertEquals(AnswerFailure.TIMED_OUT, failure)
        assertEquals(R.string.charlar_failure_reason_timeout, failure.reason)
        assertEquals(R.string.charlar_failure_body_timeout, failure.body)
        assertEquals(retryOnly, failure.actions)
    }

    @Test
    fun authenticationIsAKeyRejectedWithTheSettingsFirst() {
        val failure = ErrorCode.AUTHENTICATION.toAnswerFailure()

        assertEquals(AnswerFailure.KEY_REJECTED, failure)
        assertEquals(R.string.charlar_failure_reason_auth, failure.reason)
        assertEquals(R.string.charlar_failure_body_auth, failure.body)
        assertEquals(listOf(FailureAction.AI_SETTINGS, FailureAction.RETRY), failure.actions)
    }

    @Test
    fun rateLimitIsUsageLimit() {
        val failure = ErrorCode.RATE_LIMIT.toAnswerFailure()

        assertEquals(AnswerFailure.USAGE_LIMIT, failure)
        assertEquals(R.string.charlar_failure_reason_rate_limit, failure.reason)
        assertEquals(R.string.charlar_failure_body_rate_limit, failure.body)
        assertEquals(retryOnly, failure.actions)
    }

    @Test
    fun serverIsProviderError() {
        val failure = ErrorCode.SERVER.toAnswerFailure()

        assertEquals(AnswerFailure.PROVIDER_ERROR, failure)
        assertEquals(R.string.charlar_failure_reason_server, failure.reason)
        assertEquals(R.string.charlar_failure_body_server, failure.body)
        assertEquals(retryOnly, failure.actions)
    }

    private fun assertUnexpected(code: ErrorCode) {
        val failure = code.toAnswerFailure()

        assertEquals(code.name, AnswerFailure.UNEXPECTED, failure)
        assertEquals(R.string.charlar_failure_reason_unexpected, failure.reason)
        assertEquals(R.string.charlar_failure_body_unexpected, failure.body)
        assertEquals(retryOnly, failure.actions)
    }

    @Test
    fun unknownIsUnexpected() = assertUnexpected(ErrorCode.UNKNOWN)

    @Test
    fun validationIsUnexpected() = assertUnexpected(ErrorCode.VALIDATION)

    @Test
    fun storageIsUnexpected() = assertUnexpected(ErrorCode.STORAGE)

    @Test
    fun storageFullIsUnexpected() = assertUnexpected(ErrorCode.STORAGE_FULL)

    @Test
    fun dataDamagedIsUnexpected() = assertUnexpected(ErrorCode.DATA_DAMAGED)

    @Test
    fun everyCodeHasAFailure() {
        assertEquals(10, ErrorCode.entries.size)
        ErrorCode.entries.forEach { code -> code.toAnswerFailure() }
    }

    @Test
    fun everyFailureCanBeRetried() {
        ErrorCode.entries.forEach { code ->
            assertEquals(code.name, true, FailureAction.RETRY in actionsOf(code))
        }
    }

    @Test
    fun onlyNoConnectionOffersBuscarSinConexion() {
        val offering = ErrorCode.entries.filter { FailureAction.SEARCH_OFFLINE in actionsOf(it) }

        assertEquals(listOf(ErrorCode.NETWORK), offering)
    }

    @Test
    fun onlyARejectedKeyOpensTheAiSettings() {
        val opening = ErrorCode.entries.filter { FailureAction.AI_SETTINGS in actionsOf(it) }

        assertEquals(listOf(ErrorCode.AUTHENTICATION), opening)
    }
}
