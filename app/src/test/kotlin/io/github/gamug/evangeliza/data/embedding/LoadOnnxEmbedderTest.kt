package io.github.gamug.evangeliza.data.embedding

import java.io.File
import java.io.FileNotFoundException
import java.util.concurrent.Executors
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class LoadOnnxEmbedderTest {
    @get:Rule
    val folder = TemporaryFolder()

    private fun withExecutor(block: (kotlinx.coroutines.CoroutineDispatcher) -> Unit) {
        val executor = Executors.newSingleThreadExecutor { Thread(it, "loader-test-thread") }
        try {
            block(executor.asCoroutineDispatcher())
        } finally {
            executor.shutdownNow()
        }
    }

    @Test
    fun failsWithMissingForAbsentFile() {
        withExecutor { dispatcher ->
            val absent = File(folder.root, "absent.onnx")
            var failure: FileNotFoundException? = null
            try {
                runBlocking { loadOnnxEmbedder(absent, dispatcher) { FakeEncoderSession() } }
            } catch (e: FileNotFoundException) {
                failure = e
            }
            assertTrue(checkNotNull(failure).message.orEmpty().startsWith("MISSING: model at "))
        }
    }

    @Test
    fun opensTheSessionOnTheGivenDispatcher() {
        withExecutor { dispatcher ->
            val model = folder.newFile("model.onnx")
            val session = FakeEncoderSession()
            var openThread: String? = null
            runBlocking {
                loadOnnxEmbedder(model, dispatcher) {
                    openThread = Thread.currentThread().name
                    session
                }
            }
            assertTrue(checkNotNull(openThread).startsWith("loader-test-thread"))
        }
    }

    @Test
    fun passesTheModelFileToTheOpener() {
        withExecutor { dispatcher ->
            val model = folder.newFile("model.onnx")
            var opened: File? = null
            runBlocking {
                loadOnnxEmbedder(model, dispatcher) {
                    opened = it
                    FakeEncoderSession()
                }
            }
            assertSame(model, opened)
        }
    }
}
