package io.github.gamug.evangeliza.ui.settings

import io.github.gamug.evangeliza.domain.Secret

/**
 * The key the Reader is typing in S-21. It is the only class of the screen that reads the text
 * of its [Secret]; the others ask it for what they need. It prints as a mask.
 */
class TypedKey(text: String = "") {
    private val secret = Secret(text)

    /** The text the field shows (masked by the field itself unless the Reader reveals it). */
    fun fieldText(): String = secret.reveal()

    val isBlank: Boolean get() = secret.reveal().isBlank()

    /** True when [other] holds the same text. */
    fun sameAs(other: TypedKey): Boolean = secret.reveal() == other.secret.reveal()

    /** The text to hand to the key store. */
    fun valueToSave(): String = secret.reveal()

    override fun toString(): String = Secret.MASK
}
