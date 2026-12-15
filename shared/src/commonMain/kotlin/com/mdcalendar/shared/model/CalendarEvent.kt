package com.mdcalendar.shared.model

import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone

/**
 * Um evento do calendário. Horários armazenados no fuso local do dispositivo.
 *
 * @param id identificador estável (derivado do nome do arquivo Markdown)
 */
data class CalendarEvent(
    val id: String,
    val title: String,
    val start: LocalDateTime,
    val end: LocalDateTime,
    val location: String? = null,
    val description: String? = null,
    val allDay: Boolean = false,
) {
    companion object {
        fun newId(): String =
            "ev-" + kotlin.time.Clock.System.now().toEpochMilliseconds().toString(16) +
                "-" + randomSuffix()

        private fun randomSuffix(): String {
            val chars = "abcdefghijklmnopqrstuvwxyz0123456789"
            val rnd = kotlin.time.Clock.System.now().toEpochMilliseconds()
            var acc = rnd
            val sb = StringBuilder()
            repeat(6) {
                acc = acc * 31 + 17
                sb.append(chars[(Math.abs(acc.toInt()) % chars.length)])
            }
            return sb.toString()
        }
    }

    fun isValid(): Boolean = title.isNotBlank() && end >= start
}

/** Evento "vago" usado para criação/edição na UI. */
data class EventDraft(
    val existingId: String? = null,
    val title: String = "",
    val startDate: kotlinx.datetime.LocalDate? = null,
    val startTime: String = "09:00",
    val endDate: kotlinx.datetime.LocalDate? = null,
    val endTime: String = "10:00",
    val allDay: Boolean = false,
    val location: String = "",
    val description: String = "",
)

fun timeZoneId(): String = TimeZone.currentSystemDefault().id