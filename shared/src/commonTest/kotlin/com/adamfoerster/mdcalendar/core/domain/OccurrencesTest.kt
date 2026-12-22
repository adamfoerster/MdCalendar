package com.adamfoerster.mdcalendar.core.domain

import com.adamfoerster.mdcalendar.core.domain.RecurrenceFixtures.d
import com.adamfoerster.mdcalendar.core.domain.RecurrenceFixtures.daily
import com.adamfoerster.mdcalendar.core.domain.RecurrenceFixtures.series
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * AC6. Assumed API (core.domain): `occurrencesBetween(event, from, to)` (inclusive dates, occurrences overlapping the window),
 * `expand(events, from, to)`, `nearestOccurrence(event, now): CalendarEvent?`.
 */
class OccurrencesTest {
    private fun dates(e: CalendarEvent, from: LocalDate = d(1990, 1, 1), to: LocalDate = d(2040, 12, 31)) =
        occurrencesBetween(e, from, to).map { it.start.date }

    private fun count(n: Int) = RecurrenceEnd.Count(n)

    @Test
    fun daily_every_3_days_4_times_crosses_the_year() {
        val e = series(d(2026, 12, 30), daily(count(4), interval = 3))
        assertEquals(listOf(d(2026, 12, 30), d(2027, 1, 2), d(2027, 1, 5), d(2027, 1, 8)), dates(e))
    }

    @Test
    fun weekly_monday_and_wednesday_every_2_weeks_until_a_date() {
        val rule = Recurrence(
            Frequency.WEEKLY, interval = 2, weekdays = setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY),
            end = RecurrenceEnd.Until(d(2027, 1, 20)),
        )
        assertEquals(
            listOf(d(2026, 12, 21), d(2026, 12, 23), d(2027, 1, 4), d(2027, 1, 6), d(2027, 1, 18), d(2027, 1, 20)),
            dates(series(d(2026, 12, 21), rule)),
        )
    }

    private fun tueSun(weekStart: DayOfWeek) = series(
        d(1997, 8, 5),
        Recurrence(
            Frequency.WEEKLY, interval = 2, weekdays = setOf(DayOfWeek.TUESDAY, DayOfWeek.SUNDAY),
            weekStart = weekStart, end = count(4),
        ),
    )

    @Test
    fun the_week_start_monday_decides_which_sundays_are_in() {
        assertEquals(listOf(d(1997, 8, 5), d(1997, 8, 10), d(1997, 8, 19), d(1997, 8, 24)), dates(tueSun(DayOfWeek.MONDAY)))
    }

    @Test
    fun the_week_start_sunday_decides_which_sundays_are_in() {
        assertEquals(listOf(d(1997, 8, 5), d(1997, 8, 17), d(1997, 8, 19), d(1997, 8, 31)), dates(tueSun(DayOfWeek.SUNDAY)))
    }

    @Test
    fun monthly_on_the_31st_skips_short_months() {
        val e = series(d(2027, 1, 31), Recurrence(Frequency.MONTHLY, end = count(3)))
        assertEquals(listOf(d(2027, 1, 31), d(2027, 3, 31), d(2027, 5, 31)), dates(e))
    }

    @Test
    fun yearly_on_february_29_skips_common_years() {
        val e = series(d(2028, 2, 29), Recurrence(Frequency.YEARLY, end = count(2)))
        assertEquals(listOf(d(2028, 2, 29), d(2032, 2, 29)), dates(e))
    }

    private fun byWeekday(start: LocalDate, day: DayOfWeek, week: Int, times: Int) =
        series(start, Recurrence(Frequency.MONTHLY, weekdays = setOf(day), monthWeek = week, end = count(times)))

    @Test
    fun monthly_on_the_first_sunday() {
        assertEquals(listOf(d(2027, 1, 3), d(2027, 2, 7), d(2027, 3, 7)), dates(byWeekday(d(2027, 1, 3), DayOfWeek.SUNDAY, 1, 3)))
    }

    @Test
    fun monthly_on_the_last_friday() {
        assertEquals(listOf(d(2026, 12, 25), d(2027, 1, 29), d(2027, 2, 26)), dates(byWeekday(d(2026, 12, 25), DayOfWeek.FRIDAY, -1, 3)))
    }

    @Test
    fun monthly_on_the_5th_monday_skips_months_without_one() {
        assertEquals(listOf(d(2027, 3, 29), d(2027, 5, 31)), dates(byWeekday(d(2027, 3, 29), DayOfWeek.MONDAY, 5, 2)))
    }

    @Test
    fun excluded_dates_still_count_towards_the_number_of_times() {
        val e = series(d(2026, 12, 21), daily(count(3)), exDates = setOf(d(2026, 12, 22)))
        assertEquals(listOf(d(2026, 12, 21), d(2026, 12, 23)), dates(e))
    }

    @Test
    fun an_occurrence_that_started_before_the_window_and_runs_into_it_is_returned_with_its_wall_clock_times() {
        val e = CalendarEvent(
            "s", "Night", LocalDateTime(2026, 12, 21, 22, 0), LocalDateTime(2026, 12, 22, 2, 0),
            recurrence = Recurrence(Frequency.WEEKLY, weekdays = setOf(DayOfWeek.MONDAY)),
        )
        val occurrence = occurrencesBetween(e, d(2026, 12, 29), d(2026, 12, 29)).single()
        assertEquals(LocalDateTime(2026, 12, 28, 22, 0), occurrence.start)
        assertEquals(LocalDateTime(2026, 12, 29, 2, 0), occurrence.end)
        assertEquals(d(2026, 12, 28), occurrence.occurrence)
        assertEquals("s", occurrence.id)
    }

    @Test
    fun a_start_that_does_not_fit_the_rule_is_still_the_first_occurrence() {
        val e = series(d(2026, 12, 21), Recurrence(Frequency.WEEKLY, weekdays = setOf(DayOfWeek.TUESDAY), end = count(2)))
        assertEquals(listOf(d(2026, 12, 21), d(2026, 12, 22)), dates(e))
    }

    @Test
    fun a_never_ending_series_from_long_ago_gives_only_the_window() {
        val e = series(d(2000, 1, 1), daily())
        assertEquals(listOf(d(2026, 12, 21), d(2026, 12, 22)), dates(e, d(2026, 12, 21), d(2026, 12, 22)))
    }

    @Test
    fun expanding_twice_changes_nothing() {
        val plain = CalendarEvent("p", "Plain", LocalDateTime(2026, 12, 21, 12, 0), LocalDateTime(2026, 12, 21, 13, 0))
        val e = series(d(2026, 12, 21), daily())
        val once = expand(listOf(e, plain), d(2026, 12, 21), d(2026, 12, 22))
        assertEquals(3, once.size)
        assertEquals(listOf(plain), once.filter { it.id == "p" })
        assertEquals(once, expand(once, d(2026, 12, 21), d(2026, 12, 22)))
    }

    @Test
    fun the_nearest_occurrence_is_the_next_not_ended_one_else_the_last() {
        val e = series(d(2026, 12, 21), daily(count(3)))
        fun nearest(now: LocalDateTime) = nearestOccurrence(e, now)?.start?.date
        assertEquals(d(2026, 12, 22), nearest(LocalDateTime(2026, 12, 22, 9, 30)))
        assertEquals(d(2026, 12, 23), nearest(LocalDateTime(2026, 12, 22, 10, 0)))
        assertEquals(d(2026, 12, 23), nearest(LocalDateTime(2027, 1, 1, 0, 0)))
    }
}
