package io.github.gamug.evangeliza.domain.charlar

import io.github.gamug.evangeliza.domain.DomainException
import io.github.gamug.evangeliza.domain.ErrorCode
import io.github.gamug.evangeliza.domain.Secret
import io.github.gamug.evangeliza.domain.provider.AiProvider
import io.github.gamug.evangeliza.domain.provider.AiProviderFactory
import io.github.gamug.evangeliza.domain.provider.ChatAnswer
import io.github.gamug.evangeliza.domain.provider.ChatRequest
import io.github.gamug.evangeliza.domain.provider.ProviderKeys
import io.github.gamug.evangeliza.domain.provider.ProviderSelection
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext

/**
 * Domain layer (FR-023, FR-024): the provider and key the Reader chose, for one run at a time.
 * [forRun] reads nothing. The first request of the run reads both, and the run keeps them; a new
 * run reads them again, so a retry sees a changed key. No key leaves this class except to the
 * provider.
 *
 * A missing or unreadable key is AUTHENTICATION. Any other failure of these reads is STORAGE, so a
 * slow database is never shown as a provider timeout. In both cases nothing is sent.
 */
class SelectedProvider(
    private val selection: ProviderSelection,
    private val keys: ProviderKeys,
    private val providers: AiProviderFactory,
    private val io: CoroutineDispatcher
) {
    fun forRun(): AskProvider = Run()

    private class Target(val provider: AiProvider, val key: Secret)

    private inner class Run : AskProvider {
        private var target: Target? = null

        override suspend fun invoke(request: ChatRequest): ChatAnswer = withContext(io) {
            val chosen = target ?: resolve().also { target = it }
            chosen.provider.ask(request, chosen.key)
        }
    }

    private suspend fun resolve(): Target = try {
        val preset = selection.current()
        val key = keys.resolve(preset)
        Target(providers.create(preset), key)
    } catch (e: DomainException) {
        if (e.code == ErrorCode.AUTHENTICATION) throw e
        throw DomainException(ErrorCode.STORAGE, "The provider settings could not be read", e)
    }
}
