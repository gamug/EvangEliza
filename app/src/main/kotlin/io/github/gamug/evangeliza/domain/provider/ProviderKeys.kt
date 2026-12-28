package io.github.gamug.evangeliza.domain.provider

import io.github.gamug.evangeliza.domain.AppLogger
import io.github.gamug.evangeliza.domain.DomainException
import io.github.gamug.evangeliza.domain.ErrorCode
import io.github.gamug.evangeliza.domain.KnownSecrets
import io.github.gamug.evangeliza.domain.Secret
import io.github.gamug.evangeliza.domain.warn

private const val TAG = "ProviderKeys"

/**
 * Domain layer (FR-024): the only entry point to the key of a provider.
 *
 * [defaultKey] is the key included in the app (blank when there is none); it serves only the
 * provider with [defaultProviderCode]. A saved key that cannot be read is never deleted and never
 * replaced by the default key: [source] says UNREADABLE and [resolve] fails with AUTHENTICATION.
 * Every key that leaves this class is first registered in [knownSecrets], so the logger masks it.
 * Callers use it off the main thread: the repository reads and writes the database.
 */
class ProviderKeys(
    private val repository: UserKeyRepository,
    private val defaultKey: String,
    private val defaultProviderCode: String = ProviderPresets.default.code,
    private val logger: AppLogger,
    private val knownSecrets: KnownSecrets = KnownSecrets()
) {
    init {
        // The default key is masked from the start, whether or not it is ever resolved.
        knownSecrets.register(Secret(defaultKey))
    }

    private sealed interface Saved {
        class Found(val key: Secret) : Saved

        data object Absent : Saved

        data object Unreadable : Saved
    }

    /**
     * Saves the key of [preset] without its surrounding whitespace; a blank [key] removes the saved
     * key, so the default applies. A failure keeps the previous key.
     */
    suspend fun save(preset: ProviderPreset, key: String) {
        val trimmed = key.trim()
        if (trimmed.isEmpty()) {
            repository.remove(preset.code)
        } else {
            val secret = Secret(trimmed)
            // Before the write: a failed save can still log the key it was given.
            knownSecrets.register(secret)
            repository.put(preset.code, secret)
        }
    }

    suspend fun remove(preset: ProviderPreset) = repository.remove(preset.code)

    /** Where the key of [preset] comes from; it reads the saved key to learn if it is readable. */
    suspend fun source(preset: ProviderPreset): KeySource = when (read(preset)) {
        is Saved.Found -> KeySource.USER
        Saved.Unreadable -> KeySource.UNREADABLE
        Saved.Absent -> if (hasDefault(preset)) KeySource.INCLUDED else KeySource.MISSING
    }

    /** The key to send to [preset]; fails with AUTHENTICATION, before any request, when none. */
    suspend fun resolve(preset: ProviderPreset): Secret = when (val saved = read(preset)) {
        is Saved.Found -> saved.key.also(knownSecrets::register)

        Saved.Unreadable ->
            throw DomainException(ErrorCode.AUTHENTICATION, "The saved provider key cannot be read")

        Saved.Absent -> if (hasDefault(preset)) {
            Secret(defaultKey)
        } else {
            throw DomainException(ErrorCode.AUTHENTICATION, "There is no key for this provider")
        }
    }

    private fun hasDefault(preset: ProviderPreset) =
        preset.code == defaultProviderCode && defaultKey.isNotBlank()

    private suspend fun read(preset: ProviderPreset): Saved = try {
        repository.get(preset.code)?.let { Saved.Found(it) } ?: Saved.Absent
    } catch (e: DomainException) {
        if (e.code != ErrorCode.AUTHENTICATION) throw e
        logger.warn(
            TAG,
            "saved key unreadable",
            mapOf("code" to e.code.code, "provider" to preset.code)
        )
        Saved.Unreadable
    }
}
