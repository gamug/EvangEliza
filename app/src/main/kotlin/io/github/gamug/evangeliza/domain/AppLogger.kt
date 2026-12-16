package io.github.gamug.evangeliza.domain

/** Domain layer: the logging entry point; implementations must redact secrets. */
interface AppLogger {
    fun log(
        level: LogLevel,
        tag: String,
        message: String,
        fields: Map<String, Any?> = emptyMap(),
        error: Throwable? = null
    )
}

fun AppLogger.debug(tag: String, message: String, fields: Map<String, Any?> = emptyMap()) {
    log(LogLevel.DEBUG, tag, message, fields)
}

fun AppLogger.info(tag: String, message: String, fields: Map<String, Any?> = emptyMap()) {
    log(LogLevel.INFO, tag, message, fields)
}

fun AppLogger.warn(
    tag: String,
    message: String,
    fields: Map<String, Any?> = emptyMap(),
    error: Throwable? = null
) {
    log(LogLevel.WARN, tag, message, fields, error)
}

fun AppLogger.error(
    tag: String,
    message: String,
    fields: Map<String, Any?> = emptyMap(),
    error: Throwable? = null
) {
    log(LogLevel.ERROR, tag, message, fields, error)
}
