package io.github.gamug.evangeliza.architecture

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

private const val APP_MAIN = "app/src/main/kotlin/io/github/gamug/evangeliza"

/** The only folders under the app package that may name a network API. */
private val NETWORK_DIRS = listOf("data/download", "data/provider")

/** The only folder that may name the headers that carry the Reader's key (adr-007). */
private val KEY_HEADER_DIRS = listOf("data/provider")

private val NETWORK_NAMES =
    listOf("okhttp3", "java.net.", "javax.net.", "HttpURLConnection", "android.net.")

private const val UPLOAD_TOKEN = "HF_TOKEN"

/** Header names ignore case in HTTP, so the scan does too. */
private val KEY_HEADERS = listOf("Authorization", "x-api-key")

/**
 * FR-014, structural part: network code lives in the download and provider packages only, only the
 * provider package names the key headers, and no source names the upload token.
 * SearchSourcesHaveNoNetworkTest covers the search code.
 */
class NetworkCodeStaysInNetworkPackagesTest {
    private fun repositoryRoot(): File {
        var dir: File? = File("").absoluteFile
        while (dir != null && !File(dir, "settings.gradle.kts").isFile) dir = dir.parentFile
        return requireNotNull(dir) { "settings.gradle.kts not found above the working directory" }
    }

    private fun sources(): List<File> = File(repositoryRoot(), APP_MAIN).walkTopDown().filter {
        it.isFile && it.extension == "kt"
    }.toList()

    private fun File.isIn(dirs: List<String>): Boolean {
        val relative = relativeTo(File(repositoryRoot(), APP_MAIN)).invariantSeparatorsPath
        return dirs.any { relative.startsWith("$it/") }
    }

    private fun offenders(
        files: List<File>,
        names: List<String>,
        ignoreCase: Boolean = false
    ): List<String> = files.flatMap { file ->
        val text = file.readText()
        names.filter { text.contains(it, ignoreCase) }.map { "${file.name}: $it" }
    }

    @Test
    fun everyNetworkFolderExistsAndHoldsSources() {
        NETWORK_DIRS.forEach { dir ->
            val files = File(repositoryRoot(), "$APP_MAIN/$dir").walkTopDown().filter {
                it.extension == "kt"
            }
            assertTrue("no sources in $dir", files.any())
        }
        assertTrue(sources().isNotEmpty())
    }

    @Test
    fun onlyTheNetworkFoldersNameANetworkApi() {
        val files = sources().filterNot { it.isIn(NETWORK_DIRS) }

        assertEquals(emptyList<String>(), offenders(files, NETWORK_NAMES))
    }

    @Test
    fun onlyTheProviderFolderNamesTheKeyHeaders() {
        val files = sources().filterNot { it.isIn(KEY_HEADER_DIRS) }

        assertEquals(emptyList<String>(), offenders(files, KEY_HEADERS, ignoreCase = true))
    }

    @Test
    fun noSourceNamesTheUploadToken() {
        assertEquals(emptyList<String>(), offenders(sources(), listOf(UPLOAD_TOKEN)))
    }
}
