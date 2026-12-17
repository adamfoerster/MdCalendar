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

    /** "15/12/2026" (PT, ES) or "12/15/2026" (EN): all digits, zero padded, for the editor's date fields. */
    fun numericDate(common: CommonStrings, date: LocalDate): String =
        common.numericDatePattern.fill(
            "day" to date.day.toString().padStart(2, '0'),
            "month" to date.monthNumber.toString().padStart(2, '0'),
            "year" to date.year.toString().padStart(4, '0'),
        )

    /** "Tuesday, December 15" (no zero padding). */
    fun dayHeading(common: CommonStrings, date: LocalDate): String =
        common.dayHeadingPattern.fill(
            "weekday" to common.weekdaysLong[date.dayOfWeek.isoDayNumber - 1],
            "month" to common.monthsInSentence[(date.monthNumber - 1) % 12],
            "day" to date.day,
        )

    /** "December 15" / "15 de dezembro". */
    fun dayMonth(common: CommonStrings, date: LocalDate): String =
        common.dayMonthPattern.fill("month" to common.monthsInSentence[(date.monthNumber - 1) % 12], "day" to date.day)

    /** "Tuesday, December 15, 2026" / "Terça, 15 de dezembro de 2026". */
    fun fullDayHeading(common: CommonStrings, date: LocalDate): String =
        common.fullDayHeadingPattern.fill(
            "weekday" to common.weekdaysLong[date.dayOfWeek.isoDayNumber - 1],
            "month" to common.monthsInSentence[(date.monthNumber - 1) % 12],
            "day" to date.day,
            "year" to date.year,
        )

    /** "13 – 19 dez" / "Dec 13 – 19, 2026": a week, with the year when [withYear]. */
    fun weekRange(common: CommonStrings, from: LocalDate, to: LocalDate, withYear: Boolean): String {
        val sameMonth = from.year == to.year && from.monthNumber == to.monthNumber
        val range = if (sameMonth) {
            common.weekRangeSameMonth.fill(
                "from" to from.day, "to" to to.day, "month" to common.monthsShort[(from.monthNumber - 1) % 12],
            )
        } else {
            val a = shortDate(common, from)
            val b = shortDate(common, to)
            if (withYear && from.year != to.year) {
                return common.rangePattern.fill(
                    "from" to common.withYearPattern.fill("date" to a, "year" to from.year),
                    "to" to common.withYearPattern.fill("date" to b, "year" to to.year),
                )
            }
            common.rangePattern.fill("from" to a, "to" to b)
        }
        return if (withYear) common.withYearPattern.fill("date" to range, "year" to to.year) else range
    }

    /** "Jan 1, 2027" / "1 jan 2027": the short date with its year. */
    fun shortDateWithYear(common: CommonStrings, date: LocalDate): String =
        common.withYearPattern.fill("date" to shortDate(common, date), "year" to date.year)

    /** "Domingo, 13": the weekday and the day of the month. */
    fun weekdayDay(common: CommonStrings, date: LocalDate): String =
        common.weekdayDayPattern.fill("weekday" to common.weekdaysLong[date.dayOfWeek.isoDayNumber - 1], "day" to date.day)

    private fun shortDate(common: CommonStrings, date: LocalDate): String =
        common.shortDatePattern.fill("day" to date.day, "month" to common.monthsShort[(date.monthNumber - 1) % 12])

    /** Rotates a Monday-first list so it starts at [firstDay]. */
    fun weekdayLabels(mondayFirst: List<String>, firstDay: DayOfWeek): List<String> {
        val start = firstDay.isoDayNumber - 1
        return mondayFirst.drop(start) + mondayFirst.take(start)
    }

    fun time(dateTime: LocalDateTime): String =
        dateTime.hour.toString().padStart(2, '0') + ":" + dateTime.minute.toString().padStart(2, '0')
}
