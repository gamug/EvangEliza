package io.github.gamug.evangeliza.data.search.semantic

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

private const val APP_PACKAGE = "app/src/main/kotlin/io/github/gamug/evangeliza"
private const val CORE_PACKAGE = "core/src/main/kotlin/io/github/gamug/evangeliza/core"

/** Directories that exist today; if one goes missing the scan would pass vacuously, so the test fails instead. */
private val REQUIRED = listOf(
    "$APP_PACKAGE/domain/search",
    "$APP_PACKAGE/data/search",
    "$APP_PACKAGE/data/embedding",
    "$CORE_PACKAGE/search",
    "$CORE_PACKAGE/index",
    "$CORE_PACKAGE/embedding",
    "$CORE_PACKAGE/tokenizer",
    "$CORE_PACKAGE/text",
    "$CORE_PACKAGE/reference"
)

/** Directories planned for later work items; scanned as soon as they exist. */
private val OPTIONAL = listOf("$CORE_PACKAGE/ranking")

private val FORBIDDEN = listOf(
    "java.net.",
    "javax.net.",
    "okhttp3",
    "retrofit2",
    "io.ktor",
    "android.net.",
    "HttpURLConnection",
    "SocketChannel",
    "DatagramChannel"
)

/**
 * AC-FR014-02, structural part: the search code names no network API. This checks the sources only; it does not prove
 * the app is silent at run time (see [SearchOfflineGuardTest] and the airplane-mode step of the phone checklist).
 */
class SearchSourcesHaveNoNetworkTest {
    private fun repositoryRoot(): File {
        var dir: File? = File("").absoluteFile
        while (dir != null && !File(dir, "settings.gradle.kts").isFile) dir = dir.parentFile
        return requireNotNull(dir) { "settings.gradle.kts not found above the working directory" }
    }

    private fun sources(root: File, relative: String): List<File> =
        File(root, relative).walkTopDown().filter { it.isFile && it.extension == "kt" }.toList()

    @Test
    fun everyRequiredDirectoryExistsAndHoldsSources() {
        val root = repositoryRoot()

        for (directory in REQUIRED) {
            assertTrue("missing directory $directory", File(root, directory).isDirectory)
            assertFalse("no sources in $directory", sources(root, directory).isEmpty())
        }
    }

    @Test
    fun noSearchSourceNamesANetworkApi() {
        val root = repositoryRoot()
        val directories = REQUIRED + OPTIONAL.filter { File(root, it).isDirectory }

        val offenders = directories.flatMap { sources(root, it) }.flatMap { file ->
            val text = file.readText()
            FORBIDDEN.filter { it in text }.map { "${file.relativeTo(root).path}: $it" }
        }

        assertEquals(emptyList<String>(), offenders)
    }

    @Test
    fun coreDeclaresNoRuntimeDependency() {
        val build = File(repositoryRoot(), "core/build.gradle.kts").readText()

        assertFalse(build.lines().any { it.trim().startsWith("implementation(") })
        assertFalse(build.lines().any { it.trim().startsWith("api(") })
    }
}
