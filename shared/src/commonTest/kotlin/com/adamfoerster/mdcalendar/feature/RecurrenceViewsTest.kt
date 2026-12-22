package com.adamfoerster.mdcalendar.feature

import com.adamfoerster.mdcalendar.core.domain.CalendarEvent
import com.adamfoerster.mdcalendar.core.domain.Frequency
import com.adamfoerster.mdcalendar.core.domain.Recurrence
import com.adamfoerster.mdcalendar.core.domain.RecurrenceEnd
import com.adamfoerster.mdcalendar.core.presentation.FormFactor
import com.adamfoerster.mdcalendar.feature.calendar.CalendarAction
import com.adamfoerster.mdcalendar.feature.calendar.buildMonthGrid
import com.adamfoerster.mdcalendar.feature.calendar.buildWeek
import com.adamfoerster.mdcalendar.feature.calendar.eventsOn
import com.adamfoerster.mdcalendar.feature.calendar.layoutTimed
import com.adamfoerster.mdcalendar.feature.search.parseQuery
import com.adamfoerster.mdcalendar.feature.search.searchEvents
import com.adamfoerster.mdcalendar.shell.routeSearchResult
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals

/** AC6 and AC11: month, week, day and search show the occurrences of a series. */
class RecurrenceViewsTest {
    private fun dec(day: Int) = LocalDate(2026, 12, day)

    /** Mondays 22:00 to Tuesday 02:00, from 2026-12-07. */
    private val night = CalendarEvent(
        "s", "Night shift", LocalDateTime(2026, 12, 7, 22, 0), LocalDateTime(2026, 12, 8, 2, 0),
        recurrence = Recurrence(Frequency.WEEKLY, weekdays = setOf(DayOfWeek.MONDAY)),
    )

    @Test
    fun the_month_grid_has_the_series_on_each_of_its_days() {
        val grid = buildMonthGrid(dec(15), dec(15), dec(15), DayOfWeek.SUNDAY, listOf(night))
        val days = grid.weeks.flatten().filter { it.events.isNotEmpty() }.map { it.date.day }
        assertEquals(listOf(7, 8, 14, 15, 21, 22, 28, 29), days)
    }

    @Test
    fun a_day_and_the_week_have_the_occurrence_with_its_own_date() {
        assertEquals(listOf(dec(21)), eventsOn(dec(22), listOf(night)).map { it.start.date })
        assertEquals(emptyList(), eventsOn(dec(23), listOf(night)))
        val week = buildWeek(dec(23), dec(15), dec(23), DayOfWeek.SUNDAY, listOf(night))
        assertEquals(listOf(21, 22), week.filter { it.timed.isNotEmpty() }.map { it.date.day })
        val block = layoutTimed(dec(22), listOf(night)).single()
        assertEquals(listOf(0, 120), listOf(block.startMinute, block.endMinute))
    }

    private fun search(event: CalendarEvent, now: LocalDateTime) =
        searchEvents(listOf(event), parseQuery("night"), emptyMap(), now)

    @Test
    fun search_shows_one_row_for_the_next_occurrence_and_opens_that_date() {
        val result = search(night, LocalDateTime(2026, 12, 15, 12, 0))
        assertEquals(1, result.total)
        val hit = result.upcoming.single()
        assertEquals(dec(21), hit.event.start.date)
        assertEquals(dec(21), hit.event.occurrence)
        assertEquals(CalendarAction.OpenEvent(hit.event, dec(21)), routeSearchResult(FormFactor.DESKTOP, hit.event).calendar)
    }

    @Test
    fun a_series_that_is_over_shows_its_last_occurrence_as_past() {
        val over = night.copy(recurrence = night.recurrence?.copy(end = RecurrenceEnd.Count(2)))
        val result = search(over, LocalDateTime(2027, 1, 1, 0, 0))
        assertEquals(emptyList(), result.upcoming)
        assertEquals(listOf(dec(14)), result.past.map { it.event.start.date })
    }
}
