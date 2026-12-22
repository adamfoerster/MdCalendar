package com.adamfoerster.mdcalendar.core.data

import com.adamfoerster.mdcalendar.core.data.markdown.DuplicatePolicy
import com.adamfoerster.mdcalendar.core.data.markdown.IcsParser
import com.adamfoerster.mdcalendar.core.data.markdown.ImportTarget
import com.adamfoerster.mdcalendar.core.data.markdown.MarkdownCodec
import com.adamfoerster.mdcalendar.core.data.markdown.planIcsImport
import com.adamfoerster.mdcalendar.core.domain.CalendarEvent
import com.adamfoerster.mdcalendar.core.domain.RecurrenceEnd
import com.adamfoerster.mdcalendar.core.domain.occurrencesBetween
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** AC10. Floating (local) times only, so the results do not depend on the device time zone. */
class IcsRecurrenceTest {
    private fun vevent(vararg lines: String) = listOf("BEGIN:VEVENT", "UID:a@x", *lines, "END:VEVENT")

    private fun ics(vararg events: List<String>) =
        (listOf("BEGIN:VCALENDAR") + events.flatMap { it } + "END:VCALENDAR").joinToString("\r\n")

    /** Mondays 21 Dec - 1 Feb (7 dates): 28 Dec and 4 Jan excluded, 11 Jan moved to the 12th, 18 Jan cancelled. */
    private val full = ics(
        vevent(
            "DTSTART:20261221T190000", "DTEND:20261221T200000", "SUMMARY:Class",
            "RRULE:FREQ=WEEKLY;UNTIL=20270201T235959", "EXDATE:20261228T190000", "EXDATE:20270104T190000",
        ),
        vevent("RECURRENCE-ID:20270111T190000", "DTSTART:20270112T180000", "DTEND:20270112T190000", "SUMMARY:Moved"),
        vevent("RECURRENCE-ID:20270118T190000", "DTSTART:20270118T190000", "DTEND:20270118T200000", "SUMMARY:Class", "STATUS:CANCELLED"),
    )

    private fun plan(text: String, existing: List<CalendarEvent> = emptyList(), policy: DuplicatePolicy = DuplicatePolicy.SKIP) =
        planIcsImport(IcsParser.parse(text).events, existing, policy, ImportTarget.FromFile)

    private fun imported(text: String) = plan(text).items.mapIndexed { i, item -> item.event.copy(id = "n$i") }

    private fun jan(day: Int) = LocalDate(2027, 1, day)

    @Test
    fun a_series_with_exceptions_a_changed_and_a_cancelled_occurrence_gives_the_right_dates() {
        val events = imported(full)
        assertEquals(listOf("Class", "Moved"), events.map { it.title })
        val (series, moved) = events
        assertEquals(setOf(LocalDate(2026, 12, 28), jan(4), jan(11), jan(18)), series.exDates)
        assertEquals(
            listOf(LocalDate(2026, 12, 21), jan(25), LocalDate(2027, 2, 1)),
            occurrencesBetween(series, LocalDate(2026, 12, 1), LocalDate(2027, 3, 1)).map { it.start.date },
        )
        assertNull(moved.recurrence)
        assertEquals(LocalDateTime(2027, 1, 12, 18, 0), moved.start)
        val note = MarkdownCodec.encode(moved).lines()
        assertTrue("uid: \"a@x\"" in note && "recurrence-id: 2027-01-11" in note, "$note")
    }

    @Test
    fun comma_separated_exdates_are_read() {
        val text = ics(
            vevent(
                "DTSTART;VALUE=DATE:20261221", "SUMMARY:A", "RRULE:FREQ=DAILY;COUNT=4", "EXDATE;VALUE=DATE:20261222,20261223",
            ),
        )
        val e = imported(text).single()
        assertEquals(RecurrenceEnd.Count(4), e.recurrence?.end)
        assertEquals(setOf(LocalDate(2026, 12, 22), LocalDate(2026, 12, 23)), e.exDates)
    }

    @Test
    fun importing_the_same_file_again_with_skip_writes_nothing() {
        val first = imported(full)
        assertEquals(2, first.size)
        val again = plan(full, existing = first)
        assertEquals(2, again.total)
        assertEquals(0, again.toWrite)
    }

    @Test
    fun an_unsupported_rule_is_kept_in_the_note() {
        val e = imported(ics(vevent("DTSTART:20261221T190000", "SUMMARY:A", "RRULE:FREQ=HOURLY;COUNT=3"))).single()
        assertNull(e.recurrence)
        assertTrue("rrule: FREQ=HOURLY;COUNT=3" in MarkdownCodec.encode(e).lines())
    }

    @Test
    fun update_merges_the_excluded_dates_and_keeps_the_rule_when_the_file_has_none() {
        val series = imported(ics(vevent("DTSTART:20261221T190000", "SUMMARY:A", "RRULE:FREQ=DAILY", "EXDATE:20261222T190000"))).single()
        val local = series.copy(exDates = series.exDates + LocalDate(2026, 12, 25))

        val withRule = ics(vevent("DTSTART:20261221T190000", "SUMMARY:A", "RRULE:FREQ=DAILY", "EXDATE:20261223T190000"))
        val merged = plan(withRule, listOf(local), DuplicatePolicy.UPDATE).items.single().event
        assertEquals(setOf(LocalDate(2026, 12, 22), LocalDate(2026, 12, 23), LocalDate(2026, 12, 25)), merged.exDates)

        val noRule = ics(vevent("DTSTART:20261221T190000", "SUMMARY:B"))
        val kept = plan(noRule, listOf(local), DuplicatePolicy.UPDATE).items.single().event
        assertEquals(local.recurrence, kept.recurrence)
        assertEquals(local.exDates, kept.exDates)
    }
}
