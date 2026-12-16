package com.adamfoerster.mdcalendar.feature

import com.adamfoerster.mdcalendar.core.domain.CalendarEvent
import com.adamfoerster.mdcalendar.core.domain.EventCategory
import com.adamfoerster.mdcalendar.feature.calendar.categoryCounts
import com.adamfoerster.mdcalendar.feature.calendar.chipTime
import com.adamfoerster.mdcalendar.feature.calendar.chipsFor
import com.adamfoerster.mdcalendar.feature.calendar.dotsFor
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class DayChipsTest {
    private fun ev(i: Int, cat: EventCategory? = null) =
        CalendarEvent("e$i", "E$i", LocalDateTime(2026, 12, 15, 9, 0), LocalDateTime(2026, 12, 15, 10, 0), category = cat)

    private fun events(n: Int) = (1..n).map { ev(it) }

    @Test
    fun up_to_three_events_are_all_shown() {
        assertEquals(0 to 0, chipsFor(events(0)).let { it.shown.size to it.more })
        assertEquals(3 to 0, chipsFor(events(3)).let { it.shown.size to it.more })
    }

    @Test
    fun more_than_three_shows_two_and_the_rest_as_more() {
        assertEquals(2 to 2, chipsFor(events(4)).let { it.shown.size to it.more })
        val five = chipsFor(events(5))
        assertEquals(2 to 3, five.shown.size to five.more)
        assertEquals(listOf("e1", "e2"), five.shown.map { it.id })
    }

    @Test
    fun dots_are_the_categories_of_the_first_three_events() {
        val list = listOf(EventCategory.WORK, EventCategory.WORK, EventCategory.PERSONAL, EventCategory.FAMILY, null).mapIndexed { i, c -> ev(i, c) }
        assertEquals(listOf(EventCategory.WORK, EventCategory.WORK, EventCategory.PERSONAL), dotsFor(list))
        assertEquals(listOf<EventCategory?>(null), dotsFor(listOf(ev(1, null))))
    }

    @Test
    fun category_counts_include_zeroes_and_the_uncategorised() {
        val list = listOf(EventCategory.WORK, EventCategory.WORK, EventCategory.FAMILY, null).mapIndexed { i, c -> ev(i, c) }
        assertEquals(
            mapOf(EventCategory.WORK to 2, EventCategory.FAMILY to 1, EventCategory.STUDY to 0, EventCategory.PERSONAL to 0, null to 1),
            categoryCounts(list),
        )
    }

    @Test
    fun chip_time_is_the_start_only_on_the_start_day_of_timed_events() {
        val e = ev(1)
        assertEquals(LocalTime(9, 0), chipTime(e, LocalDate(2026, 12, 15)))
        assertNull(chipTime(e, LocalDate(2026, 12, 16)))
        val allDay = CalendarEvent("d", "D", LocalDateTime(2026, 12, 15, 0, 0), LocalDateTime(2026, 12, 16, 0, 0), allDay = true)
        assertNull(chipTime(allDay, LocalDate(2026, 12, 15)))
    }
}
