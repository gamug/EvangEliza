package io.github.gamug.evangeliza.ui.settings

import io.github.gamug.evangeliza.domain.AppLogger
import io.github.gamug.evangeliza.domain.DispatcherProvider
import io.github.gamug.evangeliza.domain.DomainException
import io.github.gamug.evangeliza.domain.provider.KeySource
import io.github.gamug.evangeliza.domain.provider.ProviderKeys
import io.github.gamug.evangeliza.domain.provider.ProviderPreset
import io.github.gamug.evangeliza.domain.provider.ProviderSelection
import io.github.gamug.evangeliza.domain.warn
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext

private const val TAG = "AiSettings"
private val NoKey = TypedKey()

/** An action of S-21 that could not be saved; [AiSettingsViewModel.retry] repeats it. */
internal sealed interface AiSettingsFailure {
    data class Choose(val preset: ProviderPreset) : AiSettingsFailure

    data object SaveKey : AiSettingsFailure

    data object RemoveKey : AiSettingsFailure
}

/**
 * What an action did: [change] applies it to the state that is current when the action ends,
 * [event] is the notice to show and [failure] is set when it could not be saved.
 */
internal class AiSettingsOutcome(
    val change: (AiSettingsState.Ready) -> AiSettingsState.Ready = { it },
    val event: AiSettingsEvent? = null,
    val failure: AiSettingsFailure? = null
) {
    companion object {
        /** An action that had nothing to do. */
        val None = AiSettingsOutcome()
    }
}

/**
 * The storage and key calls of S-21, off the main thread. A failure is logged with its code only,
 * never with a key, and reported through the outcome.
 */
internal class AiSettingsWork(
    private val selection: ProviderSelection,
    private val keys: ProviderKeys,
    private val dispatchers: DispatcherProvider,
    private val logger: AppLogger
) {
    /** The first state: the stored provider and where its key comes from. */
    suspend fun load(keyRejected: Boolean): AiSettingsState.Ready {
        val preset = readProvider()
        return AiSettingsState.Ready(
            selected = preset,
            keySource = preset?.let { readSource(it) },
            keyRejected = keyRejected,
            typedKey = NoKey,
            revealed = false,
            confirmingRemove = false
        )
    }

    /** Saves [preset] as the provider; with none marked, or its key unread, a tap tries again. */
    suspend fun choose(current: AiSettingsState.Ready, preset: ProviderPreset) = when {
        current.selected == preset -> {
            // Only a key that could not be read is read again; the choice stays as it is.
            val source = current.keySource ?: readSource(preset)
            AiSettingsOutcome(change = { it.copy(keySource = source) })
        }

        !write { selection.choose(preset) } -> failed(AiSettingsFailure.Choose(preset))

        else -> {
            val source = readSource(preset)
            AiSettingsOutcome(
                change = {
                    it.copy(
                        selected = preset,
                        keySource = source,
                        keyRejected = false,
                        typedKey = NoKey,
                        revealed = false,
                        confirmingRemove = false
                    )
                },
                event = AiSettingsEvent.ProviderChosen(preset)
            )
        }
    }

    /** Saves the typed key of the chosen provider. */
    suspend fun save(current: AiSettingsState.Ready): AiSettingsOutcome {
        val preset = current.selected
        val typed = current.typedKey
        return when {
            preset == null || typed.isBlank -> AiSettingsOutcome.None

            !write { keys.save(preset, typed.valueToSave()) } -> failed(AiSettingsFailure.SaveKey)

            else -> {
                val source = readSource(preset)
                AiSettingsOutcome(
                    change = {
                        it.copy(
                            keySource = source,
                            keyRejected = false,
                            // Text typed while the save ran is not the saved key, so it stays.
                            typedKey = if (it.typedKey.sameAs(typed)) NoKey else it.typedKey,
                            revealed = false
                        )
                    },
                    event = AiSettingsEvent.KeySaved
                )
            }
        }
    }

    /** Removes the saved key of the chosen provider; the status line is the only confirmation. */
    suspend fun remove(current: AiSettingsState.Ready): AiSettingsOutcome {
        val preset = current.selected
        return when {
            preset == null -> AiSettingsOutcome.None

            !write { keys.remove(preset) } -> failed(AiSettingsFailure.RemoveKey)

            else -> {
                val source = readSource(preset)
                AiSettingsOutcome(change = { it.copy(keySource = source, keyRejected = false) })
            }
        }
    }

    private fun failed(failure: AiSettingsFailure) =
        AiSettingsOutcome(event = AiSettingsEvent.SaveFailed, failure = failure)

    // A write is always finished, even when the screen is left meanwhile.
    private suspend fun write(call: suspend () -> Unit): Boolean = try {
        withContext(NonCancellable + dispatchers.io) { call() }
        true
    } catch (e: DomainException) {
        logger.warn(TAG, "could not save", mapOf("code" to e.code.name), e)
        false
    }

    private suspend fun readProvider(): ProviderPreset? = try {
        withContext(dispatchers.io) { selection.current() }
    } catch (e: DomainException) {
        logger.warn(TAG, "could not read the provider", mapOf("code" to e.code.name), e)
        null
    }

    private suspend fun readSource(preset: ProviderPreset): KeySource? = try {
        withContext(dispatchers.io) { keys.source(preset) }
    } catch (e: DomainException) {
        logger.warn(TAG, "could not read the key", mapOf("code" to e.code.name), e)
        null
    }
}
