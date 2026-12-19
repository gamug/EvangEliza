package io.github.gamug.evangeliza.architecture

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

private const val APP_MAIN = "app/src/main/kotlin/io/github/gamug/evangeliza"

/** The only folders under the app package that may name a network API. */
private val NETWORK_DIRS = listOf("data/download")

private val NETWORK_NAMES =
    listOf("okhttp3", "java.net.", "javax.net.", "HttpURLConnection", "android.net.")

private val SECRET_NAMES = listOf("HF_TOKEN", "Authorization")

/**
 * FR-014, structural part: network code lives in the download package only, and no source holds a token or an
 * authorization header. SearchSourcesHaveNoNetworkTest covers the search code.
 */
class NetworkCodeStaysInDownloadTest {
    private fun repositoryRoot(): File {
        var dir: File? = File("").absoluteFile
        while (dir != null && !File(dir, "settings.gradle.kts").isFile) dir = dir.parentFile
        return requireNotNull(dir) { "settings.gradle.kts not found above the working directory" }
    }

    private fun sources(): List<File> = File(repositoryRoot(), APP_MAIN).walkTopDown().filter {
        it.isFile && it.extension == "kt"
    }.toList()

    private fun File.inNetworkDir(): Boolean {
        val relative = relativeTo(File(repositoryRoot(), APP_MAIN)).invariantSeparatorsPath
        return NETWORK_DIRS.any { relative.startsWith("$it/") }
    }

    @Test
    fun theDownloadFolderExistsAndHoldsSources() {
        NETWORK_DIRS.forEach { dir ->
            val files = File(repositoryRoot(), "$APP_MAIN/$dir").walkTopDown().filter {
                it.extension ==
                    "kt"
            }
            assertTrue("no sources in $dir", files.any())
        }
        assertTrue(sources().isNotEmpty())
    }

    @Test
    fun onlyTheDownloadFolderNamesANetworkApi() {
        val offenders = sources().filterNot { it.inNetworkDir() }.flatMap { file ->
            val text = file.readText()
            NETWORK_NAMES.filter { it in text }.map { "${file.name}: $it" }
        }

        assertEquals(emptyList<String>(), offenders)
    }

    @Test
    fun noSourceHoldsATokenOrAnAuthorizationHeader() {
        val offenders = sources().flatMap { file ->
            val text = file.readText()
            SECRET_NAMES.filter { it in text }.map { "${file.name}: $it" }
        }

        assertEquals(emptyList<String>(), offenders)
    }
}
