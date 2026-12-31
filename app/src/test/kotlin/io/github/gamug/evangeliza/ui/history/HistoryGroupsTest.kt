package io.github.gamug.evangeliza.ui.history

import io.github.gamug.evangeliza.domain.reading.ChapterRef
import io.github.gamug.evangeliza.domain.reading.HistoryEntry
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Test

class HistoryGroupsTest {
    private val bogota = ZoneId.of("America/Bogota")
    private val madrid = ZoneId.of("Europe/Madrid")

    private fun at(zone: ZoneId, month: Int, day: Int, hour: Int = 12, minute: Int = 0) =
        LocalDateTime.of(2026, month, day, hour, minute).atZone(zone).toInstant().toEpochMilli()

    private fun entry(visitedAt: Long, chapter: Int = 1) = HistoryEntry(
        ref = ChapterRef(1, chapter),
        verse = null,
        bookName = "Libro",
        visitedAt = visitedAt,
        snippet = "Frase inventada"
    )

    private fun groups(now: Long, zone: ZoneId, vararg visited: Long) =
        groupHistory(visited.mapIndexed { i, at -> entry(at, i + 1) }, now, zone)
            .associate { it.group to it.entries.map { e -> e.ref.chapter } }

    @Test
    fun theLastSecondBeforeMidnightIsYesterdayAndMidnightIsToday() {
        val now = at(bogota, 12, 17, hour = 8)
        val beforeMidnight = at(bogota, 12, 16, hour = 23, minute = 59)
        val midnight = at(bogota, 12, 17, hour = 0)

        val result = groups(now, bogota, midnight, beforeMidnight)

        assertEquals(
            mapOf(HistoryGroup.TODAY to listOf(1), HistoryGroup.YESTERDAY to listOf(2)),
            result
        )
    }

    @Test
    fun yesterdayIsFoundAcrossTheEndOfAMonth() {
        val now = at(bogota, 12, 1, hour = 9)
        val lastDay = at(bogota, 11, 30, hour = 22)

        assertEquals(
            mapOf(HistoryGroup.YESTERDAY to listOf(1)),
            groups(now, bogota, lastDay)
        )
    }

    @Test
    fun sixDaysBackIsThisWeekAndSevenIsOlder() {
        val now = at(bogota, 12, 17)
        val sixBack = at(bogota, 12, 11, hour = 0)
        val twoBack = at(bogota, 12, 15, hour = 23)
        val sevenBack = at(bogota, 12, 10, hour = 23, minute = 59)

        val result = groups(now, bogota, twoBack, sixBack, sevenBack)

        assertEquals(
            mapOf(HistoryGroup.THIS_WEEK to listOf(1, 2), HistoryGroup.OLDER to listOf(3)),
            result
        )
    }

    @Test
    fun theZoneDecidesTheDay() {
        // 02:00 UTC on the 17th is still the 16th in Bogota and already the 17th in Madrid.
        val visited = LocalDateTime.of(2026, 12, 17, 2, 0).toInstant(ZoneOffset.UTC).toEpochMilli()
        val now = LocalDateTime.of(2026, 12, 17, 15, 0).toInstant(ZoneOffset.UTC).toEpochMilli()

        assertEquals(mapOf(HistoryGroup.YESTERDAY to listOf(1)), groups(now, bogota, visited))
        assertEquals(mapOf(HistoryGroup.TODAY to listOf(1)), groups(now, madrid, visited))
    }

    @Test
    fun aVisitAfterNowCountsAsToday() {
        val now = at(bogota, 12, 17, hour = 8)

        assertEquals(
            mapOf(HistoryGroup.TODAY to listOf(1)),
            groups(now, bogota, now + 3_600_000L)
        )
    }

    @Test
    fun groupsComeInOrderAndKeepTheOrderOfTheEntries() {
        val now = at(bogota, 12, 17)

        val sections = groupHistory(
            listOf(
                entry(at(bogota, 1, 1), chapter = 1),
                entry(at(bogota, 12, 17, hour = 11), chapter = 2),
                entry(at(bogota, 12, 17, hour = 10), chapter = 3)
            ),
            now,
            bogota
        )

        assertEquals(listOf(HistoryGroup.TODAY, HistoryGroup.OLDER), sections.map { it.group })
        assertEquals(listOf(2, 3), sections.first().entries.map { it.ref.chapter })
    }

    @Test
    fun noEntriesGiveNoGroups() {
        assertEquals(emptyList<HistorySection>(), groupHistory(emptyList(), 0L, bogota))
    }

    @Test
    fun anyKindOfEntryIsGroupedByTheTimeThatTheCallerReads() {
        val now = at(bogota, 12, 17)
        val chats = listOf(
            "a" to at(bogota, 12, 17, hour = 9),
            "b" to at(bogota, 12, 16, hour = 9),
            "c" to at(bogota, 12, 14, hour = 9),
            "d" to at(bogota, 11, 1)
        )

        val sections: List<DaySection<Pair<String, Long>>> =
            groupByDay(chats, now, bogota) { it.second }

        assertEquals(HistoryGroup.entries, sections.map { it.group })
        assertEquals(listOf("a", "b", "c", "d"), sections.map { it.entries.single().first })
    }
}
