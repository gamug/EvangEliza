package io.github.gamug.evangeliza.domain

/** Domain layer: the only exception type that crosses layers; it carries an [ErrorCode]. */
class DomainException(val code: ErrorCode, message: String, cause: Throwable? = null) :
    Exception(message, cause) {
    companion object {
        private const val serialVersionUID = 1L
    }
}
