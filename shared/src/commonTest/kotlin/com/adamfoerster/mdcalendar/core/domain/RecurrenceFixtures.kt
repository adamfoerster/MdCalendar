package com.adamfoerster.mdcalendar.core.domain

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime

/** Series used by the recurrence tests. 2026-12-21 is a Monday. */
object RecurrenceFixtures {
    fun d(y: Int, m: Int, day: Int) = LocalDate(y, m, day)

    /** A one-hour timed series starting on [date] at 09:00. */
    fun series(
        date: LocalDate,
        recurrence: Recurrence,
        exDates: Set<LocalDate> = emptySet(),
        id: String = "s",
        title: String = "Series",
    ) = CalendarEvent(
        id = id,
        title = title,
        start = LocalDateTime(date.year, date.monthNumber, date.day, 9, 0),
        end = LocalDateTime(date.year, date.monthNumber, date.day, 10, 0),
        recurrence = recurrence,
        exDates = exDates,
    )

    fun daily(end: RecurrenceEnd = RecurrenceEnd.Never, interval: Int = 1) =
        Recurrence(Frequency.DAILY, interval = interval, end = end)
}
