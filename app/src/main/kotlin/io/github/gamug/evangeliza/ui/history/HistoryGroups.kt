package io.github.gamug.evangeliza.ui.history

import io.github.gamug.evangeliza.domain.reading.HistoryEntry
import java.time.Instant
import java.time.ZoneId
import java.time.temporal.ChronoUnit

/** The day groups of the history, newest first (S-06). */
enum class HistoryGroup { TODAY, YESTERDAY, THIS_WEEK, OLDER }

/** The entries of one [group], newest first. */
data class DaySection<T>(val group: HistoryGroup, val entries: List<T>)

/** A day group of the reading history. */
typealias HistorySection = DaySection<HistoryEntry>

private const val WEEK_DAYS = 7L

/**
 * Groups [entries], given newest first, by how many calendar days before [nowMillis] each one happened in [zone]:
 * today, yesterday, 2 to 6 days back and 7 or more. [at] reads the time of an entry. A group without entries is left
 * out.
 */
fun <T> groupByDay(
    entries: List<T>,
    nowMillis: Long,
    zone: ZoneId,
    at: (T) -> Long
): List<DaySection<T>> {
    val today = Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalDate()
    val byGroup = entries.groupBy { entry ->
        val day = Instant.ofEpochMilli(at(entry)).atZone(zone).toLocalDate()
        val daysBack = ChronoUnit.DAYS.between(day, today)
        when {
            // A time after now, from a clock that moved back, counts as today.
            daysBack <= 0 -> HistoryGroup.TODAY

            daysBack == 1L -> HistoryGroup.YESTERDAY

            daysBack < WEEK_DAYS -> HistoryGroup.THIS_WEEK

            else -> HistoryGroup.OLDER
        }
    }
    return HistoryGroup.entries.mapNotNull { group ->
        byGroup[group]?.let { DaySection(group, it) }
    }
}

/** The reading history grouped by the day of each visit. */
fun groupHistory(entries: List<HistoryEntry>, nowMillis: Long, zone: ZoneId): List<HistorySection> =
    groupByDay(entries, nowMillis, zone) { it.visitedAt }
