package io.github.gamug.evangeliza.indexbuilder

import java.io.File

/** Bible versions that have an index (adr-016, adr-019). */
val SUPPORTED_VERSIONS: List<String> = listOf("rvg_2004", "rv_1909", "rv_1858")

/** Where the builder reads and writes. [versions] are in build order. */
data class BuildOptions(
    val bibleDir: File,
    val modelDir: File,
    val outDir: File,
    val versions: List<String>
) {
    companion object {
        private const val BIBLE_DIR = "--bible-dir"
        private const val MODEL_DIR = "--model-dir"
        private const val OUT_DIR = "--out-dir"
        private const val VERSIONS = "--versions"
        private val KNOWN = setOf(BIBLE_DIR, MODEL_DIR, OUT_DIR, VERSIONS)

        /**
         * Parses `--name value` pairs. All four options are required. [versions] is a comma-separated list of
         * [SUPPORTED_VERSIONS] without repeats. Throws [IllegalArgumentException] for anything else.
         */
        fun parse(args: List<String>): BuildOptions {
            require(args.size % 2 == 0) { "every option needs a value" }
            val values = HashMap<String, String>()
            for (i in args.indices step 2) {
                require(args[i] in KNOWN) { "unknown option ${args[i]}" }
                require(values.put(args[i], args[i + 1]) == null) { "repeated option ${args[i]}" }
            }
            fun required(name: String) = requireNotNull(values[name]) { "missing option $name" }
            val versions = required(VERSIONS).split(',')
            require(versions.all { it in SUPPORTED_VERSIONS }) {
                "versions must be from $SUPPORTED_VERSIONS"
            }
            require(versions.toSet().size == versions.size) { "versions must not repeat" }
            return BuildOptions(
                File(required(BIBLE_DIR)),
                File(required(MODEL_DIR)),
                File(required(OUT_DIR)),
                versions
            )
        }
    }
}
