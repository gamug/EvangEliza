package io.github.gamug.evangeliza.data.keys

import java.security.GeneralSecurityException
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import javax.crypto.SecretKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertThrows
import org.junit.Test

private const val CALLERS = 8
private const val WAIT_SECONDS = 10L

class KeyGuardTest {
    @Test
    fun twoCallersAtOnceGetTheSameKeyAndOneIsCreated() {
        var stored: SecretKey? = null
        val created = AtomicInteger()
        val guard = KeyGuard(
            lookup = { stored },
            create = {
                created.incrementAndGet()
                // Gives the other callers time to race past the lookup.
                Thread.sleep(SLOW_CREATE_MILLIS)
                newAesKey().also { stored = it }
            }
        )
        val start = CountDownLatch(1)
        val pool = Executors.newFixedThreadPool(CALLERS)
        try {
            val results = (1..CALLERS).map {
                pool.submit<SecretKey> {
                    start.await()
                    guard.forEncryption()
                }
            }
            start.countDown()
            val keys = results.map { it.get(WAIT_SECONDS, TimeUnit.SECONDS) }

            assertEquals(1, created.get())
            keys.forEach { assertSame(keys.first(), it) }
        } finally {
            pool.shutdownNow()
        }
    }

    @Test
    fun anExistingKeyIsNotCreatedAgain() {
        val key = newAesKey()
        val guard = KeyGuard(lookup = { key }, create = { error("must not create") })

        assertSame(key, guard.forEncryption())
        assertSame(key, guard.existing())
    }

    @Test
    fun existingFailsWithoutCreatingAKey() {
        val created = AtomicInteger()
        val guard = KeyGuard(
            lookup = { null },
            create = { newAesKey().also { created.incrementAndGet() } }
        )

        assertThrows(GeneralSecurityException::class.java) { guard.existing() }
        assertEquals(0, created.get())
    }

    private companion object {
        const val SLOW_CREATE_MILLIS = 100L
    }
}
