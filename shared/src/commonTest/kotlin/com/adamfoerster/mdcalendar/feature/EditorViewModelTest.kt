package com.adamfoerster.mdcalendar.feature

import com.adamfoerster.mdcalendar.core.domain.CalendarEvent
import com.adamfoerster.mdcalendar.core.domain.CurrentTime
import com.adamfoerster.mdcalendar.core.domain.EventCategory
import com.adamfoerster.mdcalendar.core.domain.Today
import com.adamfoerster.mdcalendar.feature.calendar.CalendarAction
import com.adamfoerster.mdcalendar.feature.calendar.CalendarUiEvent
import com.adamfoerster.mdcalendar.feature.calendar.CalendarViewModel
import com.adamfoerster.mdcalendar.feature.calendar.DateField
import com.adamfoerster.mdcalendar.feature.calendar.EditorError
import com.adamfoerster.mdcalendar.feature.calendar.EventForm
import com.adamfoerster.mdcalendar.feature.calendar.FormEdit
import com.adamfoerster.mdcalendar.feature.calendar.ViewMode
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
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
import java.io.IOException
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The editor state machine of [CalendarViewModel] (AC8-13). Today = 2026-12-15, 15:23. */
@OptIn(ExperimentalCoroutinesApi::class)
class EditorViewModelTest {
    private val today = Today { LocalDate(2026, 12, 15) }
    private val currentTime = CurrentTime { LocalTime(15, 23) }
    private val ev = CalendarEvent(
        id = "ev-a", title = "A",
        start = LocalDateTime(2026, 12, 15, 9, 0), end = LocalDateTime(2026, 12, 15, 10, 0),
        extraFrontmatter = listOf("alarm: -30m", "tags: [a, b]"),
    )

    @BeforeTest fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())
    @AfterTest fun tearDown() = Dispatchers.resetMain()

    private fun vm(repo: FakeCalendarRepository = FakeCalendarRepository(listOf(ev))) = CalendarViewModel(repo, today, currentTime)

    private fun CalendarViewModel.act(vararg actions: CalendarAction) = actions.forEach { onAction(it) }

    /** A marker that proves nothing else was emitted before it. */
    private suspend fun CalendarViewModel.nextEventAfterMarker(): CalendarUiEvent {
        onAction(CalendarAction.UseDefaultFolder)
        return events.first()
    }

    // ---- AC8 ----

    @Test
    fun editing_an_event_opens_a_clean_editor_with_its_form() {
        val vm = vm()
        vm.onAction(CalendarAction.EditEvent(ev))
        val e = vm.state.value.editor!!
        assertEquals(ev, e.original)
        assertEquals(EventForm.from(ev), e.form)
        assertFalse(e.isNew)
        assertFalse(e.dirty)
        assertEquals(emptySet(), e.errors)
        assertNull(e.picker)
        assertFalse(e.confirmDiscard)
        assertFalse(e.saving)
    }

    @Test
    fun a_new_event_opens_untitled_and_clean_on_the_day_in_view_with_no_category() {
        val vm = vm()
        vm.act(CalendarAction.SelectDay(LocalDate(2026, 12, 20)), CalendarAction.NewEvent)
        val e = vm.state.value.editor!!
        assertTrue(e.isNew)
        assertFalse(e.dirty)
        assertEquals("", e.form.title)
        assertNull(e.form.category)
        assertEquals(LocalDate(2026, 12, 20), e.form.startDate)
        assertEquals("09:00", e.form.startTime)
        assertEquals("10:00", e.form.endTime)
    }

    @Test
    fun typing_makes_the_form_dirty_and_reverting_makes_it_clean_again() {
        val vm = vm()
        vm.act(CalendarAction.EditEvent(ev), CalendarAction.EditorEdit(FormEdit.Title("AB")))
        assertTrue(vm.state.value.editor!!.dirty)
        vm.onAction(CalendarAction.EditorEdit(FormEdit.Title("A")))
        assertFalse(vm.state.value.editor!!.dirty)
        vm.act(CalendarAction.EditorEdit(FormEdit.AllDay(true)), CalendarAction.EditorEdit(FormEdit.AllDay(false)))
        assertFalse(vm.state.value.editor!!.dirty)
    }

    // ---- AC9 ----

    @Test
    fun saving_with_errors_sets_them_and_does_not_touch_the_repository() {
        val repo = FakeCalendarRepository()
        val vm = vm(repo)
        vm.act(
            CalendarAction.NewEvent,
            CalendarAction.EditorEdit(FormEdit.Title("   ")),
            CalendarAction.EditorEdit(FormEdit.StartTime("ab")),
            CalendarAction.SaveEditor,
        )
        val e = vm.state.value.editor!!
        assertEquals(setOf(EditorError.TitleRequired, EditorError.InvalidStartTime), e.errors)
        assertFalse(e.saving)
        assertTrue(repo.saveCalls.isEmpty())
    }

    @Test
    fun an_edit_drops_only_the_errors_the_new_form_no_longer_has() {
        val vm = vm(FakeCalendarRepository())
        vm.act(
            CalendarAction.NewEvent,
            CalendarAction.EditorEdit(FormEdit.StartTime("20:00")),
            CalendarAction.EditorEdit(FormEdit.CommitStartTime), // focus leaves the start field before the end is typed
            CalendarAction.EditorEdit(FormEdit.EndTime("19:00")),
            CalendarAction.SaveEditor,
        )
        assertEquals(setOf(EditorError.TitleRequired, EditorError.EndBeforeStart), vm.state.value.editor!!.errors)
        vm.onAction(CalendarAction.EditorEdit(FormEdit.Title("Dentist")))
        assertEquals(setOf(EditorError.EndBeforeStart), vm.state.value.editor!!.errors)
        vm.onAction(CalendarAction.EditorEdit(FormEdit.EndTime("21:00")))
        assertEquals(emptySet(), vm.state.value.editor!!.errors)
    }

    @Test
    fun the_date_picker_opens_for_a_field_applies_the_pick_and_closes() {
        val vm = vm()
        vm.act(CalendarAction.EditEvent(ev), CalendarAction.OpenDatePicker(DateField.START))
        assertEquals(DateField.START, vm.state.value.editor!!.picker)
        vm.onAction(CalendarAction.PickDate(LocalDate(2026, 12, 20)))
        var e = vm.state.value.editor!!
        assertNull(e.picker)
        assertEquals(LocalDate(2026, 12, 20), e.form.startDate)
        assertEquals(LocalDate(2026, 12, 20), e.form.endDate) // moved with the start
        vm.act(CalendarAction.OpenDatePicker(DateField.END), CalendarAction.PickDate(LocalDate(2026, 12, 22)))
        e = vm.state.value.editor!!
        assertNull(e.picker)
        assertEquals(LocalDate(2026, 12, 20), e.form.startDate)
        assertEquals(LocalDate(2026, 12, 22), e.form.endDate)
        vm.act(CalendarAction.OpenDatePicker(DateField.END), CalendarAction.DismissDatePicker)
        e = vm.state.value.editor!!
        assertNull(e.picker)
        assertEquals(LocalDate(2026, 12, 22), e.form.endDate)
    }

    // ---- AC10: close / Back ----

    @Test
    fun a_clean_editor_closes_at_once_and_a_dirty_one_asks_first() {
        val clean = vm()
        clean.act(CalendarAction.EditEvent(ev), CalendarAction.RequestCloseEditor)
        assertNull(clean.state.value.editor)

        val dirty = vm()
        dirty.act(CalendarAction.EditEvent(ev), CalendarAction.EditorEdit(FormEdit.Title("X")), CalendarAction.RequestCloseEditor)
        val e = dirty.state.value.editor!!
        assertTrue(e.confirmDiscard)
        assertEquals("X", e.form.title)
    }

    @Test
    fun keep_editing_hides_the_confirmation_and_discard_closes_the_editor() {
        val vm = vm()
        vm.act(CalendarAction.EditEvent(ev), CalendarAction.EditorEdit(FormEdit.Title("X")), CalendarAction.RequestCloseEditor)
        vm.onAction(CalendarAction.KeepEditing)
        assertFalse(vm.state.value.editor!!.confirmDiscard)
        assertEquals("X", vm.state.value.editor!!.form.title)
        vm.act(CalendarAction.RequestCloseEditor, CalendarAction.DiscardChanges)
        assertNull(vm.state.value.editor)
        assertEquals(listOf(ev), vm.state.value.events)
    }

    private data class BackCase(
        val name: String,
        val dirty: Boolean,
        val picker: Boolean,
        val confirm: Boolean,
        val expectEditor: Boolean,
        val expectPicker: Boolean,
        val expectConfirm: Boolean,
    )

    @Test
    fun back_closes_the_picker_first_then_the_confirmation_then_asks_or_closes() {
        val table = listOf(
            BackCase("clean, nothing open -> closes", dirty = false, picker = false, confirm = false, expectEditor = false, expectPicker = false, expectConfirm = false),
            BackCase("dirty, nothing open -> asks", dirty = true, picker = false, confirm = false, expectEditor = true, expectPicker = false, expectConfirm = true),
            BackCase("clean, picker open -> closes the picker only", dirty = false, picker = true, confirm = false, expectEditor = true, expectPicker = false, expectConfirm = false),
            BackCase("dirty, picker open -> closes the picker only", dirty = true, picker = true, confirm = false, expectEditor = true, expectPicker = false, expectConfirm = false),
            BackCase("dirty, confirmation shown -> keep editing", dirty = true, picker = false, confirm = true, expectEditor = true, expectPicker = false, expectConfirm = false),
        )
        for (c in table) {
            val vm = vm()
            vm.onAction(CalendarAction.EditEvent(ev))
            if (c.dirty) vm.onAction(CalendarAction.EditorEdit(FormEdit.Title("X")))
            if (c.confirm) vm.onAction(CalendarAction.RequestCloseEditor)
            if (c.picker) vm.onAction(CalendarAction.OpenDatePicker(DateField.START))
            vm.onAction(CalendarAction.EditorBack)
            val e = vm.state.value.editor
            assertEquals(c.expectEditor, e != null, c.name)
            if (e != null) {
                assertEquals(c.expectPicker, e.picker != null, "${c.name}: picker")
                assertEquals(c.expectConfirm, e.confirmDiscard, "${c.name}: confirmation")
            }
        }
    }

    @Test
    fun back_twice_on_a_dirty_form_keeps_the_editor_and_a_third_back_asks_again() {
        val vm = vm()
        vm.act(CalendarAction.EditEvent(ev), CalendarAction.EditorEdit(FormEdit.Title("X")), CalendarAction.EditorBack)
        assertTrue(vm.state.value.editor!!.confirmDiscard)
        vm.onAction(CalendarAction.EditorBack)
        assertFalse(vm.state.value.editor!!.confirmDiscard)
        vm.onAction(CalendarAction.EditorBack)
        assertTrue(vm.state.value.editor!!.confirmDiscard)
    }

    // ---- AC11: saving ----

    @Test
    fun saving_an_edit_writes_once_keeps_the_id_and_the_unknown_frontmatter_and_says_nothing() = runTest {
        val repo = FakeCalendarRepository(listOf(ev))
        val vm = vm(repo)
        vm.act(CalendarAction.OpenEvent(ev), CalendarAction.EditEvent(ev), CalendarAction.EditorEdit(FormEdit.Title("A2")), CalendarAction.SaveEditor)
        val sent = repo.saveCalls.single()
        assertEquals("ev-a", sent.id)
        assertEquals("A2", sent.title)
        assertEquals(listOf("alarm: -30m", "tags: [a, b]"), sent.extraFrontmatter)
        val s = vm.state.value
        assertNull(s.editor)
        assertEquals("ev-a", s.openEventId)
        assertEquals("A2", s.openEvent?.title)
        assertEquals(LocalDate(2026, 12, 15), s.cursor)
        // No Created for an edit: the first thing that comes out is the marker.
        assertEquals(CalendarUiEvent.UsingDefaultFolder, vm.nextEventAfterMarker())
    }

    @Test
    fun saving_a_new_event_sends_an_empty_id_moves_to_its_day_and_says_created() = runTest {
        val repo = FakeCalendarRepository()
        val vm = vm(repo)
        vm.act(
            CalendarAction.SetViewMode(ViewMode.WEEK),
            CalendarAction.NewEvent,
            CalendarAction.EditorEdit(FormEdit.Title("Dentist")),
            CalendarAction.OpenDatePicker(DateField.START),
            CalendarAction.PickDate(LocalDate(2027, 1, 8)),
            CalendarAction.SaveEditor,
        )
        assertEquals("", repo.saveCalls.single().id)
        val s = vm.state.value
        assertNull(s.editor)
        assertEquals(LocalDate(2027, 1, 8), s.cursor)
        assertEquals(LocalDate(2027, 1, 8), s.selectedDay)
        assertEquals(ViewMode.WEEK, s.viewMode)
        assertEquals("Dentist", s.events.single().title)
        assertEquals(CalendarUiEvent.Created, vm.events.first())
    }

    @Test
    fun the_viewmodel_follows_the_id_the_repository_returns_for_the_open_event() {
        val repo = FakeCalendarRepository(listOf(ev)).apply { saveIdOverride = "ev-a~1" }
        val vm = vm(repo)
        vm.act(CalendarAction.OpenEvent(ev), CalendarAction.EditEvent(ev), CalendarAction.EditorEdit(FormEdit.Title("Z")), CalendarAction.SaveEditor)
        assertEquals("ev-a~1", vm.state.value.openEventId)
    }

    @Test
    fun a_second_save_while_the_first_is_running_is_ignored() = runTest {
        val gate = CompletableDeferred<Unit>()
        val repo = FakeCalendarRepository().apply { saveGate = gate }
        val vm = vm(repo)
        vm.act(CalendarAction.NewEvent, CalendarAction.EditorEdit(FormEdit.Title("Once")), CalendarAction.SaveEditor)
        assertTrue(vm.state.value.editor!!.saving)
        vm.act(CalendarAction.SaveEditor, CalendarAction.SaveEditor)
        assertEquals(1, repo.saveCalls.size)
        gate.complete(Unit)
        assertEquals(1, repo.saveCalls.size)
        assertEquals(1, repo.stored.size)
        assertNull(vm.state.value.editor)
        assertEquals(CalendarUiEvent.Created, vm.events.first())
    }

    @Test
    fun a_failed_save_keeps_the_editor_and_the_form_clears_saving_and_can_be_retried() = runTest {
        val repo = FakeCalendarRepository().apply { failSave = true }
        val vm = vm(repo)
        vm.act(CalendarAction.NewEvent, CalendarAction.EditorEdit(FormEdit.Title("Retry")), CalendarAction.SaveEditor)
        val e = vm.state.value.editor!!
        assertFalse(e.saving)
        assertEquals("Retry", e.form.title)
        assertEquals(CalendarUiEvent.SaveFailed, vm.events.first())
        repo.failSave = false
        vm.onAction(CalendarAction.SaveEditor)
        assertNull(vm.state.value.editor)
        assertEquals(2, repo.saveCalls.size)
        assertEquals(1, repo.stored.size)
    }

    @Test
    fun any_exception_from_the_repository_is_a_snackbar_not_a_crash() = runTest {
        for (failure in listOf(IllegalStateException("provider gone"), IOException("io"), SecurityException("permission"))) {
            val repo = FakeCalendarRepository().apply { saveFailure = failure }
            val vm = vm(repo)
            vm.act(CalendarAction.NewEvent, CalendarAction.EditorEdit(FormEdit.Title("T")), CalendarAction.SaveEditor)
            assertNotNull(vm.state.value.editor, "$failure keeps the editor")
            assertFalse(vm.state.value.editor!!.saving, "$failure clears saving")
            assertEquals(CalendarUiEvent.SaveFailed, vm.events.first(), "$failure")
        }
    }

    @Test
    fun a_cancellation_is_not_reported_as_a_failed_save() = runTest {
        val repo = FakeCalendarRepository().apply { saveFailure = CancellationException("scope gone") }
        val vm = vm(repo)
        vm.act(CalendarAction.NewEvent, CalendarAction.EditorEdit(FormEdit.Title("T")), CalendarAction.SaveEditor)
        // Rethrown, so no SaveFailed: the next thing out is the marker.
        assertEquals(CalendarUiEvent.UsingDefaultFolder, vm.nextEventAfterMarker())
    }

    // ---- AC12: refresh never crashes ----

    @Test
    fun a_listing_failure_after_a_save_keeps_the_old_list_closes_the_editor_and_says_load_failed() = runTest {
        val repo = FakeCalendarRepository(listOf(ev))
        val vm = vm(repo)
        assertEquals(listOf(ev), vm.state.value.events)
        repo.listFailure = IllegalStateException("tree vanished")
        vm.act(CalendarAction.EditEvent(ev), CalendarAction.EditorEdit(FormEdit.Title("A2")), CalendarAction.SaveEditor)
        val s = vm.state.value
        assertNull(s.editor)
        assertEquals(listOf(ev), s.events)
        assertEquals(CalendarUiEvent.LoadFailed, vm.events.first())
    }

    @Test
    fun a_listing_failure_at_start_up_or_on_refresh_does_not_crash() = runTest {
        val repo = FakeCalendarRepository(listOf(ev)).apply { listFailure = IllegalStateException("denied") }
        val vm = vm(repo)
        assertTrue(vm.state.value.events.isEmpty())
        assertEquals(CalendarUiEvent.LoadFailed, vm.events.first())
        repo.listFailure = null
        vm.onAction(CalendarAction.Refresh)
        assertEquals(listOf(ev), vm.state.value.events)
        repo.listFailure = IOException("again")
        vm.onAction(CalendarAction.Refresh)
        assertEquals(listOf(ev), vm.state.value.events)
        assertEquals(CalendarUiEvent.LoadFailed, vm.events.first())
    }

    // ---- AC13 ----

    @Test
    fun tick_and_refresh_leave_an_open_editor_untouched() {
        val vm = vm()
        vm.act(CalendarAction.EditEvent(ev), CalendarAction.EditorEdit(FormEdit.Title("Typed")), CalendarAction.OpenDatePicker(DateField.END))
        val before = vm.state.value.editor
        vm.act(CalendarAction.Tick, CalendarAction.Refresh)
        assertEquals(before, vm.state.value.editor)
    }

    @Test
    fun deleting_from_the_desktop_editor_confirms_and_closes_it() = runTest {
        val repo = FakeCalendarRepository(listOf(ev))
        val vm = vm(repo)
        vm.act(CalendarAction.EditEvent(ev))
        vm.onAction(CalendarAction.AskDelete(vm.state.value.editor!!.original))
        assertEquals(ev, vm.state.value.pendingDelete)
        vm.onAction(CalendarAction.DeleteEvent(ev))
        assertNull(vm.state.value.editor)
        assertTrue(repo.stored.isEmpty())
        assertEquals(CalendarUiEvent.Deleted, vm.events.first())
    }

    @Test
    fun an_edit_that_changes_the_category_is_saved_with_it() {
        val repo = FakeCalendarRepository(listOf(ev))
        val vm = vm(repo)
        vm.act(CalendarAction.EditEvent(ev), CalendarAction.EditorEdit(FormEdit.Category(EventCategory.FAMILY)), CalendarAction.SaveEditor)
        assertEquals(EventCategory.FAMILY, repo.stored.single().category)
    }

    // ---- Review MUST 1 through the ViewModel ----

    @Test
    fun retyping_the_start_of_a_new_event_and_committing_saves_a_valid_19_30_to_20_30() = runTest {
        val repo = FakeCalendarRepository()
        val vm = vm(repo)
        vm.act(CalendarAction.NewEvent, CalendarAction.EditorEdit(FormEdit.Title("Dinner")))
        for (typed in listOf("", "1", "19", "193", "1930")) {
            vm.onAction(CalendarAction.EditorEdit(FormEdit.StartTime(typed)))
            assertEquals("10:00", vm.state.value.editor!!.form.endTime, "after '$typed'")
        }
        vm.act(CalendarAction.EditorEdit(FormEdit.CommitStartTime), CalendarAction.SaveEditor)
        assertNull(vm.state.value.editor)
        val saved = repo.saveCalls.single()
        assertEquals(LocalDateTime(2026, 12, 15, 19, 30), saved.start)
        assertEquals(LocalDateTime(2026, 12, 15, 20, 30), saved.end)
        assertEquals(CalendarUiEvent.Created, vm.events.first())
    }

    @Test
    fun retyping_the_start_of_an_existing_event_keeps_its_duration_after_the_commit() {
        val vm = vm()
        vm.act(CalendarAction.EditEvent(ev))
        for (typed in listOf("", "1", "19", "193", "1930")) vm.onAction(CalendarAction.EditorEdit(FormEdit.StartTime(typed)))
        vm.onAction(CalendarAction.EditorEdit(FormEdit.CommitStartTime))
        val f = vm.state.value.editor!!.form
        assertEquals("19:30", f.startTime)
        assertEquals("20:30", f.endTime) // the original is 09:00-10:00, one hour
        assertTrue(vm.state.value.editor!!.dirty)
    }
}
