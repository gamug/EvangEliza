package io.github.gamug.evangeliza.architecture

import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Test

class DomainBoundaryTest {
    private val domainPath = "src/main/%s/io/github/gamug/evangeliza/domain"

    private fun domainRoots(): List<File> = listOf("kotlin", "java").flatMap { language ->
        val relative = domainPath.format(language)
        listOf(File(relative), File("app/$relative"))
    }.filter { it.isDirectory }

    private fun domainFiles(): List<Pair<File, File>> = domainRoots().flatMap { root ->
        root.walkTopDown().filter { it.isFile && it.extension in setOf("kt", "java") }
            .map { root to it }.toList()
    }

    @Test
    fun domainTreeIsNotEmpty() {
        assertTrue("No domain source files found", domainFiles().isNotEmpty())
    }

    @Test
    fun domainImportsNoAndroidDataOrUi() {
        val found = domainFiles().flatMap { (root, file) ->
            DomainImportChecker.violations(file.readText()).map {
                "${file.relativeTo(root).path}:${it.line} ${it.importPath}"
            }
        }
        assertTrue("Domain must not import android, data or ui: $found", found.isEmpty())
    }
}
