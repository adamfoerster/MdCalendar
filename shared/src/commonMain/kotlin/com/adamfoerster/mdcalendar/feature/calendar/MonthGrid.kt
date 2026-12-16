package com.adamfoerster.mdcalendar.feature.calendar

import com.adamfoerster.mdcalendar.core.domain.CalendarEvent
import com.adamfoerster.mdcalendar.core.domain.EventCategory
import com.adamfoerster.mdcalendar.core.domain.datetime.plusDays
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.isoDayNumber

data class MonthCell(
    val date: LocalDate,
    val inMonth: Boolean,
    val isToday: Boolean,
    val isSelected: Boolean,
    val events: List<CalendarEvent>,
)

data class MonthGrid(val weeks: List<List<MonthCell>>)

/** What a day cell of the board draws: the chips and how many events are left over ("+N more"). */
data class DayChips(val shown: List<CalendarEvent>, val more: Int)

/** The seven weekdays, starting at [first]. */
fun weekdayOrder(first: DayOfWeek): List<DayOfWeek> {
    val all = DayOfWeek.entries
    val start = first.isoDayNumber - 1
    return all.drop(start) + all.take(start)
}

/** The last date an event occupies. The domain `end` is exclusive, so an end at exactly 00:00 belongs to the day before. */
private fun lastDateOf(e: CalendarEvent): LocalDate = when {
    e.end <= e.start -> e.start.date
    e.end.time == LocalTime(0, 0) -> e.end.date.plusDays(-1)
    else -> e.end.date
}

private val dayOrder = compareBy<CalendarEvent>({ !it.allDay }, { it.start }, { it.title })

/** The events on [date] (exclusive end): all-day first, then by start, then by title. */
fun eventsOn(date: LocalDate, events: List<CalendarEvent>): List<CalendarEvent> =
    events.filter { e -> date >= e.start.date && date <= lastDateOf(e) }.sortedWith(dayOrder)

/** Groups events by day, honouring the exclusive end and events that span several days. */
fun eventsByDay(events: List<CalendarEvent>): Map<LocalDate, List<CalendarEvent>> {
    val map = mutableMapOf<LocalDate, MutableList<CalendarEvent>>()
    for (e in events) {
        var d = e.start.date
        val last = lastDateOf(e)
        while (d <= last) {
            map.getOrPut(d) { mutableListOf() } += e
            d = d.plusDays(1)
        }
    }
    return map.mapValues { (_, list) -> list.sortedWith(dayOrder) }
}

fun buildMonthGrid(
    cursor: LocalDate,
    today: LocalDate,
    selected: LocalDate,
    firstDayOfWeek: DayOfWeek,
    events: List<CalendarEvent>,
    selectedDays: Set<LocalDate> = setOf(selected),
): MonthGrid {
    val first = LocalDate(cursor.year, cursor.monthNumber, 1)
    val offset = (first.dayOfWeek.isoDayNumber - firstDayOfWeek.isoDayNumber + 7) % 7
    val daysInMonth = first.plusDays(31).let { next ->
        val firstOfNext = LocalDate(next.year, next.monthNumber, 1)
        (firstOfNext.toEpochDays() - first.toEpochDays()).toInt()
    }
    val rows = (offset + daysInMonth + 6) / 7
    val start = first.plusDays(-offset)
    val byDay = eventsByDay(events)
    val weeks = (0 until rows).map { w ->
        (0 until 7).map { d ->
            val date = start.plusDays(w * 7 + d)
            val inMonth = date.monthNumber == cursor.monthNumber && date.year == cursor.year
            MonthCell(
                date = date,
                inMonth = inMonth,
                isToday = date == today,
                isSelected = date in selectedDays,
                events = if (inMonth) byDay[date].orEmpty() else emptyList(),
            )
        }
    }
    return MonthGrid(weeks)
}

/** The d2 overflow rule: up to [max] events are all shown; more than that shows `max - 1` plus "+N more". */
fun chipsFor(events: List<CalendarEvent>, max: Int = 3): DayChips =
    if (events.size <= max) DayChips(events, 0) else DayChips(events.take(max - 1), events.size - (max - 1))

/** The categories of the first [max] events (null = uncategorised), for the phone dots. */
fun dotsFor(events: List<CalendarEvent>, max: Int = 3): List<EventCategory?> =
    events.take(max).map { it.category }

/** Event count per category, zeroes included, plus `null` for the uncategorised. */
fun categoryCounts(events: List<CalendarEvent>): Map<EventCategory?, Int> {
    val result = LinkedHashMap<EventCategory?, Int>()
    EventCategory.entries.forEach { result[it] = 0 }
    result[null] = 0
    events.forEach { result[it.category] = (result[it.category] ?: 0) + 1 }
    return result
}

/** The time shown on a pill: the start of a timed event, only on the day it starts. */
fun chipTime(event: CalendarEvent, day: LocalDate): LocalTime? =
    if (event.allDay || event.start.date != day) null else event.start.time
