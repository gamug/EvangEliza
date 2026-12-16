package io.github.gamug.evangeliza.domain

/** Domain layer: stable error codes; the code string never changes once released. */
enum class ErrorCode(val code: String) {
    UNKNOWN("unknown"),
    VALIDATION("validation"),
    STORAGE("storage"),
    NETWORK("network")
}
