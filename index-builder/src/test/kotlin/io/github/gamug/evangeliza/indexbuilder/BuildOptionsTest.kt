package io.github.gamug.evangeliza.indexbuilder

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class BuildOptionsTest {
    private fun args(versions: String = "rvg_2004,rv_1858") =
        listOf("--bible-dir", "b", "--model-dir", "m", "--out-dir", "o", "--versions", versions)

    @Test
    fun parsesEveryOption() {
        val options = BuildOptions.parse(args())
        assertEquals(File("b"), options.bibleDir)
        assertEquals(File("m"), options.modelDir)
        assertEquals(File("o"), options.outDir)
        assertEquals(listOf("rvg_2004", "rv_1858"), options.versions)
    }

    @Test
    fun optionOrderDoesNotMatter() {
        assertEquals(
            BuildOptions.parse(args()),
            BuildOptions.parse(args().chunked(2).reversed().flatten())
        )
    }

    @Test
    fun allThreeVersionsAreAccepted() {
        assertEquals(
            SUPPORTED_VERSIONS,
            BuildOptions.parse(args(SUPPORTED_VERSIONS.joinToString(","))).versions
        )
    }

    @Test
    fun rejectsAnUnknownVersion() {
        assertThrows(IllegalArgumentException::class.java) { BuildOptions.parse(args("kjv")) }
    }

    @Test
    fun rejectsARepeatedVersion() {
        assertThrows(IllegalArgumentException::class.java) {
            BuildOptions.parse(args("rv_1909,rv_1909"))
        }
    }

    @Test
    fun rejectsAnEmptyVersionList() {
        assertThrows(IllegalArgumentException::class.java) { BuildOptions.parse(args("")) }
    }

    @Test
    fun rejectsAMissingOption() {
        assertThrows(IllegalArgumentException::class.java) {
            BuildOptions.parse(args().dropLast(2))
        }
    }

    @Test
    fun rejectsAnOptionWithoutValue() {
        assertThrows(IllegalArgumentException::class.java) {
            BuildOptions.parse(args().dropLast(1))
        }
    }

    @Test
    fun rejectsAnUnknownOption() {
        assertThrows(IllegalArgumentException::class.java) {
            BuildOptions.parse(args() + listOf("--threads", "4"))
        }
    }

    @Test
    fun rejectsARepeatedOption() {
        assertThrows(IllegalArgumentException::class.java) {
            BuildOptions.parse(args() + listOf("--out-dir", "x"))
        }
    }
}
