package io.github.gamug.evangeliza.data.download

import java.io.File

private const val DIRECTORY = "vectors"

/**
 * Data layer: where downloaded indexes live. The folder is outside `filesDir/search`, so the bundled-asset installer
 * never deletes it.
 */
internal class VectorFileLayout(root: File) {
    val dir = File(root, DIRECTORY)

    fun finalFile(code: String): File = File(dir, "$code.vec")

    fun partFile(code: String): File = File(dir, "$code.vec.part")
}
