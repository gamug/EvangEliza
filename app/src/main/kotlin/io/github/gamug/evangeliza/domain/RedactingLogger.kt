package io.github.gamug.evangeliza.domain

/** Domain layer: builds one text line, masks every secret in tag and text, then writes it. */
class RedactingLogger(
    private val sink: LogSink,
    private val knownSecrets: () -> Collection<Secret> = { emptyList() }
) : AppLogger {
    override fun log(
        level: LogLevel,
        tag: String,
        message: String,
        fields: Map<String, Any?>,
        error: Throwable?
    ) {
        val builder = StringBuilder(message)
        fields.forEach { (key, value) -> builder.append(" $key=${render(value)}") }
        if (error != null) {
            builder.append(" code=${codeOf(error).code}\n").append(error.stackTraceToString())
        }
        sink.write(level, scrub(tag), scrub(builder.toString()))
    }

    private fun render(value: Any?): String = if (value is Secret) Secret.MASK else value.toString()

    private fun codeOf(error: Throwable): ErrorCode =
        (error as? DomainException)?.code ?: ErrorCode.UNKNOWN

    private fun scrub(input: String): String {
        val values = knownSecrets().map { it.reveal() }.filter { it.isNotBlank() }
            .sortedByDescending { it.length }
        return values.fold(input) { text, secret -> text.replace(secret, Secret.MASK) }
    }
}
