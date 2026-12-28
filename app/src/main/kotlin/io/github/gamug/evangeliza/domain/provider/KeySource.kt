package io.github.gamug.evangeliza.domain.provider

/** Domain layer: where the key of a provider comes from; it never carries the key itself. */
enum class KeySource {
    /** The Reader saved a key and it can be read. */
    USER,

    /** No saved key; the key included in the app serves this provider. */
    INCLUDED,

    /** No saved key and no included key for this provider. */
    MISSING,

    /** A key is saved but this phone can no longer read it. */
    UNREADABLE
}
