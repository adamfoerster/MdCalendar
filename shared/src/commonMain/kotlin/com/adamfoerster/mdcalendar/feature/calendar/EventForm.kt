package com.adamfoerster.mdcalendar.feature.calendar

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.max
import com.adamfoerster.mdcalendar.core.designsystem.MdSpacing
import com.adamfoerster.mdcalendar.core.domain.CalendarEvent
import com.adamfoerster.mdcalendar.core.domain.EventCategory
import com.adamfoerster.mdcalendar.core.domain.datetime.minusDays
import com.adamfoerster.mdcalendar.core.domain.datetime.plusDays
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime

/** What the editor is changing: the date field the picker is open for. */
enum class DateField { START, END }

/** A reason the form cannot be saved yet. */
enum class EditorError { TitleRequired, InvalidStartTime, InvalidEndTime, EndBeforeStart }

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
) {
    fun apply(edit: FormEdit): EventForm = when (edit) {
        is FormEdit.Title -> copy(title = edit.text)
        is FormEdit.AllDay -> copy(allDay = edit.on)
        is FormEdit.StartDate -> {
            val days = edit.date.toEpochDays() - startDate.toEpochDays()
            copy(startDate = edit.date, endDate = endDate.plusDays(days.toInt()))
        }
        is FormEdit.StartTime -> copy(startTime = edit.text)
        FormEdit.CommitStartTime -> commitStartTime()
        is FormEdit.EndDate -> copy(endDate = edit.date)
        is FormEdit.EndTime -> copy(endTime = edit.text)
        is FormEdit.Category -> copy(category = edit.category)
        is FormEdit.Location -> copy(location = edit.text)
        is FormEdit.Description -> copy(description = edit.text)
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
            return if (event.allDay) {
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
        }

        private const val DEFAULT_START = "09:00"
        private const val DEFAULT_END = "10:00"
    }
}

private const val MINUTES_PER_DAY = 24 * 60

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
    return errors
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
    return original.copy(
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
