package com.adamfoerster.mdcalendar.feature.calendar

import com.adamfoerster.mdcalendar.core.data.markdown.MarkdownCodec
import com.adamfoerster.mdcalendar.core.domain.CalendarEvent
import com.adamfoerster.mdcalendar.core.domain.datetime.plusDays
import com.adamfoerster.mdcalendar.core.i18n.CommonStrings
import com.adamfoerster.mdcalendar.core.i18n.DateFormats
import com.adamfoerster.mdcalendar.core.i18n.Strings
import com.adamfoerster.mdcalendar.core.i18n.fill
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil
import kotlinx.datetime.isoDayNumber

private const val MINUTES_PER_HOUR = 60
private const val MINUTES_PER_DAY = 1440

/** "Terça" for another day, "Terça · Hoje" on today (the caller uppercases it for display). */
fun dayEyebrow(common: CommonStrings, date: LocalDate, today: LocalDate): String {
    val weekday = common.weekdaysLong[date.dayOfWeek.isoDayNumber - 1]
    return if (date == today) "$weekday · ${common.today}" else weekday
}

/**
 * The "when" of an event as (date line, time line). An all-day event shows its day or range and the all-day label; a timed one
 * shows its day or range and "19:00 – 20:00 · 1 h" (just the start when it has no length).
 */
fun eventWhen(event: CalendarEvent, strings: Strings): Pair<String, String> {
    val common = strings.common
    val first = event.start.date
    val midnightEnd = event.end > event.start && event.end.hour == 0 && event.end.minute == 0
    val last = when {
        event.allDay || midnightEnd -> event.end.date.plusDays(-1)
        else -> event.end.date
    }.let { if (it < first) first else it }
    val dateLine = if (last == first) {
        DateFormats.fullDayHeading(common, first)
    } else {
        DateFormats.weekRange(common, first, last, withYear = true)
    }
    if (event.allDay) return dateLine to strings.calendar.allDay
    val start = DateFormats.time(event.start)
    if (event.end <= event.start) return dateLine to start
    val minutes = first.daysUntil(event.end.date) * MINUTES_PER_DAY +
        (event.end.hour * MINUTES_PER_HOUR + event.end.minute) - (event.start.hour * MINUTES_PER_HOUR + event.start.minute)
    val range = common.rangePattern.fill("from" to start, "to" to DateFormats.time(event.end))
    return dateLine to "$range · ${formatDuration(minutes, strings)}"
}

/** "30 min", "1 h", "1 h 30 min". */
fun formatDuration(minutes: Int, strings: Strings): String {
    val t = strings.event
    val hours = minutes / MINUTES_PER_HOUR
    val rest = minutes % MINUTES_PER_HOUR
    return when {
        hours == 0 -> t.durationMinutes.fill("m" to rest)
        rest == 0 -> t.durationHours.fill("h" to hours)
        else -> t.durationHoursMinutes.fill("h" to hours, "m" to rest)
    }
}

/** The name of the note the app writes for [event]. */
fun eventFileName(event: CalendarEvent): String = MarkdownCodec.fileNameFor(event)

/** The frontmatter lines the app writes for [event] (between the `---` fences), unknown keys included. */
fun eventFrontmatter(event: CalendarEvent): List<String> =
    MarkdownCodec.encode(event).lines().drop(1).takeWhile { it != "---" }
