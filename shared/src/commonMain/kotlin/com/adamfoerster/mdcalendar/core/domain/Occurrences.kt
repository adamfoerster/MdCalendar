package com.adamfoerster.mdcalendar.core.domain

import com.adamfoerster.mdcalendar.core.domain.datetime.minusDays
import com.adamfoerster.mdcalendar.core.domain.datetime.plusDays
import com.adamfoerster.mdcalendar.core.domain.datetime.plusMonths
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.isoDayNumber

/** Past this year no rule is followed, so a rule that matches nothing cannot loop for ever. */
private const val LAST_YEAR = 9999

/** The last date an event occupies (the domain `end` is exclusive, so an end at 00:00 belongs to the day before). */
fun CalendarEvent.lastDate(): LocalDate = when {
    end <= start -> start.date
    end.time == LocalTime(0, 0) -> end.date.minusDays(1)
    else -> end.date
}

/** The occurrences of [event] that overlap the days [from]..[to] (both included), in order. */
fun occurrencesBetween(event: CalendarEvent, from: LocalDate, to: LocalDate): List<CalendarEvent> {
    val rule = event.recurrence
    if (rule == null || event.occurrence != null) {
        return if (event.start.date <= to && event.lastDate() >= from) listOf(event) else emptyList()
    }
    val span = (event.end.date.toEpochDays() - event.start.date.toEpochDays()).toInt()
    return ruleDates(event.start.date, rule, notBefore = from.minusDays(maxOf(0, span)))
        .takeWhile { it <= to }
        .filter { it !in event.exDates }
        .map { event.occurrenceAt(it) }
        .filter { it.lastDate() >= from }
        .toList()
}

/** Every series replaced by its occurrences in [from]..[to]; anything else, occurrences included, is kept as it is. */
fun expand(events: List<CalendarEvent>, from: LocalDate, to: LocalDate): List<CalendarEvent> = events.flatMap {
    if (it.recurrence == null || it.occurrence != null) listOf(it) else occurrencesBetween(it, from, to)
}

/** The occurrence whose rule date is [date], or null when the series has none there. */
fun occurrenceOn(series: CalendarEvent, date: LocalDate): CalendarEvent? =
    occurrencesBetween(series, date, date).firstOrNull { it.occurrence == date }

/** The first occurrence that has not ended at [now], else the last one; null when the series has no date left at all. */
fun nearestOccurrence(event: CalendarEvent, now: LocalDateTime): CalendarEvent? {
    val rule = event.recurrence ?: return event
    var last: CalendarEvent? = null
    // A series with a count has to be walked from its start anyway; the others can jump close to today.
    val span = (event.end.date.toEpochDays() - event.start.date.toEpochDays()).toInt()
    val jump = if (rule.end == RecurrenceEnd.Never) now.date.minusDays(maxOf(0, span)) else event.start.date
    for (date in ruleDates(event.start.date, rule, jump)) {
        if (date in event.exDates) continue
        val occurrence = event.occurrenceAt(date)
        if (occurrence.end > now) return occurrence
        last = occurrence
    }
    return last
}

/** The first date of the series that is not excluded, or null. */
fun firstDate(series: CalendarEvent): LocalDate? {
    val rule = series.recurrence ?: return series.start.date
    return ruleDates(series.start.date, rule, series.start.date).firstOrNull { it !in series.exDates }
}

/** The dates of the rule before [date], excluded ones included. */
fun ruleDatesBefore(series: CalendarEvent, date: LocalDate): Int {
    val rule = series.recurrence ?: return 0
    return ruleDates(series.start.date, rule, series.start.date).takeWhile { it < date }.count()
}

private fun CalendarEvent.occurrenceAt(date: LocalDate): CalendarEvent {
    val span = (end.date.toEpochDays() - start.date.toEpochDays()).toInt()
    return copy(
        start = LocalDateTime(date, start.time),
        end = LocalDateTime(date.plusDays(span), end.time),
        occurrence = date,
    )
}

/**
 * The dates of [rule] from [first], which always counts as the first one, excluded dates still included. Dates before
 * [notBefore] may be left out (without a count the walk jumps close to it).
 */
private fun ruleDates(first: LocalDate, rule: Recurrence, notBefore: LocalDate): Sequence<LocalDate> = sequence {
    val interval = maxOf(1, rule.interval)
    val until = (rule.end as? RecurrenceEnd.Until)?.date
    var left = (rule.end as? RecurrenceEnd.Count)?.times ?: Int.MAX_VALUE
    if (left <= 0) return@sequence
    yield(first)
    left--
    var period = if (rule.end is RecurrenceEnd.Count) 0 else maxOf(0, periodsBetween(first, notBefore, rule) / interval - 1)
    while (left > 0) {
        val (anchor, dates) = period(first, rule, period * interval)
        if (anchor.year > LAST_YEAR || (until != null && anchor > until)) return@sequence
        for (date in dates) {
            if (date <= first) continue
            if (left <= 0 || (until != null && date > until)) return@sequence
            yield(date)
            left--
        }
        period++
    }
}

private fun weekStartOf(date: LocalDate, weekStart: kotlinx.datetime.DayOfWeek): LocalDate =
    date.minusDays((date.dayOfWeek.isoDayNumber - weekStart.isoDayNumber + 7) % 7)

private fun monthsFrom(a: LocalDate, b: LocalDate): Int = (b.year - a.year) * 12 + (b.month.ordinal - a.month.ordinal)

private fun periodsBetween(first: LocalDate, to: LocalDate, rule: Recurrence): Int = when (rule.frequency) {
    Frequency.DAILY -> (to.toEpochDays() - first.toEpochDays()).toInt()
    Frequency.WEEKLY -> ((to.toEpochDays() - weekStartOf(first, rule.weekStart).toEpochDays()) / 7).toInt()
    Frequency.MONTHLY -> monthsFrom(first, to)
    Frequency.YEARLY -> to.year - first.year
}

/** The period [offset] days/weeks/months/years after the first one: where it begins and the rule dates inside it. */
private fun period(first: LocalDate, rule: Recurrence, offset: Int): Pair<LocalDate, List<LocalDate>> = when (rule.frequency) {
    Frequency.DAILY -> first.plusDays(offset).let { it to listOf(it) }
    Frequency.WEEKLY -> {
        val start = weekStartOf(first, rule.weekStart).plusDays(offset * 7)
        val days = rule.weekdays.ifEmpty { setOf(first.dayOfWeek) }
        start to days.map { start.plusDays((it.isoDayNumber - rule.weekStart.isoDayNumber + 7) % 7) }.sorted()
    }
    Frequency.MONTHLY -> {
        val start = LocalDate(first.year, first.month, 1).plusMonths(offset)
        start to listOfNotNull(dayInMonth(start, first, rule))
    }
    Frequency.YEARLY -> {
        val start = LocalDate(first.year + offset, 1, 1)
        start to listOfNotNull(runCatching { LocalDate(start.year, first.month, first.day) }.getOrNull())
    }
}

/** The date of a monthly rule in the month that starts at [month], or null when that month has no such date. */
private fun dayInMonth(month: LocalDate, first: LocalDate, rule: Recurrence): LocalDate? {
    val length = daysInMonth(month)
    val week = rule.monthWeek
    val day = if (week == null) {
        first.day
    } else {
        val weekday = (rule.weekdays.firstOrNull() ?: first.dayOfWeek).isoDayNumber
        val firstMatch = 1 + (weekday - month.dayOfWeek.isoDayNumber + 7) % 7
        if (week > 0) firstMatch + (week - 1) * 7 else firstMatch + (length - firstMatch) / 7 * 7
    }
    return if (day <= length) LocalDate(month.year, month.month, day) else null
}

fun daysInMonth(date: LocalDate): Int {
    val start = LocalDate(date.year, date.month, 1)
    return (start.plusMonths(1).toEpochDays() - start.toEpochDays()).toInt()
}
