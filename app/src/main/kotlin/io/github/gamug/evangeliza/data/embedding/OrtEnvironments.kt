package io.github.gamug.evangeliza.data.embedding

import ai.onnxruntime.OrtEnvironment

/** The shared ONNX Runtime environment, with ORT telemetry turned off before any session exists (FR-014, TASK-140). */
internal object OrtEnvironments {
    fun shared(): OrtEnvironment = prepare(OrtEnvironment::getEnvironment) {
        it.setTelemetry(false)
    }

    /** Seam for the JVM test: creates the environment, then disables telemetry on it, before returning it. */
    internal fun <E> prepare(create: () -> E, disableTelemetry: (E) -> Unit): E =
        create().also(disableTelemetry)
}
