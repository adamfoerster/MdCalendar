package com.adamfoerster.mdcalendar.core.i18n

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

    fun time(dateTime: LocalDateTime): String =
        dateTime.hour.toString().padStart(2, '0') + ":" + dateTime.minute.toString().padStart(2, '0')
}
