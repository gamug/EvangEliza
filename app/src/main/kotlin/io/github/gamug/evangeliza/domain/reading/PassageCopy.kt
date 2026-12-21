package io.github.gamug.evangeliza.domain.reading

import io.github.gamug.evangeliza.domain.bible.BundledVersions

/**
 * Domain layer: the reference of a passage, such as "Génesis 1:1-3, 5". Each run is a
 * contiguous range of verses; a one-verse run shows the verse alone.
 */
fun passageReference(bookName: String, chapter: Int, runs: List<IntRange>): String {
    require(runs.isNotEmpty()) { "a passage needs at least one verse" }
    val verses = runs.sortedBy { it.first }.joinToString(", ") { run ->
        if (run.first == run.last) "${run.first}" else "${run.first}-${run.last}"
    }
    return "$bookName $chapter:$verses"
}

/** Domain layer: the short name of [version], or its full name when the code is unknown. */
fun shortVersionName(version: VersionInfo): String =
    BundledVersions.shortNameOf(version.code) ?: version.name

/** Domain layer: [body], one line feed, then the reference and the short version; no trailing line feed. */
fun formatPassageCopy(body: String, reference: String, shortVersion: String): String =
    "$body\n$reference ($shortVersion)"
