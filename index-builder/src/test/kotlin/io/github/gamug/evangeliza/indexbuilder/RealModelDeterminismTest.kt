package io.github.gamug.evangeliza.indexbuilder

import io.github.gamug.evangeliza.core.hash.Sha256
import io.github.gamug.evangeliza.core.index.PinnedIndexIdentity
import io.github.gamug.evangeliza.core.tokenizer.E5TokenizerLoader
import java.io.File
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Local only (`:index-builder:indexDeterminism`), never part of CI or the gate: it needs the real model (adr-020).
 * Rule A (adr-019): two builds on this machine must be identical. Against the stored hash of the invented excerpt the
 * result must be exact, or within [IndexTolerance] of the stored reference file. If no hash is stored yet, the test
 * prints the hash and skips the comparison. With `-Pevangeliza.excerptOut=<file>` it also writes the excerpt, to
 * re-baseline the stored reference after a model change.
 */
class RealModelDeterminismTest {
    private val modelDir = File(requireNotNull(System.getProperty("evangeliza.modelDir")))

    private fun resource(name: String): ByteArray? =
        RealModelDeterminismTest::class.java.getResourceAsStream("/determinism/$name")?.use {
            it.readBytes()
        }

    private fun buildOnce(): ByteArray {
        val modelFile = File(modelDir, MODEL_FILE_NAME)
        check(modelFile.isFile) { "MISSING: ${modelFile.path}" }
        val modelHash = Sha256.hex(Sha256.ofFile(modelFile))
        check(modelHash == PinnedIndexIdentity.MODEL_SHA256) {
            "Model SHA-256 is $modelHash, expected the adr-020 value"
        }
        val tokenizer = E5TokenizerLoader.fromModelDir(modelDir)
        return OrtJvmEncoderSession.open(modelFile).use { session ->
            buildExcerpt({ tokenizer.encode(it) }, session)
        }
    }

    @Test
    fun twoBuildsAreIdenticalAndMatchTheStoredResult() {
        val first = buildOnce()
        val second = buildOnce()
        assertArrayEquals("two builds on this machine differ", first, second)
        val hash = Sha256.hex(Sha256.digest(first))
        println("real-model excerpt hash: $hash (${first.size} bytes)")
        System.getProperty("evangeliza.excerptOut")?.let { path ->
            File(path).writeBytes(first)
            println("Wrote the excerpt to $path (the new excerpt-real-model.vec)")
        }
        val stored = resource("excerpt-real-model.sha256")?.toString(Charsets.UTF_8)?.trim()
        if (stored == null) {
            println("No stored excerpt-real-model.sha256: comparison skipped")
            return
        }
        if (stored == hash) {
            println("Matches the stored hash exactly")
            return
        }
        val reference =
            checkNotNull(resource("excerpt-real-model.vec")) {
                "Hash $hash differs from the stored $stored and there is no excerpt-real-model.vec to compare with"
            }
        assertTrue(
            "Differs from the stored reference by more than the tolerance",
            IndexTolerance.within(reference, first)
        )
        println("Within tolerance of the stored reference file (not exact)")
    }
}
