package io.github.gamug.evangeliza.data.graph

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * No query of the graph uses the network (AC-FR050-01, adr-026): no file of the store, of its interfaces or of
 * the fold imports a network API or names one. The check reads the source files, so a new file is covered too.
 */
class GraphStoreNoNetworkTest {
    private val folders =
        listOf(
            File("src/main/kotlin/io/github/gamug/evangeliza/data/graph"),
            File("src/main/kotlin/io/github/gamug/evangeliza/domain/graph"),
            File("../core/src/main/kotlin/io/github/gamug/evangeliza/core/graph")
        )

    private val forbidden =
        listOf(
            "import java.net",
            "import javax.net",
            "import android.net",
            "import okhttp3",
            "import okio",
            "import org.apache.http",
            "import android.webkit",
            "import io.github.gamug.evangeliza.data.download",
            "import io.github.gamug.evangeliza.data.provider",
            "import io.github.gamug.evangeliza.domain.download",
            "import io.github.gamug.evangeliza.domain.provider",
            "HttpURLConnection",
            "HttpsURLConnection",
            "URLConnection",
            "Socket(",
            "URL("
        )

    private fun sources(): List<File> =
        folders.flatMap { folder -> folder.walkTopDown().filter { it.extension == "kt" }.toList() }

    @Test
    fun theFoldersOfTheGraphCodeAreFound() {
        folders.forEach { assertTrue("$it is not a folder", it.isDirectory) }
        assertTrue("the three folders hold files", sources().size >= MINIMUM_FILES)
    }

    @Test
    fun noFileOfTheGraphCodeImportsOrNamesANetworkApi() {
        val found =
            sources().flatMap { file ->
                val text = file.readText()
                forbidden.filter { it in text }.map { "${file.name}: $it" }
            }

        assertEquals(emptyList<String>(), found)
    }

    private companion object {
        const val MINIMUM_FILES = 8
    }
}
