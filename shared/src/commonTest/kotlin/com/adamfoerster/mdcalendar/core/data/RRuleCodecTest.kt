package com.adamfoerster.mdcalendar.core.data

import com.adamfoerster.mdcalendar.core.data.markdown.RRuleCodec
import com.adamfoerster.mdcalendar.core.domain.Frequency
import com.adamfoerster.mdcalendar.core.domain.Recurrence
import com.adamfoerster.mdcalendar.core.domain.RecurrenceEnd
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** AC6, AC9. Assumed API: `RRuleCodec.encode(recurrence, start, allDay): String`, `parse(value, start, allDay): Recurrence?`. */
class RRuleCodecTest {
    /** Monday, 19:00. */
    private val start = LocalDateTime(2026, 12, 21, 19, 0)

    private fun parse(value: String, allDay: Boolean = false) = RRuleCodec.parse(value, start, allDay)

    @Test
    fun every_rule_of_the_scope_table_encodes_and_parses_back() {
        val mo = setOf(DayOfWeek.MONDAY)
        val rules = listOf(
            Recurrence(Frequency.DAILY),
            Recurrence(Frequency.DAILY, interval = 999, end = RecurrenceEnd.Count(999)),
            Recurrence(Frequency.WEEKLY, weekdays = setOf(DayOfWeek.MONDAY, DayOfWeek.FRIDAY)),
            Recurrence(Frequency.WEEKLY, interval = 2, weekdays = mo, weekStart = DayOfWeek.SUNDAY),
            Recurrence(Frequency.MONTHLY, interval = 3),
            Recurrence(Frequency.MONTHLY, weekdays = mo, monthWeek = 3),
            Recurrence(Frequency.MONTHLY, weekdays = mo, monthWeek = -1),
            Recurrence(Frequency.YEARLY, end = RecurrenceEnd.Until(LocalDate(2030, 12, 21))),
        )
        for (rule in rules) {
            for (allDay in listOf(false, true)) {
                val text = RRuleCodec.encode(rule, start, allDay)
                assertEquals(rule, parse(text, allDay), "allDay=$allDay: $text")
            }
        }
    }

    @Test
    fun a_timed_until_is_written_at_the_end_of_the_day() {
        val rule = Recurrence(
            Frequency.WEEKLY, interval = 2, weekdays = setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY),
            end = RecurrenceEnd.Until(LocalDate(2027, 3, 31)),
        )
        assertEquals("FREQ=WEEKLY;INTERVAL=2;BYDAY=MO,WE;UNTIL=20270331T235959", RRuleCodec.encode(rule, start, false))
    }

    @Test
    fun an_all_day_until_is_date_only() {
        val text = RRuleCodec.encode(Recurrence(Frequency.DAILY, end = RecurrenceEnd.Until(LocalDate(2027, 1, 4))), start, true)
        assertTrue(text.split(';').contains("UNTIL=20270104"), text)
    }

    @Test
    fun an_until_time_before_the_start_time_ends_the_day_before() {
        assertEquals(RecurrenceEnd.Until(LocalDate(2027, 1, 3)), parse("FREQ=DAILY;UNTIL=20270104T180000")?.end)
        assertEquals(RecurrenceEnd.Until(LocalDate(2027, 1, 4)), parse("FREQ=DAILY;UNTIL=20270104T235959")?.end)
    }

    @Test
    fun minus_one_friday_is_the_last_friday() {
        val rule = assertNotNull(RRuleCodec.parse("FREQ=MONTHLY;BYDAY=-1FR", LocalDateTime(2026, 12, 25, 9, 0), false))
        assertEquals(-1, rule.monthWeek)
        assertEquals(setOf(DayOfWeek.FRIDAY), rule.weekdays)
    }

    @Test
    fun bysetpos_with_one_weekday_is_written_in_the_short_form() {
        val first = LocalDateTime(2027, 1, 3, 9, 0)
        val rule = assertNotNull(RRuleCodec.parse("FREQ=MONTHLY;BYDAY=SU;BYSETPOS=1", first, false))
        assertEquals(rule, RRuleCodec.parse("FREQ=MONTHLY;BYDAY=1SU", first, false))
        val parts = RRuleCodec.encode(rule, first, false).split(';')
        assertTrue("BYDAY=1SU" in parts && parts.none { it.startsWith("BYSETPOS") }, "$parts")
    }

    @Test
    fun redundant_bymonthday_and_bymonth_equal_to_the_start_are_accepted() {
        assertEquals(Frequency.MONTHLY, parse("FREQ=MONTHLY;BYMONTHDAY=21")?.frequency)
        assertEquals(Frequency.YEARLY, parse("FREQ=YEARLY;BYMONTH=12;BYMONTHDAY=21")?.frequency)
    }

    @Test
    fun rules_the_app_cannot_expand_are_unsupported() {
        assertNotNull(parse("FREQ=DAILY"))
        for (value in listOf(
            "FREQ=DAILY;INTERVAL=0", "FREQ=HOURLY", "FREQ=MONTHLY;BYDAY=1MO,3MO", "FREQ=YEARLY;BYMONTH=5;BYDAY=2SU",
            "FREQ=MONTHLY;BYMONTHDAY=5", "garbage",
        )) {
            assertNull(parse(value), value)
        }
    }
}
