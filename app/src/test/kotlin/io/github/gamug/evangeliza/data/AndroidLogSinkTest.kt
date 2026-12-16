package io.github.gamug.evangeliza.data

import android.util.Log
import io.github.gamug.evangeliza.domain.LogLevel
import org.junit.Assert.assertEquals
import org.junit.Test

class AndroidLogSinkTest {
    private val writes = mutableListOf<Triple<Int, String, String>>()
    private val sink =
        AndroidLogSink { priority, tag, text -> writes.add(Triple(priority, tag, text)) }

    @Test
    fun mapsEachLevelToAndroidPriority() {
        LogLevel.entries.forEach { sink.write(it, "T", "m") }
        val expected = listOf(Log.DEBUG, Log.INFO, Log.WARN, Log.ERROR)
        assertEquals(listOf(3, 4, 5, 6), expected)
        assertEquals(expected, writes.map { it.first })
    }

    @Test
    fun passesTagAndTextUnchanged() {
        sink.write(LogLevel.INFO, "Tag", "some text")
        assertEquals(Triple(Log.INFO, "Tag", "some text"), writes.single())
    }
}
