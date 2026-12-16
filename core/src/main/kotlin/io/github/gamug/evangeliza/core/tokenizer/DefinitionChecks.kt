package io.github.gamug.evangeliza.core.tokenizer

private const val SHORTEST_TEXT = 120

/** Throws the error for a tokenizer.json feature that this tokenizer does not implement. */
internal fun unsupported(path: String, actual: Any?, expected: String): Nothing =
    tokenizerFormatError(
        "UNSUPPORTED tokenizer.json: $path is ${describe(
            actual
        )}; expected $expected. Stop and report back to Design."
    )

/** A short text for an error message. */
internal fun describe(value: Any?): String {
    val text = if (value is String) "\"$value\"" else value.toString()
    return if (text.length > SHORTEST_TEXT) text.take(SHORTEST_TEXT) + "..." else text
}

internal fun Any?.requireObject(path: String): Map<*, *> =
    this as? Map<*, *> ?: unsupported(path, this, "an object")

internal fun Any?.requireList(path: String): List<*> =
    this as? List<*> ?: unsupported(path, this, "an array")

internal fun Any?.requireInt(path: String): Int =
    (this as? JsonNumber)?.literal?.toIntOrNull() ?: unsupported(path, this, "an integer")

internal fun requireEqual(path: String, actual: Any?, expected: Any?) {
    if (actual != expected) unsupported(path, actual, describe(expected))
}

/** Fails for a member that is not in [allowed]. */
internal fun Map<*, *>.requireKeys(path: String, allowed: Set<String>) {
    for (key in keys) if (key !in allowed) unsupported("$path.$key", "present", "absent")
}

/** The member [key], which must be present. */
internal fun Map<*, *>.member(path: String, key: String): Any? {
    if (!containsKey(key)) unsupported("$path.$key", "missing", "present")
    return this[key]
}
