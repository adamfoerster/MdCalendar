package com.adamfoerster.mdcalendar.core.domain

import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate

enum class Frequency { DAILY, WEEKLY, MONTHLY, YEARLY }

/** When a series stops. */
sealed interface RecurrenceEnd {
    data object Never : RecurrenceEnd

    /** The last date that may have an occurrence (inclusive). */
    data class Until(val date: LocalDate) : RecurrenceEnd

    /** The number of rule dates, excluded ones included. */
    data class Count(val times: Int) : RecurrenceEnd
}

/**
 * A repeat rule. [weekdays] holds the days of a weekly rule, or the one weekday of a monthly rule by weekday.
 * [monthWeek] is only for monthly rules: null = the start's day number, 1..5 = that weekday of the month, -1 = the last one.
 */
data class Recurrence(
    val frequency: Frequency,
    val interval: Int = 1,
    val weekdays: Set<DayOfWeek> = emptySet(),
    val monthWeek: Int? = null,
    val weekStart: DayOfWeek = DayOfWeek.MONDAY,
    val end: RecurrenceEnd = RecurrenceEnd.Never,
)
