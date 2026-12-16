package io.github.gamug.evangeliza

import io.github.gamug.evangeliza.data.DefaultDispatcherProvider
import io.github.gamug.evangeliza.domain.RedactingLogger
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class DefaultAppContainerTest {
    private val container = DefaultAppContainer()

    @Test
    fun wiresDefaultDispatcherProvider() {
        assertTrue(container.dispatchers is DefaultDispatcherProvider)
    }

    @Test
    fun wiresRedactingLogger() {
        assertTrue(container.logger is RedactingLogger)
    }

    @Test
    fun returnsSameInstancesOnEachRead() {
        assertSame(container.dispatchers, container.dispatchers)
        assertSame(container.logger, container.logger)
    }
}
