package com.adamfoerster.mdcalendar.feature.calendar

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.max
import com.adamfoerster.mdcalendar.core.designsystem.MdSpacing
import com.adamfoerster.mdcalendar.core.domain.CalendarEvent
import com.adamfoerster.mdcalendar.core.domain.EventCategory
import com.adamfoerster.mdcalendar.core.domain.Frequency
import com.adamfoerster.mdcalendar.core.domain.Recurrence
import com.adamfoerster.mdcalendar.core.domain.RecurrenceEnd
import com.adamfoerster.mdcalendar.core.domain.daysInMonth
import com.adamfoerster.mdcalendar.core.domain.datetime.minusDays
import com.adamfoerster.mdcalendar.core.domain.datetime.plusDays
import com.adamfoerster.mdcalendar.core.domain.datetime.plusMonths
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime

/** What the editor is changing: the date field the picker is open for. */
enum class DateField { START, END, UNTIL }

/** When a repeating event ends, as the editor offers it. */
enum class EndKind { NEVER, ON_DATE, AFTER }

/** A reason the form cannot be saved yet. */
enum class EditorError {
    TitleRequired, InvalidStartTime, InvalidEndTime, EndBeforeStart, InvalidInterval, InvalidCount, UntilBeforeStart,
}

/** One change to the form; [EventForm.apply] turns it into the next form. */
sealed interface FormEdit {
    data class Title(val text: String) : FormEdit
    data class AllDay(val on: Boolean) : FormEdit
    data class StartDate(val date: LocalDate) : FormEdit
    /** Typing in the start time: only the text changes. */
    data class StartTime(val text: String) : FormEdit

    /** The start time field lost focus (or the form is being saved): tidy it and move the end with it. */
    data object CommitStartTime : FormEdit
    data class EndDate(val date: LocalDate) : FormEdit
    data class EndTime(val text: String) : FormEdit
    data class Category(val category: EventCategory?) : FormEdit
    data class Location(val text: String) : FormEdit
    data class Description(val text: String) : FormEdit
    /** Null = does not repeat. */
    data class Repeat(val frequency: Frequency?) : FormEdit
    data class Interval(val text: String) : FormEdit
    data class ToggleWeekday(val day: DayOfWeek) : FormEdit
    /** Null = the start's day number, 1..5 = that weekday of the month, -1 = the last one. */
    data class MonthlyBy(val week: Int?) : FormEdit
    data class End(val kind: EndKind) : FormEdit
    data class Count(val text: String) : FormEdit
    data class Until(val date: LocalDate) : FormEdit
}

/**
 * The editor's form: what the user sees and types. Times are text (the user may be half-way through typing one);
 * for an all-day event [endDate] is the inclusive last day, as in the note.
 */
data class EventForm(
    val title: String,
    val allDay: Boolean,
    val startDate: LocalDate,
    val startTime: String,
    val endDate: LocalDate,
    val endTime: String,
    val category: EventCategory?,
    val location: String,
    val description: String,
    /** The start time as last committed; the end moves by how far the committed start moves from it. */
    val committedStart: String = startTime,
    val repeat: Frequency? = null,
    val interval: String = "1",
    val weekdays: Set<DayOfWeek> = setOf(startDate.dayOfWeek),
    val monthlyBy: Int? = null,
    val weekStart: DayOfWeek = DayOfWeek.MONDAY,
    val endKind: EndKind = EndKind.NEVER,
    val count: String = DEFAULT_COUNT,
    val until: LocalDate = startDate.plusMonths(1),
    /** The note has a rule the app cannot expand: the repeat fields cannot be changed. */
    val repeatLocked: Boolean = false,
) {
    fun apply(edit: FormEdit): EventForm = when (edit) {
        is FormEdit.Title -> copy(title = edit.text)
        is FormEdit.AllDay -> copy(allDay = edit.on)
        is FormEdit.StartDate -> moveStart(edit.date)
        is FormEdit.StartTime -> copy(startTime = edit.text)
        FormEdit.CommitStartTime -> commitStartTime()
        is FormEdit.EndDate -> copy(endDate = edit.date)
        is FormEdit.EndTime -> copy(endTime = edit.text)
        is FormEdit.Category -> copy(category = edit.category)
        is FormEdit.Location -> copy(location = edit.text)
        is FormEdit.Description -> copy(description = edit.text)
        is FormEdit.Repeat -> if (edit.frequency == repeat) {
            this
        } else {
            copy(repeat = edit.frequency, weekdays = setOf(startDate.dayOfWeek), monthlyBy = null)
        }
        is FormEdit.Interval -> copy(interval = edit.text)
        // The start's weekday cannot be switched off.
        is FormEdit.ToggleWeekday -> if (edit.day == startDate.dayOfWeek) {
            copy(weekdays = weekdays + edit.day)
        } else {
            copy(weekdays = if (edit.day in weekdays) weekdays - edit.day else weekdays + edit.day)
        }
        is FormEdit.MonthlyBy -> copy(monthlyBy = edit.week, weekdays = setOf(startDate.dayOfWeek))
        is FormEdit.End -> copy(
            endKind = edit.kind,
            until = if (edit.kind == EndKind.ON_DATE && until < startDate) startDate.plusMonths(1) else until,
        )
        is FormEdit.Count -> copy(count = edit.text)
        is FormEdit.Until -> copy(until = edit.date)
    }

    /** The end moves with the start, and so do the weekday and the monthly choice. */
    private fun moveStart(date: LocalDate): EventForm {
        if (date == startDate) return this
        val days = date.toEpochDays() - startDate.toEpochDays()
        val old = startDate.dayOfWeek
        val set = if (repeat == Frequency.WEEKLY && weekdays != setOf(old)) weekdays + date.dayOfWeek else setOf(date.dayOfWeek)
        val by = monthlyBy?.let { if (it == -1 && -1 in monthlyChoices(date)) -1 else nthWeek(date).takeIf { n -> n <= 4 } ?: -1 }
        return copy(startDate = date, endDate = endDate.plusDays(days.toInt()), weekdays = set, monthlyBy = by)
    }

    /**
     * Commits the typed start: a readable one becomes `HH:MM` and the end shifts by the distance from the previously
     * committed start (so the duration is kept). An unreadable one changes nothing; saving reports it.
     */
    private fun commitStartTime(): EventForm {
        val newStart = parseTimeInput(startTime) ?: return this
        val text = formatTime(newStart)
        val oldStart = parseTimeInput(committedStart)
        val end = parseTimeInput(endTime)
        if (oldStart == null || end == null) return copy(startTime = text, committedStart = text)
        val shift = minutesBetween(LocalDateTime(startDate, oldStart), LocalDateTime(startDate, newStart))
        val newEnd = addMinutes(LocalDateTime(endDate, end), shift)
        return copy(startTime = text, committedStart = text, endDate = newEnd.date, endTime = formatTime(newEnd.time))
    }

    companion object {
        fun from(event: CalendarEvent): EventForm {
            val startDate = event.start.date
            val rule = event.recurrence
            val plain = if (event.allDay) {
                EventForm(
                    title = event.title, allDay = true,
                    startDate = startDate, startTime = DEFAULT_START, endDate = maxOf(startDate, event.end.date.minusDays(1)),
                    endTime = DEFAULT_END, category = event.category,
                    location = event.location.orEmpty(), description = event.description.orEmpty(),
                )
            } else {
                EventForm(
                    title = event.title, allDay = false,
                    startDate = startDate, startTime = formatTime(event.start.time),
                    endDate = event.end.date, endTime = formatTime(event.end.time),
                    category = event.category,
                    location = event.location.orEmpty(), description = event.description.orEmpty(),
                )
            }
            if (rule == null) return plain.copy(repeatLocked = event.hasUnsupportedRule)
            val end = rule.end
            return plain.copy(
                repeat = rule.frequency,
                interval = rule.interval.toString(),
                weekdays = rule.weekdays.ifEmpty { setOf(startDate.dayOfWeek) },
                monthlyBy = rule.monthWeek,
                weekStart = rule.weekStart,
                endKind = when (end) {
                    RecurrenceEnd.Never -> EndKind.NEVER
                    is RecurrenceEnd.Until -> EndKind.ON_DATE
                    is RecurrenceEnd.Count -> EndKind.AFTER
                },
                count = if (end is RecurrenceEnd.Count) end.times.toString() else DEFAULT_COUNT,
                until = if (end is RecurrenceEnd.Until) end.date else startDate.plusMonths(1),
            )
        }

        private const val DEFAULT_START = "09:00"
        private const val DEFAULT_END = "10:00"
        private const val DEFAULT_COUNT = "10"
    }
}

private const val MINUTES_PER_DAY = 24 * 60
private const val MAX_REPEAT = 999

private fun nthWeek(date: LocalDate): Int = (date.day - 1) / 7 + 1

/** The monthly choices for a start date: its day number (null), its nth weekday (up to the 4th) and, in the last week, "last". */
fun monthlyChoices(date: LocalDate): List<Int?> = listOf<Int?>(null) +
    listOfNotNull(nthWeek(date).takeIf { it <= 4 }, (-1).takeIf { date.day + 7 > daysInMonth(date) })

private fun minutesOfDay(time: LocalTime): Int = time.hour * 60 + time.minute

private fun minutesBetween(from: LocalDateTime, to: LocalDateTime): Int =
    ((to.date.toEpochDays() - from.date.toEpochDays()) * MINUTES_PER_DAY + minutesOfDay(to.time) - minutesOfDay(from.time)).toInt()

private fun addMinutes(from: LocalDateTime, minutes: Int): LocalDateTime {
    val total = minutesOfDay(from.time) + minutes
    val days = total.floorDiv(MINUTES_PER_DAY)
    val rest = total.mod(MINUTES_PER_DAY)
    return LocalDateTime(from.date.plusDays(days), LocalTime(rest / 60, rest % 60))
}

/** `HH:MM`, zero padded. */
fun formatTime(time: LocalTime): String =
    time.hour.toString().padStart(2, '0') + ":" + time.minute.toString().padStart(2, '0')

/**
 * Reads a time the way people type it: `9`, `930`, `0930`, `9:30`, `9.30`, `9h30`, surrounding spaces ignored.
 * Null when it is not a time of day (`24:00`, `7:60`, `9:5`, empty, ...).
 */
fun parseTimeInput(text: String): LocalTime? {
    val t = text.trim()
    if (t.isEmpty()) return null
    val separators = t.count { it == ':' || it == '.' || it == 'h' || it == 'H' }
    val hour: String
    val minute: String
    when {
        separators == 0 -> {
            if (!t.all { it in '0'..'9' }) return null
            when (t.length) {
                1, 2 -> { hour = t; minute = "00" }
                3 -> { hour = t.take(1); minute = t.drop(1) }
                4 -> { hour = t.take(2); minute = t.drop(2) }
                else -> return null
            }
        }
        separators == 1 -> {
            val at = t.indexOfFirst { it == ':' || it == '.' || it == 'h' || it == 'H' }
            hour = t.take(at)
            minute = t.drop(at + 1)
        }
        else -> return null
    }
    if (hour.length !in 1..2 || minute.length != 2) return null
    if (!hour.all { it in '0'..'9' } || !minute.all { it in '0'..'9' }) return null
    val h = hour.toInt()
    val m = minute.toInt()
    if (h > 23 || m > 59) return null
    return LocalTime(h, m)
}

/** The errors that stop the form from being saved; empty = valid. A zero-length event is valid. */
fun validate(form: EventForm): Set<EditorError> {
    val errors = mutableSetOf<EditorError>()
    if (form.title.isBlank()) errors += EditorError.TitleRequired
    if (form.allDay) {
        if (form.endDate < form.startDate) errors += EditorError.EndBeforeStart
    } else {
        val start = parseTimeInput(form.startTime)
        val end = parseTimeInput(form.endTime)
        if (start == null) errors += EditorError.InvalidStartTime
        if (end == null) errors += EditorError.InvalidEndTime
        if (start != null && end != null && LocalDateTime(form.endDate, end) < LocalDateTime(form.startDate, start)) {
            errors += EditorError.EndBeforeStart
        }
    }
    if (form.repeat != null && !form.repeatLocked) {
        if (repeatNumber(form.interval) == null) errors += EditorError.InvalidInterval
        if (form.endKind == EndKind.AFTER && repeatNumber(form.count) == null) errors += EditorError.InvalidCount
        if (form.endKind == EndKind.ON_DATE && form.until < form.startDate) errors += EditorError.UntilBeforeStart
    }
    return errors
}

private fun repeatNumber(text: String): Int? = text.trim().toIntOrNull()?.takeIf { it in 1..MAX_REPEAT }

/** The rule the repeat fields describe, or null for an event that does not repeat. */
private fun ruleOf(form: EventForm): Recurrence? {
    val frequency = form.repeat ?: return null
    val week = form.monthlyBy.takeIf { frequency == Frequency.MONTHLY }
    val start = form.startDate.dayOfWeek
    return Recurrence(
        frequency = frequency,
        interval = repeatNumber(form.interval) ?: 1,
        weekdays = when {
            frequency == Frequency.WEEKLY -> form.weekdays.ifEmpty { setOf(start) }
            week != null -> setOf(form.weekdays.singleOrNull() ?: start)
            else -> emptySet()
        },
        monthWeek = week,
        weekStart = form.weekStart,
        end = when (form.endKind) {
            EndKind.NEVER -> RecurrenceEnd.Never
            EndKind.ON_DATE -> RecurrenceEnd.Until(form.until)
            EndKind.AFTER -> RecurrenceEnd.Count(repeatNumber(form.count) ?: 1)
        },
    )
}

private val NEWLINES = Regex("\\s*[\\r\\n]+\\s*")

/** The event the form describes: the id and the frontmatter keys this app does not know come from [original]. */
fun toEvent(original: CalendarEvent, form: EventForm): CalendarEvent {
    val start: LocalDateTime
    val end: LocalDateTime
    if (form.allDay) {
        start = LocalDateTime(form.startDate, LocalTime(0, 0))
        end = LocalDateTime(form.endDate.plusDays(1), LocalTime(0, 0))
    } else {
        start = LocalDateTime(form.startDate, parseTimeInput(form.startTime) ?: original.start.time)
        end = LocalDateTime(form.endDate, parseTimeInput(form.endTime) ?: original.end.time)
    }
    val rule = if (form.repeatLocked) original.recurrence else ruleOf(form)
    return original.copy(
        recurrence = rule,
        exDates = if (rule == null) emptySet() else original.exDates,
        title = form.title.replace(NEWLINES, " ").trim(),
        start = start,
        end = end,
        allDay = form.allDay,
        category = form.category,
        location = form.location.trim().ifEmpty { null },
        description = form.description.trim().ifEmpty { null },
    )
}

/** The footer's bottom padding: 16dp or the navigation bar, whichever is larger; above the keyboard it rises with it. */
fun editorFooterBottomPadding(nav: Dp, ime: Dp): Dp =
    if (ime > nav) ime + MdSpacing().s3 else max(MdSpacing().s4, nav)
