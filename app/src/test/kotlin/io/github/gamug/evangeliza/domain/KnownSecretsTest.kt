package io.github.gamug.evangeliza.domain

import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

private const val THREADS = 16
private const val PER_THREAD = 200
private const val WAIT_SECONDS = 30L

class KnownSecretsTest {
    private val secrets = KnownSecrets()

    private fun values() = secrets.snapshot().map { it.reveal() }

    @Test
    fun startsEmpty() {
        assertTrue(secrets.snapshot().isEmpty())
    }

    @Test
    fun aRegisteredSecretIsInTheSnapshot() {
        secrets.register(Secret("fake-key-one"))

        assertEquals(listOf("fake-key-one"), values())
    }

    @Test
    fun blankSecretsAreIgnored() {
        secrets.register(Secret(""))
        secrets.register(Secret("   "))

        assertTrue(secrets.snapshot().isEmpty())
    }

    @Test
    fun theSameValueIsKeptOnce() {
        secrets.register(Secret("fake-key-one"))
        secrets.register(Secret("fake-key-one"))

        assertEquals(1, secrets.snapshot().size)
    }

    @Test
    fun aReplacedKeyStaysRegistered() {
        secrets.register(Secret("fake-key-old"))
        secrets.register(Secret("fake-key-new"))

        assertEquals(setOf("fake-key-old", "fake-key-new"), values().toSet())
    }

    @Test
    fun aSnapshotDoesNotChangeWhenSomethingIsRegisteredLater() {
        secrets.register(Secret("fake-key-one"))
        val before = secrets.snapshot()

        secrets.register(Secret("fake-key-two"))

        assertEquals(1, before.size)
    }

    @Test
    fun registeringFromManyThreadsLosesNothing() {
        val start = CountDownLatch(1)
        val pool = Executors.newFixedThreadPool(THREADS)
        try {
            val jobs = (0 until THREADS).map { thread ->
                pool.submit {
                    start.await()
                    repeat(PER_THREAD) { n -> secrets.register(Secret("fake-key-$thread-$n")) }
                }
            }
            start.countDown()
            jobs.forEach { it.get(WAIT_SECONDS, TimeUnit.SECONDS) }
        } finally {
            pool.shutdownNow()
        }

        assertEquals(THREADS * PER_THREAD, values().toSet().size)
    }
}
