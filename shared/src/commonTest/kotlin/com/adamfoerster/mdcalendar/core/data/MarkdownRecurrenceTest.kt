package com.adamfoerster.mdcalendar.core.data

import com.adamfoerster.mdcalendar.core.data.markdown.MarkdownCodec
import com.adamfoerster.mdcalendar.core.domain.Frequency
import com.adamfoerster.mdcalendar.core.domain.Recurrence
import com.adamfoerster.mdcalendar.core.domain.RecurrenceEnd
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** AC9: `rrule` / `exdate` in the note. */
class MarkdownRecurrenceTest {
    private val excluded = setOf(LocalDate(2026, 12, 25), LocalDate(2027, 1, 1))

    private fun note(vararg lines: String) =
        "---\nstart: 2026-12-21T09:00\nend: 2026-12-21T10:00\n" + lines.joinToString("") { "$it\n" } +
            "---\n# Class\n\nBody prose.\n\n## A heading\n\n- a bullet\n"

    private fun decode(text: String) = assertNotNull(MarkdownCodec.decode("2026-12-21_class__ev-1.md", text))

    @Test
    fun a_series_note_round_trips_with_an_unknown_key_and_prose() {
        val e = decode(
            note("rrule: FREQ=WEEKLY;INTERVAL=2;BYDAY=MO,WE;UNTIL=20270331T235959", "exdate: [2026-12-25, 2027-01-01]", "alarm: -30m"),
        )
        assertEquals(
            Recurrence(
                Frequency.WEEKLY, interval = 2, weekdays = setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY),
                end = RecurrenceEnd.Until(LocalDate(2027, 3, 31)),
            ),
            e.recurrence,
        )
        assertEquals(excluded, e.exDates)
        assertEquals(listOf("alarm: -30m"), e.extraFrontmatter)
        assertNull(e.occurrence)
        val lines = MarkdownCodec.encode(e).lines()
        assertTrue("rrule: FREQ=WEEKLY;INTERVAL=2;BYDAY=MO,WE;UNTIL=20270331T235959" in lines, "$lines")
        assertTrue("exdate: [2026-12-25, 2027-01-01]" in lines, "$lines")
        assertTrue("alarm: -30m" in lines, "$lines")
        assertTrue(MarkdownCodec.encode(e).endsWith("# Class\n\nBody prose.\n\n## A heading\n\n- a bullet\n"))
        assertEquals(e, decode(MarkdownCodec.encode(e)))
    }

    @Test
    fun exdate_is_read_as_a_single_value_a_flow_list_and_a_block_list() {
        val rule = "rrule: FREQ=DAILY"
        assertEquals(setOf(LocalDate(2026, 12, 25)), decode(note(rule, "exdate: 2026-12-25")).exDates)
        assertEquals(excluded, decode(note(rule, "exdate: [2026-12-25, 2027-01-01]")).exDates)
        assertEquals(excluded, decode(note(rule, "exdate:", "  - 2026-12-25", "  - 2027-01-01")).exDates)
        assertEquals(excluded, decode(note(rule, "exdate:", "- 2026-12-25", "- 2027-01-01")).exDates)
    }

    @Test
    fun an_unsupported_rule_is_kept_verbatim() {
        val line = "rrule: FREQ=YEARLY;BYMONTH=5;BYDAY=2SU"
        val e = decode(note(line))
        assertNull(e.recurrence)
        assertEquals(listOf(line), e.extraFrontmatter)
        assertEquals(1, MarkdownCodec.encode(e).lines().count { it == line })
    }
}
