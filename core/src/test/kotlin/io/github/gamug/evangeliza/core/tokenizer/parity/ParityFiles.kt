package io.github.gamug.evangeliza.core.tokenizer.parity

import io.github.gamug.evangeliza.core.tokenizer.FixtureData
import java.io.File
import java.security.MessageDigest

internal const val FIX_MODEL = "Fix: download per docs/ENVIRONMENT.md (Tokenizer oracle)"

// name: size in bytes (adr-012); the SHA-256 comes from the manifest.
private val MODEL_FILE_SIZES =
    mapOf(
        "tokenizer.json" to 17082821L,
        "tokenizer_config.json" to 1172L,
        "config.json" to 681L,
        "special_tokens_map.json" to 280L
    )

internal fun sha256Hex(data: ByteArray): String =
    MessageDigest.getInstance("SHA-256").digest(data).joinToString("") { "%02x".format(it) }

/** The value of the system property [name]; a missing one names the Gradle [task] that sets it. */
internal fun requireProperty(name: String, task: String): String {
    val value = System.getProperty(name)
    if (value.isNullOrBlank()) {
        throw ParityInputException("MISSING: system property $name; run ./gradlew :core:$task")
    }
    return value
}

internal fun modelDir(task: String): File = File(requireProperty("evangeliza.modelDir", task))

internal fun requireDir(what: String, dir: File, fix: String): File {
    if (!dir.isDirectory) throw ParityInputException("MISSING: $what at ${dir.path}\n$fix")
    return dir
}

internal fun requireFile(what: String, file: File, fix: String): File {
    if (!file.isFile) throw ParityInputException("MISSING: $what at ${file.path}\n$fix")
    return file
}

/** Fails when a pinned model file is missing, has another size or another SHA-256 than the fixture manifest. */
internal fun checkModelFiles(dir: File) {
    val hashes = (FixtureData.manifest()["model_files"] as List<*>).associate { entry ->
        val map = entry as Map<*, *>
        map["file"] as String to map["sha256"] as String
    }
    for ((name, size) in MODEL_FILE_SIZES) {
        val file = requireFile(name, File(dir, name), FIX_MODEL)
        val data = file.readBytes()
        val digest = sha256Hex(data)
        if (data.size.toLong() != size || digest != hashes[name]) {
            throw ParityInputException(
                "MISMATCH: $name has ${data.size} bytes and SHA-256 $digest; " +
                    "expected $size bytes and ${hashes[name]}\n$FIX_MODEL"
            )
        }
    }
}
