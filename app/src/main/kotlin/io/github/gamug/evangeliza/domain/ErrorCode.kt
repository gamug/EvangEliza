package io.github.gamug.evangeliza.domain

/** Domain layer: stable error codes; the code string never changes once released. */
enum class ErrorCode(val code: String) {
    UNKNOWN("unknown"),
    VALIDATION("validation"),
    STORAGE("storage"),
    NETWORK("network"),
    STORAGE_FULL("storage_full"),
    DATA_DAMAGED("data_damaged"),
    TIMEOUT("timeout"),
    AUTHENTICATION("authentication"),
    RATE_LIMIT("rate_limit"),
    SERVER("server")
}
