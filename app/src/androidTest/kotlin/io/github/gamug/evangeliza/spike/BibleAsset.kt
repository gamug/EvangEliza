package io.github.gamug.evangeliza.spike

import android.content.Context
import io.github.gamug.evangeliza.core.bible.BibleCsvReader
import java.io.FileNotFoundException

private const val ASSET = "bible/rvg_2004.csv"

/** The Bible CSV of the debug APK, for the benchmarks. Verse text is never logged. */
object BibleAsset {
    /** The number of verses; fails with a MISSING message when the asset is not in the APK. */
    fun countVerses(context: Context): Int = reader(context).use { it.rows().count() }

    /** [count] verse texts, taking every [stride]-th verse from the start. */
    fun passages(context: Context, count: Int, stride: Int): List<String> {
        val texts =
            reader(context).use { reader ->
                reader.rows().filterIndexed { index, _ -> index % stride == 0 }
                    .take(count)
                    .map { it.text }
                    .toList()
            }
        require(texts.size == count) { "Only ${texts.size} passages for $count at stride $stride" }
        return texts
    }

    private fun reader(context: Context): BibleCsvReader {
        val input =
            try {
                context.assets.open(ASSET)
            } catch (e: FileNotFoundException) {
                throw AssertionError(
                    "MISSING: $ASSET in the debug APK; " +
                        "see docs/ENVIRONMENT.md, Bible text in the build",
                    e
                )
            }
        return BibleCsvReader(input, "rvg_2004")
    }
}
