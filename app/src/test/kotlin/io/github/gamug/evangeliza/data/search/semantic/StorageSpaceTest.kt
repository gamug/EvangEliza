package io.github.gamug.evangeliza.data.search.semantic

import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class StorageSpaceTest {
    @get:Rule
    val folder = TemporaryFolder()

    @Test
    fun reportsANonNegativeNumberOfBytesForAnExistingFolder() {
        val bytes = availableBytes(File(folder.root.path))

        assertTrue(bytes >= 0)
    }
}
