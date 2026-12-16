package io.github.gamug.evangeliza.domain

/** Domain layer: wraps a sensitive value; it prints as a mask and is read only via [reveal]. */
class Secret(private val value: String) {
    fun reveal(): String = value

    override fun toString(): String = MASK

    companion object {
        const val MASK = "***"
    }
}
