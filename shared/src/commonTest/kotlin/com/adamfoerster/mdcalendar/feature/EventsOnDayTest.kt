package com.adamfoerster.mdcalendar.feature

import com.adamfoerster.mdcalendar.core.domain.CalendarEvent
import com.adamfoerster.mdcalendar.feature.calendar.eventsOn
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals

class EventsOnDayTest {
    private fun ev(id: String, title: String, s: LocalDateTime, e: LocalDateTime, allDay: Boolean = false) =
        CalendarEvent(id, title, s, e, allDay = allDay)

    private fun ids(date: LocalDate, events: List<CalendarEvent>) = eventsOn(date, events).map { it.id }

    @Test
    fun all_day_event_is_not_on_the_day_after_its_exclusive_end() {
        val e = ev("a", "A", LocalDateTime(2026, 12, 15, 0, 0), LocalDateTime(2026, 12, 16, 0, 0), allDay = true)
        assertEquals(listOf("a"), ids(LocalDate(2026, 12, 15), listOf(e)))
        assertEquals(emptyList(), ids(LocalDate(2026, 12, 16), listOf(e)))
    }

    @Test
    fun multi_day_all_day_event_covers_each_day_but_not_the_one_after() {
        val e = ev("a", "A", LocalDateTime(2026, 12, 24, 0, 0), LocalDateTime(2026, 12, 26, 0, 0), allDay = true)
        assertEquals(listOf("a"), ids(LocalDate(2026, 12, 24), listOf(e)))
        assertEquals(listOf("a"), ids(LocalDate(2026, 12, 25), listOf(e)))
        assertEquals(emptyList(), ids(LocalDate(2026, 12, 26), listOf(e)))
    }

    @Test
    fun timed_event_across_midnight_is_on_both_days() {
        val e = ev("n", "N", LocalDateTime(2026, 12, 31, 22, 0), LocalDateTime(2027, 1, 1, 2, 0))
        assertEquals(listOf("n"), ids(LocalDate(2026, 12, 31), listOf(e)))
        assertEquals(listOf("n"), ids(LocalDate(2027, 1, 1), listOf(e)))
    }

    @Test
    fun timed_event_ending_exactly_at_midnight_stays_on_one_day() {
        val e = ev("m", "M", LocalDateTime(2026, 12, 31, 23, 0), LocalDateTime(2027, 1, 1, 0, 0))
        assertEquals(listOf("m"), ids(LocalDate(2026, 12, 31), listOf(e)))
        assertEquals(emptyList(), ids(LocalDate(2027, 1, 1), listOf(e)))
    }

    @Test
    fun zero_length_event_is_on_its_start_day() {
        val e = ev("z", "Z", LocalDateTime(2026, 12, 15, 9, 0), LocalDateTime(2026, 12, 15, 9, 0))
        assertEquals(listOf("z"), ids(LocalDate(2026, 12, 15), listOf(e)))
        assertEquals(emptyList(), ids(LocalDate(2026, 12, 14), listOf(e)))
        assertEquals(emptyList(), ids(LocalDate(2026, 12, 16), listOf(e)))
    }

    @Test
    fun order_is_all_day_first_then_start_then_title() {
        val b = ev("b", "B", LocalDateTime(2026, 12, 15, 14, 0), LocalDateTime(2026, 12, 15, 15, 0))
        val z = ev("z", "Z", LocalDateTime(2026, 12, 15, 0, 0), LocalDateTime(2026, 12, 16, 0, 0), allDay = true)
        val c = ev("c", "C", LocalDateTime(2026, 12, 15, 9, 0), LocalDateTime(2026, 12, 15, 10, 0))
        val a = ev("a", "A", LocalDateTime(2026, 12, 15, 9, 0), LocalDateTime(2026, 12, 15, 10, 0))
        assertEquals(listOf("z", "a", "c", "b"), ids(LocalDate(2026, 12, 15), listOf(b, z, c, a)))
    }
}
