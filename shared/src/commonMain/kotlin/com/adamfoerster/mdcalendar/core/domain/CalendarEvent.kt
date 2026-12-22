package com.adamfoerster.mdcalendar.core.domain

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime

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
    val category: EventCategory? = null,
    /** Frontmatter lines this app does not understand, written back verbatim. */
    val extraFrontmatter: List<String> = emptyList(),
    /** The repeat rule of a series (a note with an `rrule` this app can expand), or null. */
    val recurrence: Recurrence? = null,
    /** Dates of the series that do not happen (`exdate`). */
    val exDates: Set<LocalDate> = emptySet(),
    /** The rule date of a copy produced by expanding a series; always null on a note, so such a copy is never saved. */
    val occurrence: LocalDate? = null,
) {
    /** The note has an `rrule` this app cannot expand: only its first date shows. */
    val hasUnsupportedRule: Boolean
        get() = recurrence == null && extraFrontmatter.any { it.substringBefore(':', "").trimEnd().equals("rrule", ignoreCase = true) }

    fun isValid(): Boolean = title.isNotBlank() && end >= start

    companion object {
        private const val ALPHABET = "abcdefghijklmnopqrstuvwxyz0123456789"

        /** Novo id: milissegundos em hex + sufixo aleatório (dois ids no mesmo ms não colidem). */
        fun newId(): String {
            val millis = kotlin.time.Clock.System.now().toEpochMilliseconds()
            val suffix = buildString { repeat(6) { append(ALPHABET[kotlin.random.Random.nextInt(ALPHABET.length)]) } }
            return "ev-" + millis.toString(16) + "-" + suffix
        }
    }
}
