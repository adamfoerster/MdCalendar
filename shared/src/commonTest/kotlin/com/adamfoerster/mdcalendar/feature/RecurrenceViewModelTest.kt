package com.adamfoerster.mdcalendar.feature

import com.adamfoerster.mdcalendar.core.domain.CalendarEvent
import com.adamfoerster.mdcalendar.core.domain.CurrentTime
import com.adamfoerster.mdcalendar.core.domain.EditScope
import com.adamfoerster.mdcalendar.core.domain.Frequency
import com.adamfoerster.mdcalendar.core.domain.Recurrence
import com.adamfoerster.mdcalendar.core.domain.RecurrenceEnd
import com.adamfoerster.mdcalendar.core.domain.Today
import com.adamfoerster.mdcalendar.core.domain.occurrencesBetween
import com.adamfoerster.mdcalendar.feature.calendar.CalendarAction
import com.adamfoerster.mdcalendar.feature.calendar.CalendarUiEvent
import com.adamfoerster.mdcalendar.feature.calendar.CalendarViewModel
import com.adamfoerster.mdcalendar.feature.calendar.FormEdit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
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
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * AC8. Assumed API: `core.domain.EditScope { THIS, FOLLOWING, ALL }`, `CalendarAction.EditEvent(event, scope = null)`,
 * `DeleteEvent(event, scope = null)`, `DismissEdit`, `CalendarState.openOccurrence: LocalDate?`, `pendingEdit: CalendarEvent?`,
 * `openEvent` (the occurrence) and `openNote` (the series).
 */
@OptIn(ExperimentalCoroutinesApi::class)
class RecurrenceViewModelTest {
    private val series = CalendarEvent(
        "s", "Daily", LocalDateTime(2026, 12, 21, 9, 0), LocalDateTime(2026, 12, 21, 10, 0),
        recurrence = Recurrence(Frequency.DAILY, end = RecurrenceEnd.Count(5)),
    )
    private val alone = CalendarEvent(
        "alone", "Changed alone", LocalDateTime(2026, 12, 22, 15, 0), LocalDateTime(2026, 12, 22, 16, 0),
        extraFrontmatter = listOf("recurrence-id: 2026-12-22"),
    )

    @BeforeTest fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())
    @AfterTest fun tearDown() = Dispatchers.resetMain()

    private fun vm(repo: FakeCalendarRepository) =
        CalendarViewModel(repo, Today { LocalDate(2026, 12, 21) }, CurrentTime { LocalTime(8, 0) })

    private fun CalendarViewModel.act(vararg actions: CalendarAction) = actions.forEach { onAction(it) }

    private fun dec(day: Int) = LocalDate(2026, 12, day)

    private fun occurrence(day: Int) = occurrencesBetween(series, dec(day), dec(day)).single()

    private fun shown(e: CalendarEvent) = occurrencesBetween(e, dec(1), dec(31)).map { it.start.date.day }

    @Test
    fun opening_an_occurrence_shows_it_and_keeps_the_series_as_the_note_across_a_refresh() {
        val vm = vm(FakeCalendarRepository(listOf(series)))
        vm.act(CalendarAction.OpenEvent(occurrence(23)), CalendarAction.Refresh)
        val s = vm.state.value
        assertEquals(dec(23), s.openOccurrence)
        assertEquals(dec(23), s.openEvent?.start?.date)
        assertEquals(series, s.openNote)
    }

    @Test
    fun editing_an_occurrence_asks_the_scope_first() {
        val vm = vm(FakeCalendarRepository(listOf(series)))
        vm.onAction(CalendarAction.EditEvent(occurrence(23)))
        assertEquals(occurrence(23), vm.state.value.pendingEdit)
        assertNull(vm.state.value.editor)
        vm.onAction(CalendarAction.DismissEdit)
        assertNull(vm.state.value.pendingEdit)
        assertNull(vm.state.value.editor)
    }

    @Test
    fun editing_this_one_only_writes_a_standalone_note_and_excludes_the_date() {
        val repo = FakeCalendarRepository(listOf(series))
        val vm = vm(repo)
        vm.onAction(CalendarAction.EditEvent(occurrence(23), EditScope.THIS))
        val editor = assertNotNull(vm.state.value.editor)
        assertEquals(dec(23), editor.form.startDate)
        assertNull(editor.form.repeat)
        vm.act(CalendarAction.EditorEdit(FormEdit.Title("Only this")), CalendarAction.SaveEditor)
        assertNull(vm.state.value.editor)
        val note = repo.stored.single { it.id != "s" }
        assertEquals("Only this", note.title)
        assertNull(note.recurrence)
        assertTrue("recurrence-id: 2026-12-23" in note.extraFrontmatter)
        assertEquals(setOf(dec(23)), repo.stored.single { it.id == "s" }.exDates)
    }

    @Test
    fun editing_following_splits_the_series() {
        val repo = FakeCalendarRepository(listOf(series, alone))
        val vm = vm(repo)
        vm.onAction(CalendarAction.EditEvent(occurrence(23), EditScope.FOLLOWING))
        assertEquals(Frequency.DAILY, vm.state.value.editor?.form?.repeat)
        vm.act(CalendarAction.EditorEdit(FormEdit.Title("Later")), CalendarAction.SaveEditor)
        assertEquals(listOf(21, 22), shown(repo.stored.single { it.id == "s" }))
        assertEquals(listOf(23, 24, 25), shown(repo.stored.single { it.title == "Later" }))
        assertEquals(alone, repo.stored.single { it.id == "alone" })
    }

    @Test
    fun editing_all_opens_the_series_and_repeat_none_drops_the_rule() {
        val repo = FakeCalendarRepository(listOf(series.copy(exDates = setOf(dec(22))), alone))
        val vm = vm(repo)
        vm.onAction(CalendarAction.EditEvent(occurrence(23), EditScope.ALL))
        assertEquals(dec(21), vm.state.value.editor?.form?.startDate)
        vm.act(CalendarAction.EditorEdit(FormEdit.Repeat(null)), CalendarAction.SaveEditor)
        val saved = repo.stored.single { it.id == "s" }
        assertNull(saved.recurrence)
        assertTrue(saved.exDates.isEmpty())
        assertEquals(alone, repo.stored.single { it.id == "alone" })
    }

    private fun failingSecondWrite(scope: EditScope) = runTest {
        val repo = FakeCalendarRepository(listOf(series)).apply { saveFailWhen = { it.id == "s" } }
        val vm = vm(repo)
        vm.act(
            CalendarAction.EditEvent(occurrence(23), scope),
            CalendarAction.EditorEdit(FormEdit.Title("X")),
            CalendarAction.SaveEditor,
        )
        assertEquals(2, repo.saveCalls.size)
        assertEquals(listOf(series), repo.stored)
        assertEquals(false, vm.state.value.editor?.saving)
        assertEquals(CalendarUiEvent.SaveFailed, vm.events.first())
    }

    @Test fun a_failed_second_write_of_this_only_is_rolled_back_and_reported() = failingSecondWrite(EditScope.THIS)

    @Test fun a_failed_second_write_of_following_is_rolled_back_and_reported() = failingSecondWrite(EditScope.FOLLOWING)

    private fun delete(scope: EditScope, repo: FakeCalendarRepository, day: Int = 23) {
        vm(repo).act(CalendarAction.AskDelete(occurrence(day)), CalendarAction.DeleteEvent(occurrence(day), scope))
    }

    @Test
    fun deleting_this_one_only_excludes_the_date() {
        val repo = FakeCalendarRepository(listOf(series, alone))
        delete(EditScope.THIS, repo)
        assertEquals(listOf(21, 22, 24, 25), shown(repo.stored.single { it.id == "s" }))
        assertEquals(alone, repo.stored.single { it.id == "alone" })
    }

    @Test
    fun deleting_the_last_remaining_occurrence_deletes_the_note() {
        val only23 = series.copy(exDates = setOf(dec(21), dec(22), dec(24), dec(25)))
        val repo = FakeCalendarRepository(listOf(only23))
        delete(EditScope.THIS, repo)
        assertTrue(repo.stored.isEmpty())
    }

    @Test
    fun deleting_following_ends_the_series_the_day_before() {
        val repo = FakeCalendarRepository(listOf(series, alone))
        delete(EditScope.FOLLOWING, repo)
        assertEquals(listOf(21, 22), shown(repo.stored.single { it.id == "s" }))
        assertEquals(alone, repo.stored.single { it.id == "alone" })
    }

    @Test
    fun deleting_all_removes_the_series_and_keeps_the_events_changed_alone() {
        val repo = FakeCalendarRepository(listOf(series, alone))
        delete(EditScope.ALL, repo)
        assertEquals(listOf(alone), repo.stored)
    }
}
