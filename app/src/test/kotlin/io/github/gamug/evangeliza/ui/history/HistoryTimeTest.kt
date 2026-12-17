package io.github.gamug.evangeliza.ui.history

import java.time.LocalDateTime
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HistoryTimeTest {
    private val zone = ZoneId.of("America/Bogota")
    private val visited = LocalDateTime.of(
        2026,
        12,
        12,
        21,
        2
    ).atZone(zone).toInstant().toEpochMilli()

    @Test
    fun todayAndYesterdayShowTheClock() {
        assertEquals("21:02", historyTime(HistoryGroup.TODAY, visited, zone, is24Hour = true))
        assertEquals("21:02", historyTime(HistoryGroup.YESTERDAY, visited, zone, is24Hour = true))
        assertTrue(
            historyTime(HistoryGroup.TODAY, visited, zone, is24Hour = false).startsWith("9:02")
        )
    }

    @Test
    fun olderShowsTheDayAndTheMonth() {
        val text = historyTime(HistoryGroup.OLDER, visited, zone, is24Hour = true)

        assertTrue(text, text.startsWith("12 "))
        assertTrue(text, text.contains("dic", ignoreCase = true))
    }

    @Test
    fun thisWeekShowsTheWeekdayAndSpeaksItInFull() {
        val short = historyTime(HistoryGroup.THIS_WEEK, visited, zone, is24Hour = true)
        val spoken = historyTimeSpoken(HistoryGroup.THIS_WEEK, visited, zone, is24Hour = true)

        assertTrue(short, short.startsWith("s"))
        assertEquals("sábado", spoken)
    }
}
