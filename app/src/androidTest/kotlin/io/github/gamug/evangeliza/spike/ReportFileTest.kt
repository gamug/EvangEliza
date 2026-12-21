package io.github.gamug.evangeliza.spike

import androidx.test.ext.junit.runners.AndroidJUnit4
import java.io.File
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/** Checks the result file a benchmark run leaves on the phone. Needs no model. */
@RunWith(AndroidJUnit4::class)
class ReportFileTest {
    private val names = listOf("report-file-test", "a_b_c")

    @After
    fun cleanUp() {
        val dir = ReportFile.directory() ?: return
        names.forEach { name ->
            File(dir, "$name.txt").delete()
            File(dir, "$name.txt.tmp").delete()
        }
    }

    private fun fileFor(name: String): File {
        val dir = ReportFile.directory()
        assertNotNull(dir)
        return File(dir, "$name.txt")
    }

    @Test
    fun completeRunWritesAllLinesInOrder() {
        val report = BenchmarkReport()
        report.put("runLabel", "report-file-test")
        report.put("verseCount", 7)
        report.raw("1,2,3")
        report.complete()
        report.send()
        val file = fileFor("report-file-test")
        assertTrue(file.isFile)
        assertEquals(
            listOf("runLabel=report-file-test", "verseCount=7", "raw,1,2,3", "complete=true"),
            file.readLines(Charsets.UTF_8)
        )
        assertFalse(File(file.parentFile, "report-file-test.txt.tmp").exists())
    }

    @Test
    fun unsafeLabelIsSanitized() {
        val report = BenchmarkReport()
        report.put("runLabel", "a/b c")
        report.send()
        assertTrue(fileFor("a_b_c").isFile)
    }

    @Test
    fun runWithoutCompleteHasNoCompleteLine() {
        val report = BenchmarkReport()
        report.put("runLabel", "report-file-test")
        report.put("mode", "warm")
        report.send()
        val lines = fileFor("report-file-test").readLines(Charsets.UTF_8)
        assertEquals(listOf("runLabel=report-file-test", "mode=warm"), lines)
        assertTrue(lines.none { it.startsWith("complete=") })
    }
}
