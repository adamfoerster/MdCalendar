package com.adamfoerster.mdcalendar.feature.calendar

import com.adamfoerster.mdcalendar.core.domain.CalendarEvent
import com.adamfoerster.mdcalendar.core.domain.datetime.plusDays
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.isoDayNumber

private const val MINUTES_PER_DAY = 1440

/** One day of the visible week with its events (exclusive end honoured through [eventsOn]). */
data class WeekDay(
    val date: LocalDate,
    val isToday: Boolean,
    val isSelected: Boolean,
    val allDay: List<CalendarEvent>,
    val timed: List<CalendarEvent>,
)

/** A timed event placed on one day's time grid: minutes since 00:00 (clipped to the day) and its overlap column. */
data class TimedBlock(
    val event: CalendarEvent,
    val startMinute: Int,
    val endMinute: Int,
    val column: Int,
    val columns: Int,
)

/** The first day of the week that contains [date]. */
fun weekStart(date: LocalDate, firstDay: DayOfWeek): LocalDate =
    date.plusDays(-((date.dayOfWeek.isoDayNumber - firstDay.isoDayNumber + 7) % 7))

/** The 7 days of the week of [anchor]. */
fun buildWeek(
    anchor: LocalDate,
    today: LocalDate,
    selected: LocalDate,
    firstDay: DayOfWeek,
    events: List<CalendarEvent>,
): List<WeekDay> {
    val start = weekStart(anchor, firstDay)
    return (0 until 7).map { i ->
        val date = start.plusDays(i)
        val (allDay, timed) = eventsOn(date, events).partition { it.allDay }
        WeekDay(date, isToday = date == today, isSelected = date == selected, allDay = allDay, timed = timed)
    }
}

/**
 * Places the timed events of [date] on a time grid. Blocks are sorted by start, longer first, then title; those that overlap
 * (directly or by chain) share `columns`. For the layout only, a block lasts at least [minMinutes].
 */
fun layoutTimed(date: LocalDate, events: List<CalendarEvent>, minMinutes: Int = 30): List<TimedBlock> {
    class Slot(val event: CalendarEvent, val start: Int, val end: Int) {
        val layoutEnd get() = maxOf(end, start + minMinutes)
    }

    val slots = eventsOn(date, events).filter { !it.allDay }.map { e ->
        val start = if (e.start.date < date) 0 else e.start.hour * 60 + e.start.minute
        val end = when {
            e.end <= e.start -> start
            e.end.date > date -> MINUTES_PER_DAY
            else -> e.end.hour * 60 + e.end.minute
        }
        Slot(e, start, end)
    }.sortedWith(compareBy<Slot>({ it.start }, { -(it.layoutEnd - it.start) }, { it.event.title }))

    val result = mutableListOf<TimedBlock>()
    var cluster = mutableListOf<Pair<Slot, Int>>()
    val columnEnds = mutableListOf<Int>()
    var clusterEnd = 0

    fun flush() {
        val columns = columnEnds.size
        cluster.forEach { (slot, col) -> result += TimedBlock(slot.event, slot.start, slot.end, col, columns) }
        cluster = mutableListOf()
        columnEnds.clear()
    }

    for (slot in slots) {
        if (cluster.isNotEmpty() && slot.start >= clusterEnd) flush()
        val free = columnEnds.indexOfFirst { it <= slot.start }
        val column = if (free >= 0) free else columnEnds.size.also { columnEnds += 0 }
        columnEnds[column] = slot.layoutEnd
        cluster += slot to column
        clusterEnd = if (cluster.size == 1) slot.layoutEnd else maxOf(clusterEnd, slot.layoutEnd)
    }
    flush()
    return result
}

/** Minutes since midnight of the now-line, only on today's column and when the time is known. */
fun nowMinute(day: LocalDate, today: LocalDate, now: LocalTime?): Int? =
    if (day == today && now != null) now.hour * 60 + now.minute else null

/** The hour the time grid scrolls to: [default] or the earliest block of the week if that is earlier. */
fun scrollStartHour(week: List<WeekDay>, default: Int = 7): Int {
    val earliest = week.flatMap { layoutTimed(it.date, it.timed) }.minOfOrNull { it.startMinute / 60 } ?: return default
    return minOf(default, earliest)
}

/** ISO week number of the week that starts on [weekStart] (taken from its 4th day). */
fun weekNumber(weekStart: LocalDate): Int {
    val middle = weekStart.plusDays(3)
    val thursday = middle.plusDays(4 - middle.dayOfWeek.isoDayNumber)
    return (thursday.dayOfYear - 1) / 7 + 1
}

/** The initial scroll of the time grid (px): [startHour] at the top, minus the label nudge so its label is not cut. */
fun gridScrollOffset(startHour: Int, hourHeight: Float, labelNudge: Float): Float =
    maxOf(0f, startHour * hourHeight - labelNudge)

/** A block of 30 minutes or less is too small for a second line with the time. */
fun blockShowsTime(block: TimedBlock): Boolean = block.endMinute - block.startMinute > 30
