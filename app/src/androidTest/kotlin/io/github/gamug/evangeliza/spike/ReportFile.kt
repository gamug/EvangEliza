package io.github.gamug.evangeliza.spike

import android.util.Log
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import java.io.IOException

/**
 * Keeps a copy of a benchmark report on the phone, so a USB drop does not lose a finished run.
 * Never throws: the caller runs it in a `finally`.
 */
object ReportFile {
    private const val DIRECTORY = "bench"
    private const val DEFAULT_LABEL = "run"
    private val UNSAFE = Regex("[^A-Za-z0-9._-]")

    fun directory(): File? =
        InstrumentationRegistry.getInstrumentation().targetContext.getExternalFilesDir(DIRECTORY)

    fun fileName(label: String?): String {
        val safe = UNSAFE.replace(label ?: DEFAULT_LABEL, "_")
        return "$safe.txt"
    }

    fun write(label: String?, lines: List<String>) {
        try {
            val dir = directory()
            if (dir == null) {
                Log.w(BenchmarkReport.TAG, "no external files dir; result file skipped")
            } else {
                writeAtomically(dir, fileName(label), lines)
            }
        } catch (e: IOException) {
            Log.w(BenchmarkReport.TAG, "result file not written", e)
        } catch (e: SecurityException) {
            Log.w(BenchmarkReport.TAG, "result file not written", e)
        }
    }

    private fun writeAtomically(dir: File, name: String, lines: List<String>) {
        dir.mkdirs()
        val target = File(dir, name)
        val temp = File(dir, "$name.tmp")
        temp.writeText(lines.joinToString(separator = "\n", postfix = "\n"), Charsets.UTF_8)
        if (!temp.renameTo(target)) {
            target.delete()
            if (!temp.renameTo(target)) {
                temp.delete()
                throw IOException("cannot rename ${temp.name} to ${target.name}")
            }
        }
    }
}
