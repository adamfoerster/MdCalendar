package com.adamfoerster.mdcalendar.core.i18n

import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.isoDayNumber

/** Formatação de datas para a UI, no idioma de [CommonStrings]. */
object DateFormats {
    fun monthTitle(common: CommonStrings, year: Int, month: Int): String =
        common.monthTitlePattern.fill("month" to common.months[(month - 1) % 12], "year" to year)

    fun dayOfWeekShort(common: CommonStrings, date: LocalDate): String =
        common.weekdaysShort[date.dayOfWeek.isoDayNumber - 1]

    fun fullDate(common: CommonStrings, date: LocalDate): String =
        common.fullDatePattern.fill(
            "day" to date.day.toString().padStart(2, '0'),
            "month" to common.months[(date.monthNumber - 1) % 12],
            "year" to date.year,
        )

    /** "Tuesday, December 15" (no zero padding). */
    fun dayHeading(common: CommonStrings, date: LocalDate): String =
        common.dayHeadingPattern.fill(
            "weekday" to common.weekdaysLong[date.dayOfWeek.isoDayNumber - 1],
            "month" to common.monthsInSentence[(date.monthNumber - 1) % 12],
            "day" to date.day,
        )

    /** Rotates a Monday-first list so it starts at [firstDay]. */
    fun weekdayLabels(mondayFirst: List<String>, firstDay: DayOfWeek): List<String> {
        val start = firstDay.isoDayNumber - 1
        return mondayFirst.drop(start) + mondayFirst.take(start)
    }

    fun time(dateTime: LocalDateTime): String =
        dateTime.hour.toString().padStart(2, '0') + ":" + dateTime.minute.toString().padStart(2, '0')
}
