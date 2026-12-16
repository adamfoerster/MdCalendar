package com.adamfoerster.mdcalendar.feature

import com.adamfoerster.mdcalendar.core.domain.CalendarEvent
import com.adamfoerster.mdcalendar.feature.calendar.buildMonthGrid
import com.adamfoerster.mdcalendar.feature.calendar.weekdayOrder
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class MonthGridTest {
    private val dec15 = LocalDate(2026, 12, 15)

    private fun grid(cursor: LocalDate, first: DayOfWeek, events: List<CalendarEvent> = emptyList(), today: LocalDate = dec15, selected: LocalDate = dec15) =
        buildMonthGrid(cursor = cursor, today = today, selected = selected, firstDayOfWeek = first, events = events)

    @Test
    fun december_2026_sunday_first_has_5_weeks_and_marks_today_and_selected() {
        val g = grid(dec15, DayOfWeek.SUNDAY)
        val cells = g.weeks.flatten()
        assertEquals(5, g.weeks.size)
        assertTrue(g.weeks.all { it.size == 7 })
        assertEquals(LocalDate(2026, 11, 29), cells.first().date)
        assertFalse(cells.first().inMonth)
        assertEquals(LocalDate(2026, 12, 1), cells[2].date)
        assertTrue(cells[2].inMonth)
        assertEquals(LocalDate(2027, 1, 2), cells.last().date)
        assertFalse(cells.last().inMonth)
        assertEquals(listOf(16), cells.indices.filter { cells[it].isToday })
        assertEquals(dec15, cells[16].date)
        assertEquals(listOf(16), cells.indices.filter { cells[it].isSelected })
    }

    @Test
    fun december_2026_monday_first() {
        val cells = grid(dec15, DayOfWeek.MONDAY).also { assertEquals(5, it.weeks.size) }.weeks.flatten()
        assertEquals(LocalDate(2026, 11, 30), cells.first().date)
        assertEquals(LocalDate(2027, 1, 3), cells.last().date)
    }

    @Test
    fun february_2026_sunday_first_is_exactly_4_weeks() {
        val g = grid(LocalDate(2026, 2, 10), DayOfWeek.SUNDAY)
        val cells = g.weeks.flatten()
        assertEquals(4, g.weeks.size)
        assertEquals(LocalDate(2026, 2, 1), cells.first().date)
        assertEquals(LocalDate(2026, 2, 28), cells.last().date)
        assertTrue(cells.all { it.inMonth })
    }

    @Test
    fun february_2026_monday_first_has_5_weeks() {
        val g = grid(LocalDate(2026, 2, 10), DayOfWeek.MONDAY)
        val cells = g.weeks.flatten()
        assertEquals(5, g.weeks.size)
        assertEquals(LocalDate(2026, 1, 26), cells.first().date)
        assertEquals(LocalDate(2026, 3, 1), cells.last().date)
    }

    @Test
    fun august_2026_sunday_first_needs_6_weeks() {
        val g = grid(LocalDate(2026, 8, 5), DayOfWeek.SUNDAY)
        val cells = g.weeks.flatten()
        assertEquals(6, g.weeks.size)
        assertEquals(LocalDate(2026, 7, 26), cells.first().date)
        assertEquals(LocalDate(2026, 9, 5), cells.last().date)
    }

    @Test
    fun weekday_order_rotates_to_the_first_day() {
        assertEquals(
            listOf(DayOfWeek.SUNDAY, DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY, DayOfWeek.SATURDAY),
            weekdayOrder(DayOfWeek.SUNDAY),
        )
        assertEquals(
            listOf(DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY, DayOfWeek.SATURDAY, DayOfWeek.SUNDAY),
            weekdayOrder(DayOfWeek.MONDAY),
        )
    }

    @Test
    fun out_of_month_cells_carry_no_events_but_in_month_cells_do() {
        val outside = CalendarEvent("o", "Out", LocalDateTime(2026, 11, 30, 9, 0), LocalDateTime(2026, 11, 30, 10, 0))
        val inside = CalendarEvent("i", "In", LocalDateTime(2026, 12, 2, 9, 0), LocalDateTime(2026, 12, 2, 10, 0))
        val cells = grid(dec15, DayOfWeek.SUNDAY, listOf(outside, inside)).weeks.flatten()
        assertEquals(LocalDate(2026, 11, 30), cells[1].date)
        assertEquals(emptyList(), cells[1].events)
        assertEquals(listOf(inside), cells[3].events)
    }

    @Test
    fun a_set_of_selected_days_marks_exactly_those_cells() {
        val days = (13..19).map { LocalDate(2026, 12, it) }.toSet()
        val g = buildMonthGrid(cursor = dec15, today = dec15, selected = dec15, firstDayOfWeek = DayOfWeek.SUNDAY, events = emptyList(), selectedDays = days)
        val picked = g.weeks.flatten().filter { it.isSelected }.map { it.date }
        assertEquals((13..19).map { LocalDate(2026, 12, it) }, picked)
    }
}
