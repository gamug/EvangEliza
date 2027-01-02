package io.github.gamug.evangeliza.data.graph

import java.io.File
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * `src/test/resources` is not visible to `connectedDebugAndroidTest`, so the two parity files of TASK-178 are
 * copied to `src/androidTest/resources` (user decision of 2027-01-02). This test fails when a copy differs from
 * its source by one byte, so that the emulator test can never replay records of another graph. To fix a failure,
 * copy the two files from `app/src/test/resources/graph-parity/` over the copies; never edit a copy.
 */
class GraphParityCopiesTest {
    @Test
    fun theRecordsFileOfTheEmulatorTestsIsTheSourceFileByteForByte() {
        assertSameBytes("store-records.json")
    }

    @Test
    fun theFixtureGraphOfTheEmulatorTestsIsTheSourceFileByteForByte() {
        assertSameBytes("graph.sqlite")
    }

    @Test
    fun theTwoFoldersHoldOnlyThoseTwoFiles() {
        assertEquals(listOf("graph.sqlite", "store-records.json"), names(source))
        assertEquals(listOf("graph.sqlite", "store-records.json"), names(copy))
    }

    private fun assertSameBytes(name: String) {
        val original = File(source, name)
        val duplicate = File(copy, name)
        assertTrue("$original is missing", original.isFile)
        assertTrue("$duplicate is missing: copy it from $original", duplicate.isFile)
        assertArrayEquals(
            "$duplicate differs from $original: copy it again",
            original.readBytes(),
            duplicate.readBytes()
        )
    }

    private fun names(folder: File): List<String> = folder.list().orEmpty().sorted()

    private companion object {
        // Gradle runs the unit tests of :app with the module folder as the working folder.
        val source = File("src/test/resources/graph-parity")
        val copy = File("src/androidTest/resources/graph-parity")
    }
}
