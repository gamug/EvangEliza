package io.github.gamug.evangeliza.domain

/**
 * Domain layer: the secrets that [RedactingLogger] masks wherever they appear (FR-025). It is safe
 * to use from any thread.
 *
 * A secret is never removed: a replaced or removed key can still sit in a stack trace, a message
 * or a field written after the change, so it stays masked until the process ends. The registry
 * lives in memory only and is never written anywhere.
 */
class KnownSecrets {
    private val lock = Any()

    // Copy on write: a reader takes the current set without the lock and never sees a half update.
    @Volatile
    private var values: Set<String> = emptySet()

    /** Adds [secret]; a blank one is ignored, because masking every blank would garble the text. */
    fun register(secret: Secret) {
        // The only reveal here: the registry keeps the text to compare values, not Secret objects.
        val value = secret.reveal()
        if (value.isBlank()) return
        synchronized(lock) {
            if (value !in values) values = values + value
        }
    }

    /** The secrets known now; a later registration is not in this copy. */
    fun snapshot(): Collection<Secret> = values.map(::Secret)
}
