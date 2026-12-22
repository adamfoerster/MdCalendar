package com.adamfoerster.mdcalendar.feature

import com.adamfoerster.mdcalendar.core.data.markdown.DuplicatePolicy
import com.adamfoerster.mdcalendar.core.data.markdown.IcsParser
import com.adamfoerster.mdcalendar.core.data.markdown.ImportTarget
import com.adamfoerster.mdcalendar.core.data.markdown.MarkdownCodec
import com.adamfoerster.mdcalendar.core.data.markdown.PlanKind
import com.adamfoerster.mdcalendar.core.data.markdown.planIcsImport
import com.adamfoerster.mdcalendar.core.domain.CalendarEvent
import com.adamfoerster.mdcalendar.core.domain.CurrentTime
import com.adamfoerster.mdcalendar.core.domain.EditScope
import com.adamfoerster.mdcalendar.core.domain.Frequency
import com.adamfoerster.mdcalendar.core.domain.Recurrence
import com.adamfoerster.mdcalendar.core.domain.RecurrenceEnd
import com.adamfoerster.mdcalendar.core.domain.SeriesEdits
import com.adamfoerster.mdcalendar.core.domain.Today
import com.adamfoerster.mdcalendar.core.domain.expand
import com.adamfoerster.mdcalendar.core.domain.occurrencesBetween
import com.adamfoerster.mdcalendar.feature.calendar.CalendarAction
import com.adamfoerster.mdcalendar.feature.calendar.CalendarViewModel
import com.adamfoerster.mdcalendar.feature.calendar.FormEdit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/** Regressions found in the review of 1.8.0. */
@OptIn(ExperimentalCoroutinesApi::class)
class RecurrenceRegressionTest {
    @BeforeTest fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())
    @AfterTest fun tearDown() = Dispatchers.resetMain()

    private fun dec(day: Int) = LocalDate(2026, 12, day)

    /** Daily from 2026-12-21, whose first date is excluded. */
    private val series = CalendarEvent(
        "s", "Daily", LocalDateTime(2026, 12, 21, 9, 0), LocalDateTime(2026, 12, 21, 10, 0),
        recurrence = Recurrence(Frequency.DAILY), exDates = setOf(LocalDate(2026, 12, 21)),
    )

    private fun vm(repo: FakeCalendarRepository) = CalendarViewModel(repo, Today { dec(21) }, CurrentTime { LocalTime(8, 0) })

    private fun occurrence(e: CalendarEvent, day: Int) = occurrencesBetween(e, dec(day), dec(day)).single()

    @Test
    fun this_event_only_after_an_all_events_edit_keeps_the_series() {
        val repo = FakeCalendarRepository(listOf(series))
        val vm = vm(repo)
        vm.onAction(CalendarAction.OpenEvent(occurrence(series, 23)))
        vm.onAction(CalendarAction.EditEvent(assertNotNull(vm.state.value.openEvent), EditScope.ALL))
        vm.onAction(CalendarAction.EditorEdit(FormEdit.Repeat(Frequency.WEEKLY)))
        vm.onAction(CalendarAction.SaveEditor)

        // The open date (Wednesday 23) is gone: the page shows a date the series really has, not the excluded Monday.
        val shown = assertNotNull(vm.state.value.openEvent)
        assertEquals(dec(28), shown.start.date)
        assertEquals(dec(28), shown.occurrence)

        vm.onAction(CalendarAction.EditEvent(shown, EditScope.THIS))
        vm.onAction(CalendarAction.EditorEdit(FormEdit.Title("Only this")))
        vm.onAction(CalendarAction.SaveEditor)

        val kept = repo.stored.single { it.id == "s" }
        assertEquals(Frequency.WEEKLY, kept.recurrence?.frequency)
        assertEquals(setOf(dec(21), dec(28)), kept.exDates)
        assertEquals("Only this", repo.stored.single { it.id != "s" }.title)
    }

    @Test
    fun an_excluded_date_is_never_edited_alone() {
        val repo = FakeCalendarRepository(listOf(series))
        val vm = vm(repo)
        val excluded = series.copy(occurrence = dec(21))
        vm.onAction(CalendarAction.EditEvent(excluded, EditScope.THIS))
        vm.onAction(CalendarAction.EditorEdit(FormEdit.Title("x")))
        vm.onAction(CalendarAction.SaveEditor)
        assertEquals(listOf(series), repo.stored)
    }

    @Test
    fun detaching_the_only_date_left_deletes_the_series_note() = runTest {
        val one = series.copy(recurrence = Recurrence(Frequency.DAILY, end = RecurrenceEnd.Count(2)))
        val repo = FakeCalendarRepository(listOf(one))
        SeriesEdits.detach(repo, one, dec(22), occurrence(one, 22))
        assertTrue(repo.stored.single().recurrence == null, "${repo.stored}")
    }

    @Test
    fun a_detached_note_has_no_orphan_lines_of_a_dropped_block() = runTest {
        val note = assertNotNull(
            MarkdownCodec.decode(
                "a__s.md",
                "---\nstart: 2026-12-21T09:00\nend: 2026-12-21T10:00\nrrule: FREQ=DAILY\n" +
                    "exdate:\n  - 2026-12-22\n  - someday\nalarm: 1\n---\n# T\n",
            ),
        )
        val repo = FakeCalendarRepository(listOf(note))
        SeriesEdits.detach(repo, note, dec(23), occurrence(note, 23))
        assertEquals(listOf("alarm: 1", "recurrence-id: 2026-12-23"), repo.stored.single { it.id != "s" }.extraFrontmatter)
    }

    private fun ics(rule: String, more: String = "") =
        "BEGIN:VCALENDAR\nBEGIN:VEVENT\nUID:a\nSUMMARY:W\nDTSTART:20261221T090000\nDTEND:20261221T100000\n" +
            "RRULE:$rule\nEND:VEVENT\n$more\nEND:VCALENDAR"

    private fun imported(text: String) =
        planIcsImport(IcsParser.parse(text).events, emptyList(), DuplicatePolicy.SKIP, ImportTarget.FromFile)
            .items.map { it.event.copy(id = "s") }

    @Test
    fun skipping_the_series_also_skips_a_new_change_of_one_of_its_dates() {
        val vault = imported(ics("FREQ=WEEKLY;COUNT=3"))
        val changed = "BEGIN:VEVENT\nUID:a\nRECURRENCE-ID:20261228T090000\nSUMMARY:W moved\n" +
            "DTSTART:20261228T150000\nDTEND:20261228T160000\nEND:VEVENT"
        val plan = planIcsImport(
            IcsParser.parse(ics("FREQ=WEEKLY;COUNT=3", changed)).events, vault, DuplicatePolicy.SKIP, ImportTarget.FromFile,
        )
        assertEquals(0, plan.toWrite)
        val after = vault + plan.items.filter { it.kind != PlanKind.SKIP }.map { it.event }
        assertEquals(1, expand(after, dec(28), dec(28)).size)
    }

    @Test
    fun update_with_a_rule_the_app_cannot_expand_keeps_the_local_exceptions() {
        val local = imported(ics("FREQ=DAILY")).single().copy(exDates = setOf(dec(25)))
        val text = ics("FREQ=HOURLY").replace("END:VEVENT", "EXDATE:20261223T090000\nEND:VEVENT")
        val merged = planIcsImport(IcsParser.parse(text).events, listOf(local), DuplicatePolicy.UPDATE, ImportTarget.FromFile)
            .items.single().event
        val lines = MarkdownCodec.encode(merged).lines()
        assertTrue("exdate: [2026-12-23, 2026-12-25]" in lines, "$lines")
        assertEquals(1, lines.count { it.startsWith("exdate") })
    }
}
