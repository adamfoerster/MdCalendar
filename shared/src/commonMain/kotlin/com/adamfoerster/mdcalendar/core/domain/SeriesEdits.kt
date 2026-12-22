package com.adamfoerster.mdcalendar.core.domain

import com.adamfoerster.mdcalendar.core.domain.datetime.minusDays
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import kotlinx.datetime.LocalDate

/** What an edit or a delete of a repeating event applies to. */
enum class EditScope { THIS, FOLLOWING, ALL }

/**
 * The changes to a series. `series` is always the note itself, `date` the rule date of the occurrence the user picked.
 * The two that write two notes remove the new one again when the second write fails, and throw.
 */
object SeriesEdits {
    private const val RECURRENCE_ID = "recurrence-id"

    /** "This event only": [edited] becomes a note of its own and the series skips [date]. */
    suspend fun detach(
        repository: CalendarRepository,
        series: CalendarEvent,
        date: LocalDate,
        edited: CalendarEvent,
    ): CalendarEvent {
        val alone = edited.copy(
            id = "",
            recurrence = null,
            exDates = emptySet(),
            occurrence = null,
            extraFrontmatter = edited.extraFrontmatter.without("rrule", "exdate", RECURRENCE_ID) + "$RECURRENCE_ID: $date",
        )
        return writeBoth(repository, alone) { saveOrDelete(repository, series.copy(exDates = series.exDates + date)) }
    }

    /** "This and following": [edited] starts a new series (or a single event) and the old one ends the day before [date]. */
    suspend fun split(
        repository: CalendarRepository,
        series: CalendarEvent,
        date: LocalDate,
        edited: CalendarEvent,
    ): CalendarEvent {
        var rule = edited.recurrence
        val end = rule?.end
        // An untouched "after N times" counts the whole series, so the new part gets what is left.
        if (end is RecurrenceEnd.Count && end == series.recurrence?.end) {
            rule = rule?.copy(end = RecurrenceEnd.Count(maxOf(1, end.times - ruleDatesBefore(series, date))))
        }
        val next = edited.copy(
            id = "",
            recurrence = rule,
            exDates = if (rule == null) emptySet() else series.exDates.filter { it >= date }.toSet(),
            occurrence = null,
            extraFrontmatter = edited.extraFrontmatter.without("uid", RECURRENCE_ID),
        )
        return writeBoth(repository, next) { saveOrDelete(repository, ended(series, date)) }
    }

    /** Deletes one date; the note goes when no date is left. */
    suspend fun skip(repository: CalendarRepository, series: CalendarEvent, date: LocalDate) {
        saveOrDelete(repository, series.copy(exDates = series.exDates + date))
    }

    /** Deletes [date] and everything after it. */
    suspend fun endBefore(repository: CalendarRepository, series: CalendarEvent, date: LocalDate) {
        if (hasEarlierOccurrence(series, date)) repository.saveEvent(ended(series, date)) else repository.deleteEvent(series)
    }

    /** A date of the series is visible before [date] (otherwise "this and following" is the same as "all"). */
    fun hasEarlierOccurrence(series: CalendarEvent, date: LocalDate): Boolean = firstDate(series)?.let { it < date } == true

    private fun ended(series: CalendarEvent, date: LocalDate) = series.copy(
        recurrence = series.recurrence?.copy(end = RecurrenceEnd.Until(date.minusDays(1))),
        exDates = series.exDates.filter { it < date }.toSet(),
    )

    /** A series with no date left could not be reached in the app: its note goes instead. */
    private suspend fun saveOrDelete(repository: CalendarRepository, series: CalendarEvent) {
        if (firstDate(series) == null) repository.deleteEvent(series) else repository.saveEvent(series)
    }

    private suspend fun writeBoth(
        repository: CalendarRepository,
        new: CalendarEvent,
        updateOld: suspend () -> Unit,
    ): CalendarEvent {
        val saved = repository.saveEvent(new)
        try {
            updateOld()
        } catch (e: Throwable) {
            withContext(NonCancellable) { runCatching { repository.deleteEvent(saved) } }
            throw e
        }
        return saved
    }

    /** Drops the whole block of each key: its line and the indented, `- ` and blank lines that continue it. */
    private fun List<String>.without(vararg keys: String): List<String> {
        var dropping = false
        return filter { line ->
            val continues = line.isBlank() || line.first().isWhitespace() || line.startsWith("- ")
            if (!continues) dropping = line.substringBefore(':', "").trimEnd().lowercase() in keys
            !dropping
        }
    }
}
