package com.mdcalendar.shared.util

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime

/** Utilidades de formatação de datas para a UI (pt-BR). */
object DateFormats {
    private val monthNames = listOf(
        "Janeiro", "Fevereiro", "Março", "Abril", "Maio", "Junho",
        "Julho", "Agosto", "Setembro", "Outubro", "Novembro", "Dezembro",
    )
    private val weekdayNames = listOf(
        "Domingo", "Segunda", "Terça", "Quarta", "Quinta", "Sexta", "Sábado",
    )
    private val weekdayShort = listOf("Dom", "Seg", "Ter", "Qua", "Qui", "Sex", "Sáb")

    fun monthTitle(year: Int, month: Int): String =
        "${monthNames[(month - 1) % 12]} de $year"

    fun monthAbbr(month: Int): String =
        monthNames[(month - 1) % 12].take(3)

    fun dayOfWeekShort(date: LocalDate): String = weekdayShort[date.dayOfWeek.isoDayNumber % 7]

    fun fullDate(date: LocalDate): String {
        val d = "%02d".format(date.dayOfMonth)
        return "$d de ${monthNames[(date.monthNumber - 1) % 12]} de ${date.year}"
    }

    fun time(dateTime: LocalDateTime): String =
        "%02d:%02d".format(dateTime.hour, dateTime.minute)

    /** Converte LocalDateTime local do dispositivo para UTC "yyyy-MM-ddTHH:mm:ssZ". */
    fun toUtcIso(dateTime: LocalDateTime): String =
        dateTime.toInstant(TimeZone.currentSystemDefault()).toString()
}
