package com.adamfoerster.mdcalendar.feature.search

import com.adamfoerster.mdcalendar.core.domain.CalendarEvent
import com.adamfoerster.mdcalendar.core.domain.EventCategory
import com.adamfoerster.mdcalendar.core.domain.datetime.minusDays
import com.adamfoerster.mdcalendar.core.domain.datetime.plusDays
import com.adamfoerster.mdcalendar.core.i18n.DateFormats
import com.adamfoerster.mdcalendar.core.i18n.Strings
import com.adamfoerster.mdcalendar.core.i18n.fill
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.isoDayNumber

private const val PART_SEPARATOR = " · "

/** "6 results in titles, places, notes and calendars". */
fun resultCaption(n: Int, strings: Strings): String =
    if (n == 1) strings.search.resultsOne else strings.search.resultsN.fill("n" to n)

/** "Today · 19:00 · Family": the day, the start (or "All day") and the calendar, when it has one. */
fun phoneSubtitle(event: CalendarEvent, today: LocalDate, strings: Strings): String =
    listOfNotNull(
        dayLabel(event.start.date, today, strings, long = false),
        startLabel(event, strings),
        categoryLabel(event.category, strings),
    ).joinToString(PART_SEPARATOR)

/**
 * "Thursday · 15:00 – 16:00 · Work · Room 4": the long weekday, the whole range, the calendar and the place. The place is left out
 * when the excerpt of [hit] already shows it.
 */
fun desktopSubtitle(hit: SearchHit, today: LocalDate, strings: Strings): String {
    val event = hit.event
    val place = event.location?.takeIf { it.isNotBlank() && hit.snippet?.field != SnippetField.LOCATION }
    return listOfNotNull(
        dayLabel(event.start.date, today, strings, long = true),
        rangeLabel(event, strings),
        categoryLabel(event.category, strings),
        place,
    ).joinToString(PART_SEPARATOR)
}

private fun dayLabel(date: LocalDate, today: LocalDate, strings: Strings, long: Boolean): String {
    val common = strings.common
    return when {
        date == today -> common.today
        date == today.plusDays(1) -> strings.search.tomorrow
        date == today.minusDays(1) -> strings.search.yesterday
        date.year == today.year -> weekdayName(date.dayOfWeek, strings, long)
        else -> DateFormats.shortDateWithYear(common, date)
    }
}

private fun weekdayName(day: DayOfWeek, strings: Strings, long: Boolean): String {
    val names = if (long) strings.common.weekdaysLong else strings.common.weekdaysShort
    return names[day.isoDayNumber - 1]
}

private fun startLabel(event: CalendarEvent, strings: Strings): String =
    if (event.allDay) strings.calendar.allDay else DateFormats.time(event.start)

private fun rangeLabel(event: CalendarEvent, strings: Strings): String =
    if (event.allDay) {
        strings.calendar.allDay
    } else {
        strings.common.rangePattern.fill("from" to DateFormats.time(event.start), "to" to DateFormats.time(event.end))
    }

private fun categoryLabel(category: EventCategory?, strings: Strings): String? = category?.let { strings.category.of(it) }
