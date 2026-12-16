package com.adamfoerster.mdcalendar.feature

import com.adamfoerster.mdcalendar.feature.calendar.gridScrollOffset
import com.adamfoerster.mdcalendar.core.domain.CalendarEvent
import com.adamfoerster.mdcalendar.feature.calendar.TimedBlock
import com.adamfoerster.mdcalendar.feature.calendar.blockShowsTime
import com.adamfoerster.mdcalendar.feature.calendar.buildWeek
import com.adamfoerster.mdcalendar.feature.calendar.layoutTimed
import com.adamfoerster.mdcalendar.feature.calendar.nowMinute
import com.adamfoerster.mdcalendar.feature.calendar.scrollStartHour
import com.adamfoerster.mdcalendar.feature.calendar.weekNumber
import com.adamfoerster.mdcalendar.feature.calendar.weekStart
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class WeekLayoutTest {
    private val dec15 = LocalDate(2026, 12, 15)

    private fun ev(id: String, sh: Int, sm: Int, eh: Int, em: Int, d: Int = 15, title: String = id) =
        CalendarEvent(id, title, LocalDateTime(2026, 12, d, sh, sm), LocalDateTime(2026, 12, d, eh, em))

    private fun List<TimedBlock>.of(id: String) = single { it.event.id == id }
    private fun TimedBlock.shape() = listOf(startMinute, endMinute, column, columns)

    @Test
    fun week_start_rotates_to_the_first_day() {
        assertEquals(LocalDate(2026, 12, 13), weekStart(dec15, DayOfWeek.SUNDAY))
        assertEquals(LocalDate(2026, 12, 14), weekStart(dec15, DayOfWeek.MONDAY))
        assertEquals(LocalDate(2026, 12, 7), weekStart(LocalDate(2026, 12, 13), DayOfWeek.MONDAY))
        assertEquals(LocalDate(2026, 12, 27), weekStart(LocalDate(2027, 1, 1), DayOfWeek.SUNDAY))
    }

    @Test
    fun build_week_has_seven_days_with_today_selection_and_events() {
        val allDay = CalendarEvent("ad", "AD", LocalDateTime(2026, 12, 15, 0, 0), LocalDateTime(2026, 12, 16, 0, 0), allDay = true)
        val timed = ev("t", 9, 0, 10, 0)
        val week = buildWeek(dec15, dec15, dec15, DayOfWeek.SUNDAY, listOf(allDay, timed))
        assertEquals((13..19).map { LocalDate(2026, 12, it) }, week.map { it.date })
        assertEquals(listOf(2), week.indices.filter { week[it].isToday })
        assertEquals(listOf(2), week.indices.filter { week[it].isSelected })
        assertEquals(listOf(allDay), week[2].allDay)
        assertEquals(emptyList(), week[3].allDay)
        assertEquals(listOf(timed), week[2].timed)
        assertEquals(emptyList(), week[2].timed.filter { it.allDay })
    }

    @Test
    fun a_single_event_takes_the_whole_column() {
        val b = layoutTimed(dec15, listOf(ev("a", 10, 30, 11, 30))).single()
        assertEquals(listOf(630, 690, 0, 1), b.shape())
    }

    @Test
    fun chained_overlap_forms_one_cluster_and_reuses_a_free_column() {
        val out = layoutTimed(dec15, listOf(ev("A", 9, 0, 10, 0), ev("B", 9, 30, 10, 30), ev("C", 10, 0, 11, 0)))
        assertEquals(listOf(540, 600, 0, 2), out.of("A").shape())
        assertEquals(listOf(570, 630, 1, 2), out.of("B").shape())
        assertEquals(listOf(600, 660, 0, 2), out.of("C").shape())
    }

    @Test
    fun touching_events_do_not_overlap() {
        val out = layoutTimed(dec15, listOf(ev("A", 9, 0, 10, 0), ev("B", 10, 0, 11, 0)))
        assertEquals(listOf(540, 600, 0, 1), out.of("A").shape())
        assertEquals(listOf(600, 660, 0, 1), out.of("B").shape())
    }

    @Test
    fun a_long_event_keeps_column_zero_while_short_ones_share_column_one() {
        val out = layoutTimed(dec15, listOf(ev("A", 9, 0, 12, 0), ev("B", 9, 30, 10, 0), ev("C", 10, 30, 11, 0)))
        assertEquals(listOf(540, 720, 0, 2), out.of("A").shape())
        assertEquals(listOf(570, 600, 1, 2), out.of("B").shape())
        assertEquals(listOf(630, 660, 1, 2), out.of("C").shape())
    }

    @Test
    fun same_start_puts_the_longer_event_first() {
        val out = layoutTimed(dec15, listOf(ev("A", 9, 0, 9, 30), ev("B", 9, 0, 11, 0)))
        assertEquals(listOf(540, 660, 0, 2), out.of("B").shape())
        assertEquals(listOf(540, 570, 1, 2), out.of("A").shape())
    }

    @Test
    fun a_zero_length_event_lasts_30_minutes_for_the_layout_only() {
        val out = layoutTimed(dec15, listOf(ev("Z", 9, 0, 9, 0), ev("Y", 9, 15, 10, 0)))
        assertEquals(listOf(540, 540, 0, 2), out.of("Z").shape())
        assertEquals(listOf(555, 600, 1, 2), out.of("Y").shape())
    }

    @Test
    fun an_event_across_midnight_is_cut_per_day() {
        val e = CalendarEvent("n", "N", LocalDateTime(2026, 12, 31, 22, 0), LocalDateTime(2027, 1, 1, 2, 0))
        assertEquals(listOf(1320, 1440, 0, 1), layoutTimed(LocalDate(2026, 12, 31), listOf(e)).single().shape())
        assertEquals(listOf(0, 120, 0, 1), layoutTimed(LocalDate(2027, 1, 1), listOf(e)).single().shape())
    }

    @Test
    fun an_event_spanning_the_whole_day_fills_it() {
        val e = CalendarEvent("s", "S", LocalDateTime(2026, 12, 14, 8, 0), LocalDateTime(2026, 12, 16, 18, 0))
        assertEquals(listOf(0, 1440, 0, 1), layoutTimed(dec15, listOf(e)).single().shape())
    }

    @Test
    fun all_day_events_have_no_block() {
        val e = CalendarEvent("ad", "AD", LocalDateTime(2026, 12, 15, 0, 0), LocalDateTime(2026, 12, 16, 0, 0), allDay = true)
        assertEquals(emptyList(), layoutTimed(dec15, listOf(e)))
    }

    @Test
    fun now_line_only_on_today_with_a_known_time() {
        assertEquals(923, nowMinute(dec15, dec15, LocalTime(15, 23)))
        assertNull(nowMinute(LocalDate(2026, 12, 14), dec15, LocalTime(15, 23)))
        assertNull(nowMinute(dec15, dec15, null))
    }

    @Test
    fun scroll_starts_at_7_or_the_earliest_block() {
        fun week(vararg e: CalendarEvent) = buildWeek(dec15, dec15, dec15, DayOfWeek.SUNDAY, e.toList())
        assertEquals(7, scrollStartHour(week(ev("a", 9, 0, 10, 0))))
        assertEquals(6, scrollStartHour(week(ev("a", 6, 30, 7, 0))))
        assertEquals(7, scrollStartHour(week()))
        val spill = CalendarEvent("n", "N", LocalDateTime(2026, 12, 14, 22, 0), LocalDateTime(2026, 12, 15, 2, 0))
        assertEquals(0, scrollStartHour(week(spill)))
    }

    @Test
    fun iso_week_number_of_the_fourth_day() {
        assertEquals(51, weekNumber(LocalDate(2026, 12, 13)))
        assertEquals(51, weekNumber(LocalDate(2026, 12, 14)))
        assertEquals(53, weekNumber(LocalDate(2026, 12, 27)))
        assertEquals(1, weekNumber(LocalDate(2027, 1, 4)))
        assertEquals(2, weekNumber(LocalDate(2026, 1, 4)))
        assertEquals(1, weekNumber(LocalDate(2025, 12, 28)))
    }

    @Test
    fun only_blocks_longer_than_30_minutes_show_their_time() {
        val short = layoutTimed(dec15, listOf(ev("a", 9, 0, 9, 30))).single()
        val just = layoutTimed(dec15, listOf(ev("b", 9, 0, 9, 31))).single()
        val long = layoutTimed(dec15, listOf(ev("c", 9, 0, 10, 30))).single()
        assertTrue(!blockShowsTime(short))
        assertTrue(blockShowsTime(just))
        assertTrue(blockShowsTime(long))
    }

    @Test
    fun initial_scroll_offset_leaves_room_for_the_hour_label_nudge_and_never_goes_negative() {
        assertEquals(300f, gridScrollOffset(startHour = 7, hourHeight = 44f, labelNudge = 8f))
        assertEquals(36f, gridScrollOffset(startHour = 1, hourHeight = 44f, labelNudge = 8f))
        assertEquals(0f, gridScrollOffset(startHour = 0, hourHeight = 44f, labelNudge = 8f))
    }
}
