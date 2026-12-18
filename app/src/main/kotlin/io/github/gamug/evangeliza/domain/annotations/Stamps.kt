package io.github.gamug.evangeliza.domain.annotations

/** Domain layer: when something was created and last changed, in epoch milliseconds. */
data class Stamps(val createdAt: Long, val updatedAt: Long)
