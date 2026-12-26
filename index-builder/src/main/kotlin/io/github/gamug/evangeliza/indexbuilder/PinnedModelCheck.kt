package io.github.gamug.evangeliza.indexbuilder

import io.github.gamug.evangeliza.core.hash.Sha256
import io.github.gamug.evangeliza.core.index.IndexIdentity
import io.github.gamug.evangeliza.core.index.PinnedIndexIdentity
import java.io.File

/**
 * Throws [IllegalStateException] unless [modelFile] exists and its SHA-256 is the one in [identity] (adr-020).
 */
internal fun checkPinnedModel(modelFile: File, identity: IndexIdentity = PinnedIndexIdentity.V1) {
    check(modelFile.isFile) { "Model file not found: ${modelFile.path}" }
    val actual = Sha256.hex(Sha256.ofFile(modelFile))
    check(actual == identity.modelSha256) {
        "Model file SHA-256 is $actual, expected ${identity.modelSha256} (adr-020)"
    }
}
