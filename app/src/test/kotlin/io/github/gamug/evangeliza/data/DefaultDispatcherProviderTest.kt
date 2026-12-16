package io.github.gamug.evangeliza.data

import io.github.gamug.evangeliza.testing.MainDispatcherRule
import kotlinx.coroutines.Dispatchers
import org.junit.Assert.assertSame
import org.junit.Rule
import org.junit.Test

class DefaultDispatcherProviderTest {
    @get:Rule
    val mainRule = MainDispatcherRule()

    private val provider = DefaultDispatcherProvider()

    @Test
    fun ioIsDispatchersIo() {
        assertSame(Dispatchers.IO, provider.io)
    }

    @Test
    fun defaultIsDispatchersDefault() {
        assertSame(Dispatchers.Default, provider.default)
    }

    @Test
    fun mainIsDispatchersMain() {
        assertSame(Dispatchers.Main, provider.main)
    }
}
