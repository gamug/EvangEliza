package io.github.gamug.evangeliza.architecture

/** One forbidden import: its 1-based line number and import path. */
data class ImportViolation(val line: Int, val importPath: String)

/**
 * Test helper: finds domain imports that break the boundary rule (no android, data or ui).
 * It checks import lines only, not fully qualified references; an "import" line inside a
 * string or comment is reported too (a safe false positive).
 */
object DomainImportChecker {
    val FORBIDDEN_PREFIXES = listOf(
        "android",
        "androidx",
        "io.github.gamug.evangeliza.data",
        "io.github.gamug.evangeliza.ui"
    )

    private val importPattern = Regex("""^\s*import\s+([^\s;]+)""")

    fun isForbidden(importPath: String): Boolean =
        FORBIDDEN_PREFIXES.any { importPath == it || importPath.startsWith("$it.") }

    fun violations(source: String): List<ImportViolation> =
        source.lineSequence().mapIndexedNotNull { index, line ->
            val path = importPattern.find(line)?.groupValues?.get(1)?.replace("`", "")
            if (path != null && isForbidden(path)) ImportViolation(index + 1, path) else null
        }.toList()
}
