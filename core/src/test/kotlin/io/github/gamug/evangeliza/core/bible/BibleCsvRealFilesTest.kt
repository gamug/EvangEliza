package io.github.gamug.evangeliza.core.bible

import io.github.gamug.evangeliza.core.text.TextNormalizer
import java.io.File
import org.junit.Assert.fail
import org.junit.Test

private val REAL_FILES = listOf("rvg_2004.csv", "rv_1909.csv", "rv_1858.csv")

/**
 * LOCAL ONLY: parses the licensed files in bible/, which also validates verse order and uniqueness, and checks that
 * every verse has a normalized form that a second pass does not change.
 * Run it with `./gradlew :core:bibleCsvCheck`. The `test` task skips it (core/build.gradle.kts), so CI never needs the
 * text. It never skips silently: a missing file fails it. The output holds counts, line numbers and reason codes only,
 * never verse text.
 */
class BibleCsvRealFilesTest {
    @Test
    fun theRealFilesParseInOrder() {
        val property = System.getProperty("evangeliza.bibleDir")
        val dir = File(checkNotNull(property) { "run :core:bibleCsvCheck" })
        val failures = REAL_FILES.mapNotNull { check(File(dir, it)) }

        if (failures.isNotEmpty()) fail(failures.joinToString("\n"))
    }

    /** Prints the counts of one file and returns why it failed, or null. */
    private fun check(file: File): String? {
        if (!file.isFile) return "MISSING: ${file.path}. Fix: put the licensed CSV files in bible/"
        return try {
            println(counts(file))
            null
        } catch (e: BibleCsvFormatException) {
            "FAIL: ${e.message}"
        } catch (e: IllegalStateException) {
            "FAIL: ${e.message}"
        }
    }

    private fun normalizesCleanly(text: String): Boolean {
        val once = TextNormalizer.normalize(text)
        return once.isNotEmpty() && TextNormalizer.normalize(once) == once
    }

    private fun counts(file: File): String {
        var verses = 0
        val books = mutableSetOf<Int>()
        val chapters = mutableSetOf<Pair<Int, Int>>()
        val unstable = mutableListOf<Int>()
        BibleCsvReader(file.inputStream(), file.name).use { reader ->
            for (row in reader.rows()) {
                verses++
                books.add(row.verseId.book)
                chapters.add(row.verseId.book to row.verseId.chapter)
                if (!normalizesCleanly(row.text)) unstable.add(row.line)
            }
        }
        check(unstable.isEmpty()) { "${file.name}: normalization fails on lines $unstable" }
        val range = "${books.min()} to ${books.max()}"
        return "${file.name}: verses=$verses books=${books.size} ($range) chapters=${chapters.size}"
    }
}
