package io.github.gamug.evangeliza.core.text.spelling

import io.github.gamug.evangeliza.core.bible.BibleCsvReader
import java.io.File
import org.junit.Assert.fail
import org.junit.Test

/**
 * LOCAL ONLY: reads the licensed files in bible/ and writes the old-spelling candidate reports (TASK-076).
 * Run it with `./gradlew :core:spellingCandidates`. The `test` task skips it (core/build.gradle.kts), so CI never
 * needs the text. A missing file fails it. The reports hold word forms and counts only, and the console shows counts
 * only.
 */
class SpellingCandidatesRealFilesTest {
    @Test
    fun writesTheCandidateReports() {
        val bibleDir =
            File(
                checkNotNull(System.getProperty("evangeliza.bibleDir")) {
                    "run :core:spellingCandidates"
                }
            )
        val outDir =
            File(
                checkNotNull(System.getProperty("evangeliza.spellingOutDir")) {
                    "run :core:spellingCandidates"
                }
            )
        val missing = listOf(RVG_2004, RV_1909, RV_1858).map {
            File(bibleDir, "$it.csv")
        }.filterNot { it.isFile }
        if (missing.isNotEmpty()) {
            fail(
                "MISSING: ${missing.joinToString {
                    it.path
                }}. Fix: put the licensed CSV files in bible/"
            )
        }
        val vocabularies = listOf(RVG_2004, RV_1909, RV_1858).associateWith {
            readVocabulary(File(bibleDir, "$it.csv"))
        }

        val finder = CandidateFinder()
        val candidates = finder.find(vocabularies)
        outDir.mkdirs()
        write(File(outDir, "review.tsv")) { CandidateReportWriter.writeReview(candidates, it) }
        write(File(outDir, "summary.md")) { CandidateReportWriter.writeSummary(candidates, it) }
        write(File(outDir, "joins.tsv")) {
            CandidateReportWriter.writeJoins(finder.joinedForms(vocabularies), it)
        }

        vocabularies.forEach { (version, vocabulary) ->
            println("$version: forms=${vocabulary.counts.size}")
        }
        Confidence.entries.forEach { c ->
            println("class ${c.name}: ${candidates.count { it.confidence == c }}")
        }
        println("written to ${outDir.absolutePath}")
    }

    private fun readVocabulary(file: File): Vocabulary {
        val builder = VocabularyBuilder()
        BibleCsvReader(file.inputStream(), file.name).use { reader ->
            reader.rows().forEach { builder.add(it.text) }
        }
        return builder.build()
    }

    private fun write(file: File, content: (Appendable) -> Unit) {
        file.bufferedWriter(Charsets.UTF_8).use { content(it) }
    }
}
