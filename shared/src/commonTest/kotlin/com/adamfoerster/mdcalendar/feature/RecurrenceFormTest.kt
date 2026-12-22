package com.adamfoerster.mdcalendar.feature

import com.adamfoerster.mdcalendar.core.domain.CalendarEvent
import com.adamfoerster.mdcalendar.core.domain.Frequency
import com.adamfoerster.mdcalendar.core.domain.Recurrence
import com.adamfoerster.mdcalendar.core.domain.RecurrenceEnd
import com.adamfoerster.mdcalendar.feature.calendar.EditorError
import com.adamfoerster.mdcalendar.feature.calendar.EndKind
import com.adamfoerster.mdcalendar.feature.calendar.EventForm
import com.adamfoerster.mdcalendar.feature.calendar.FormEdit
import com.adamfoerster.mdcalendar.feature.calendar.monthlyChoices
import com.adamfoerster.mdcalendar.feature.calendar.toEvent
import com.adamfoerster.mdcalendar.feature.calendar.validate
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * AC7. Assumed API (feature.calendar): `EventForm.repeat: Frequency?`, `weekdays`, `monthlyBy: Int?` (null = day number),
 * `repeatLocked`; `FormEdit.Repeat/Interval/ToggleWeekday/MonthlyBy/End/Count/Until`; `enum EndKind { NEVER, ON_DATE, AFTER }`;
 * `EditorError.InvalidInterval/InvalidCount/UntilBeforeStart`; `monthlyChoices(date): List<Int?>`.
 */
class RecurrenceFormTest {
    private val monday = LocalDate(2026, 12, 21)

    private fun event(day: Int = 21) =
        CalendarEvent("s", "S", LocalDateTime(2026, 12, day, 9, 0), LocalDateTime(2026, 12, day, 10, 0))

    private fun form(day: Int = 21, vararg edits: FormEdit) =
        edits.fold(EventForm.from(event(day))) { f, e -> f.apply(e) }

    private fun rule(day: Int = 21, vararg edits: FormEdit) = toEvent(event(day), form(day, *edits)).recurrence

    @Test
    fun a_plain_event_does_not_repeat() {
        assertNull(form().repeat)
        assertNull(rule())
    }

    @Test
    fun each_frequency_can_be_created() {
        assertEquals(Recurrence(Frequency.DAILY), rule(21, FormEdit.Repeat(Frequency.DAILY)))
        assertEquals(Recurrence(Frequency.WEEKLY, weekdays = setOf(DayOfWeek.MONDAY)), rule(21, FormEdit.Repeat(Frequency.WEEKLY)))
        assertEquals(Recurrence(Frequency.MONTHLY), rule(21, FormEdit.Repeat(Frequency.MONTHLY)))
        assertEquals(Recurrence(Frequency.YEARLY), rule(21, FormEdit.Repeat(Frequency.YEARLY)))
    }

    @Test
    fun interval_weekdays_and_ends_reach_the_rule() {
        assertEquals(
            Recurrence(
                Frequency.WEEKLY, interval = 2, weekdays = setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY),
                end = RecurrenceEnd.Until(LocalDate(2027, 1, 20)),
            ),
            rule(
                21, FormEdit.Repeat(Frequency.WEEKLY), FormEdit.Interval("2"), FormEdit.ToggleWeekday(DayOfWeek.WEDNESDAY),
                FormEdit.End(EndKind.ON_DATE), FormEdit.Until(LocalDate(2027, 1, 20)),
            ),
        )
        assertEquals(
            Recurrence(Frequency.DAILY, end = RecurrenceEnd.Count(5)),
            rule(21, FormEdit.Repeat(Frequency.DAILY), FormEdit.End(EndKind.AFTER), FormEdit.Count("5")),
        )
    }

    @Test
    fun monthly_by_weekday_takes_the_start_weekday() {
        assertEquals(
            Recurrence(Frequency.MONTHLY, weekdays = setOf(DayOfWeek.FRIDAY), monthWeek = -1),
            rule(25, FormEdit.Repeat(Frequency.MONTHLY), FormEdit.MonthlyBy(-1)),
        )
    }

    @Test
    fun the_start_weekday_cannot_be_switched_off() {
        val f = form(21, FormEdit.Repeat(Frequency.WEEKLY), FormEdit.ToggleWeekday(DayOfWeek.MONDAY))
        assertEquals(setOf(DayOfWeek.MONDAY), f.weekdays)
    }

    @Test
    fun moving_the_start_moves_the_weekday_with_it() {
        val f = form(21, FormEdit.Repeat(Frequency.WEEKLY), FormEdit.StartDate(LocalDate(2026, 12, 22)))
        assertEquals(setOf(DayOfWeek.TUESDAY), f.weekdays)
    }

    @Test
    fun monthly_choices_come_from_the_start_date() {
        assertEquals(listOf(null, 4, -1), monthlyChoices(LocalDate(2026, 12, 25)))
        assertEquals(listOf(null, 3), monthlyChoices(monday))
        assertEquals(listOf(null, -1), monthlyChoices(LocalDate(2027, 3, 29)))
    }

    @Test
    fun last_stays_while_true_else_becomes_the_nth() {
        val last = arrayOf<FormEdit>(FormEdit.Repeat(Frequency.MONTHLY), FormEdit.MonthlyBy(-1))
        assertEquals(-1, form(25, *last, FormEdit.StartDate(LocalDate(2027, 1, 29))).monthlyBy)
        assertEquals(3, form(25, *last, FormEdit.StartDate(LocalDate(2026, 12, 18))).monthlyBy)
    }

    private fun errors(vararg edits: FormEdit) = validate(form(21, *edits))

    @Test
    fun an_interval_outside_1_to_999_is_rejected() {
        val daily = FormEdit.Repeat(Frequency.DAILY)
        for (bad in listOf("0", "1000", "", "x")) {
            assertEquals(setOf(EditorError.InvalidInterval), errors(daily, FormEdit.Interval(bad)), bad)
        }
        assertEquals(emptySet(), errors(daily, FormEdit.Interval("999")))
    }

    @Test
    fun a_count_outside_1_to_999_is_rejected() {
        val after = arrayOf<FormEdit>(FormEdit.Repeat(Frequency.DAILY), FormEdit.End(EndKind.AFTER))
        for (bad in listOf("0", "1000", "")) assertEquals(setOf(EditorError.InvalidCount), errors(*after, FormEdit.Count(bad)), bad)
        assertEquals(emptySet(), errors(*after, FormEdit.Count("999")))
    }

    @Test
    fun an_end_date_before_the_start_is_rejected() {
        val on = arrayOf<FormEdit>(FormEdit.Repeat(Frequency.DAILY), FormEdit.End(EndKind.ON_DATE))
        assertEquals(setOf(EditorError.UntilBeforeStart), errors(*on, FormEdit.Until(LocalDate(2026, 12, 20))))
        assertEquals(emptySet(), errors(*on, FormEdit.Until(monday)))
    }

    @Test
    fun a_series_opens_clean_and_saves_back_unchanged() {
        val series = event().copy(
            recurrence = Recurrence(Frequency.WEEKLY, interval = 3, weekdays = setOf(DayOfWeek.MONDAY), end = RecurrenceEnd.Count(7)),
            exDates = setOf(LocalDate(2027, 1, 11)),
        )
        val f = EventForm.from(series)
        assertEquals(Frequency.WEEKLY, f.repeat)
        assertEquals(series, toEvent(series, f))
    }

    @Test
    fun an_unsupported_rule_locks_the_repeat_field() {
        val original = event().copy(extraFrontmatter = listOf("rrule: FREQ=HOURLY"))
        val f = EventForm.from(original)
        assertTrue(f.repeatLocked)
        assertFalse(EventForm.from(event()).repeatLocked)
        val saved = toEvent(original, f.apply(FormEdit.Repeat(Frequency.DAILY)))
        assertNull(saved.recurrence)
        assertEquals(listOf("rrule: FREQ=HOURLY"), saved.extraFrontmatter)
    }
}
