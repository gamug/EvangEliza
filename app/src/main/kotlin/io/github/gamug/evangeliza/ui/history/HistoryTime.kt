package io.github.gamug.evangeliza.ui.history

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val Spanish: Locale = Locale.forLanguageTag("es-419")

private fun format(pattern: String, millis: Long, zone: ZoneId): String =
    DateTimeFormatter.ofPattern(pattern, Spanish).format(Instant.ofEpochMilli(millis).atZone(zone))

private fun clockPattern(is24Hour: Boolean) = if (is24Hour) "H:mm" else "h:mm a"

/** The short time of a row: the clock for today and yesterday, the weekday, or day and month. */
fun historyTime(group: HistoryGroup, millis: Long, zone: ZoneId, is24Hour: Boolean): String =
    when (group) {
        HistoryGroup.TODAY, HistoryGroup.YESTERDAY ->
            format(clockPattern(is24Hour), millis, zone)

        HistoryGroup.THIS_WEEK -> format("EEE", millis, zone)

        HistoryGroup.OLDER -> format("d MMM", millis, zone)
    }

/** The time of a row as a screen reader says it: the weekday and the month in full. */
fun historyTimeSpoken(group: HistoryGroup, millis: Long, zone: ZoneId, is24Hour: Boolean): String =
    when (group) {
        HistoryGroup.TODAY, HistoryGroup.YESTERDAY ->
            format(clockPattern(is24Hour), millis, zone)

        HistoryGroup.THIS_WEEK -> format("EEEE", millis, zone)

        HistoryGroup.OLDER -> format("d MMMM", millis, zone)
    }
