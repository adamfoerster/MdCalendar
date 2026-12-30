package com.adamfoerster.mdcalendar.feature

import com.adamfoerster.mdcalendar.core.domain.CalendarEvent
import com.adamfoerster.mdcalendar.core.domain.CurrentTime
import com.adamfoerster.mdcalendar.core.domain.EventCategory
import com.adamfoerster.mdcalendar.core.domain.FolderChange
import com.adamfoerster.mdcalendar.core.domain.PendingWrites
import com.adamfoerster.mdcalendar.core.domain.Today
import com.adamfoerster.mdcalendar.feature.calendar.CalendarAction
import com.adamfoerster.mdcalendar.feature.calendar.CalendarUiEvent
import com.adamfoerster.mdcalendar.feature.calendar.CalendarViewModel
import com.adamfoerster.mdcalendar.feature.calendar.FormEdit
import com.adamfoerster.mdcalendar.feature.calendar.ViewMode
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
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
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class CalendarViewModelTest {
    private var clockDate = LocalDate(2026, 12, 15)
    private var clockTime = LocalTime(15, 23)
    private val today = Today { clockDate }
    private val currentTime = CurrentTime { clockTime }
    private val ev = CalendarEvent(
        id = "ev-a", title = "A",
        start = LocalDateTime(2026, 12, 15, 9, 0), end = LocalDateTime(2026, 12, 15, 10, 0),
    )

    @BeforeTest fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())
    @AfterTest fun tearDown() = Dispatchers.resetMain()

    private fun vm(repo: FakeCalendarRepository = FakeCalendarRepository()) = CalendarViewModel(repo, today, currentTime)

    @Test
    fun `starts on today in month view and loads the events`() {
        val vm = vm(FakeCalendarRepository(listOf(ev)))
        val s = vm.state.value
        assertEquals(LocalDate(2026, 12, 15), s.cursor)
        assertEquals(ViewMode.MONTH, s.viewMode)
        assertEquals(listOf(ev), s.events)
    }

    @Test
    fun `month navigation moves the cursor and clamps the day`() {
        val vm = vm()
        vm.onAction(CalendarAction.NextMonth)
        assertEquals(LocalDate(2027, 1, 15), vm.state.value.cursor)
        vm.onAction(CalendarAction.PreviousMonth)
        vm.onAction(CalendarAction.PreviousMonth)
        assertEquals(LocalDate(2026, 11, 15), vm.state.value.cursor)
    }

    @Test
    fun `opening a day selects it and switches to the day view`() {
        val vm = vm()
        vm.onAction(CalendarAction.OpenDay(LocalDate(2026, 12, 25)))
        val s = vm.state.value
        assertEquals(ViewMode.DAY, s.viewMode)
        assertEquals(LocalDate(2026, 12, 25), s.dayInView)
        assertEquals(LocalDate(2026, 12, 25), s.cursor)
    }

    @Test
    fun `today button goes back to today and selects it`() {
        val vm = vm()
        vm.onAction(CalendarAction.NextMonth)
        vm.onAction(CalendarAction.GoToToday)
        assertEquals(LocalDate(2026, 12, 15), vm.state.value.cursor)
        assertEquals(LocalDate(2026, 12, 15), vm.state.value.selectedDay)
    }

    @Test
    fun `a new event starts at 9 to 10 on the day in view`() {
        val vm = vm()
        vm.onAction(CalendarAction.OpenDay(LocalDate(2026, 12, 20)))
        vm.onAction(CalendarAction.NewEvent)
        val e = vm.state.value.editor!!
        assertTrue(e.isNew)
        assertEquals("", e.original.id)
        assertEquals(LocalDateTime(2026, 12, 20, 9, 0), e.original.start)
        assertEquals(LocalDateTime(2026, 12, 20, 10, 0), e.original.end)
        assertEquals(LocalDate(2026, 12, 20), e.form.startDate)
        assertEquals("09:00", e.form.startTime)
        assertEquals("10:00", e.form.endTime)
    }

    @Test
    fun `saving stores the event, closes the editor and shows it in the state`() {
        val repo = FakeCalendarRepository()
        val vm = vm(repo)
        vm.onAction(CalendarAction.NewEvent)
        vm.onAction(CalendarAction.EditorEdit(FormEdit.Title("A")))
        vm.onAction(CalendarAction.SaveEditor)
        assertNull(vm.state.value.editor)
        val saved = vm.state.value.events.single()
        assertEquals("A", saved.title)
        assertEquals(LocalDateTime(2026, 12, 15, 9, 0), saved.start)
        assertEquals(LocalDateTime(2026, 12, 15, 10, 0), saved.end)
    }

    @Test
    fun `a failing save keeps the editor open and reports it`() = runTest {
        val repo = FakeCalendarRepository().apply { failSave = true }
        val vm = vm(repo)
        vm.onAction(CalendarAction.EditEvent(ev))
        vm.onAction(CalendarAction.EditorEdit(FormEdit.Title("A2")))
        vm.onAction(CalendarAction.SaveEditor)
        val editor = vm.state.value.editor!!
        assertEquals(ev, editor.original)
        assertEquals("A2", editor.form.title)
        assertEquals(CalendarUiEvent.SaveFailed, vm.events.first())
    }

    @Test
    fun `deleting removes the event and closes the editor`() {
        val vm = vm(FakeCalendarRepository(listOf(ev)))
        vm.onAction(CalendarAction.EditEvent(ev))
        vm.onAction(CalendarAction.DeleteEvent(ev))
        assertNull(vm.state.value.editor)
        assertTrue(vm.state.value.events.isEmpty())
    }

    @Test
    fun `choosing a folder and going back to the default`() = runTest {
        val repo = FakeCalendarRepository()
        val vm = vm(repo)
        vm.onAction(CalendarAction.SetFolder("content://tree/x", "Agenda"))
        assertEquals("Agenda", vm.state.value.folderLabel)
        assertEquals(CalendarUiEvent.FolderChanged, vm.events.first())
        vm.onAction(CalendarAction.UseDefaultFolder)
        assertNull(vm.state.value.folderLabel)
        assertEquals(CalendarUiEvent.UsingDefaultFolder, vm.events.first())
    }

    @Test
    fun `saving keeps the category and the unknown frontmatter`() {
        val repo = FakeCalendarRepository()
        val vm = vm(repo)
        val e = ev.copy(
            category = EventCategory.STUDY,
            extraFrontmatter = listOf("tags: [x]"),
        )
        vm.onAction(CalendarAction.EditEvent(e))
        vm.onAction(CalendarAction.EditorEdit(FormEdit.Title("A2")))
        vm.onAction(CalendarAction.SaveEditor)
        assertEquals(listOf(e.copy(title = "A2")), vm.state.value.events)
    }

    @Test
    fun `selecting a day sets cursor and selection, keeps the month view, and new event starts there`() {
        val vm = vm()
        vm.onAction(CalendarAction.SelectDay(LocalDate(2026, 12, 20)))
        val s = vm.state.value
        assertEquals(LocalDate(2026, 12, 20), s.selectedDay)
        assertEquals(LocalDate(2026, 12, 20), s.cursor)
        assertEquals(ViewMode.MONTH, s.viewMode)
        vm.onAction(CalendarAction.NewEvent)
        assertEquals(LocalDateTime(2026, 12, 20, 9, 0), vm.state.value.editor?.original?.start)
        assertEquals(LocalDate(2026, 12, 20), vm.state.value.editor?.form?.startDate)
    }

    @Test
    fun `selecting a day in another month moves the visible month`() {
        val vm = vm()
        vm.onAction(CalendarAction.SelectDay(LocalDate(2027, 1, 2)))
        val s = vm.state.value
        assertEquals(LocalDate(2027, 1, 2), s.cursor)
        assertEquals(LocalDate(2027, 1, 2), s.selectedDay)
        assertEquals(ViewMode.MONTH, s.viewMode)
    }

    @Test
    fun `month navigation also moves the selected day`() {
        val vm = vm()
        vm.onAction(CalendarAction.NextMonth)
        assertEquals(LocalDate(2027, 1, 15), vm.state.value.cursor)
        assertEquals(LocalDate(2027, 1, 15), vm.state.value.selectedDay)
        vm.onAction(CalendarAction.SelectDay(LocalDate(2027, 1, 31)))
        vm.onAction(CalendarAction.NextMonth)
        assertEquals(LocalDate(2027, 2, 28), vm.state.value.cursor)
        assertEquals(LocalDate(2027, 2, 28), vm.state.value.selectedDay)
    }

    @Test
    fun `starts with the current time of day`() {
        assertEquals(LocalTime(15, 23), vm().state.value.now)
    }

    @Test
    fun `next week moves cursor and selection by 7 days and keeps the view mode`() {
        val vm = vm()
        vm.onAction(CalendarAction.SetViewMode(ViewMode.WEEK))
        vm.onAction(CalendarAction.NextWeek)
        val s = vm.state.value
        assertEquals(LocalDate(2026, 12, 22), s.cursor)
        assertEquals(LocalDate(2026, 12, 22), s.selectedDay)
        assertEquals(ViewMode.WEEK, s.viewMode)
    }

    @Test
    fun `previous week twice goes back 14 days`() {
        val vm = vm()
        vm.onAction(CalendarAction.PreviousWeek)
        vm.onAction(CalendarAction.PreviousWeek)
        assertEquals(LocalDate(2026, 12, 1), vm.state.value.cursor)
        assertEquals(LocalDate(2026, 12, 1), vm.state.value.selectedDay)
    }

    @Test
    fun `next week crosses the year keeping the weekday`() {
        val vm = vm()
        vm.onAction(CalendarAction.SelectDay(LocalDate(2026, 12, 29)))
        vm.onAction(CalendarAction.NextWeek)
        assertEquals(LocalDate(2027, 1, 5), vm.state.value.cursor)
        assertEquals(LocalDate(2027, 1, 5), vm.state.value.selectedDay)
    }

    @Test
    fun `a new event in the week view starts on the selected day of the new week`() {
        val vm = vm()
        vm.onAction(CalendarAction.SetViewMode(ViewMode.WEEK))
        vm.onAction(CalendarAction.NextWeek)
        vm.onAction(CalendarAction.NewEvent)
        assertEquals(LocalDateTime(2026, 12, 22, 9, 0), vm.state.value.editor?.original?.start)
        assertEquals(LocalDate(2026, 12, 22), vm.state.value.editor?.form?.startDate)
    }

    @Test
    fun `tick refreshes today and now without moving the cursor`() {
        val vm = vm()
        clockDate = LocalDate(2026, 12, 16)
        clockTime = LocalTime(0, 1)
        vm.onAction(CalendarAction.Tick)
        val s = vm.state.value
        assertEquals(LocalDate(2026, 12, 16), s.today)
        assertEquals(LocalTime(0, 1), s.now)
        assertEquals(LocalDate(2026, 12, 15), s.cursor)
    }

    // ---- Day + Event screens (1.4.0) ----

    private val evB = CalendarEvent(
        id = "ev-b", title = "B",
        start = LocalDateTime(2026, 12, 17, 19, 0), end = LocalDateTime(2026, 12, 17, 20, 0),
    )

    private fun vmWith(vararg events: CalendarEvent) = vm(FakeCalendarRepository(events.toList()))

    @Test
    fun `opening an event without a day keeps the cursor and the view mode`() {
        val vm = vmWith(ev)
        vm.onAction(CalendarAction.OpenEvent(ev))
        val s = vm.state.value
        assertEquals("ev-a", s.openEventId)
        assertEquals(ev, s.openEvent)
        assertEquals(LocalDate(2026, 12, 15), s.cursor)
        assertEquals(ViewMode.MONTH, s.viewMode)
        assertNull(s.pendingDelete)
    }

    @Test
    fun `opening an event with a day switches to the day view on that date`() {
        val vm = vmWith(ev, evB)
        vm.onAction(CalendarAction.OpenEvent(evB, day = LocalDate(2026, 12, 17)))
        val s = vm.state.value
        assertEquals(ViewMode.DAY, s.viewMode)
        assertEquals(LocalDate(2026, 12, 17), s.cursor)
        assertEquals(LocalDate(2026, 12, 17), s.selectedDay)
        assertEquals(evB, s.openEvent)
    }

    @Test
    fun `closing the event clears only the open id`() {
        val vm = vmWith(ev)
        vm.onAction(CalendarAction.SetViewMode(ViewMode.WEEK))
        vm.onAction(CalendarAction.OpenEvent(ev))
        vm.onAction(CalendarAction.CloseEvent)
        val s = vm.state.value
        assertNull(s.openEventId)
        assertNull(s.openEvent)
        assertEquals(ViewMode.WEEK, s.viewMode)
        assertEquals(LocalDate(2026, 12, 15), s.cursor)
    }

    @Test
    fun `next day crosses the year and previous day comes back, keeping the view mode`() {
        val vm = vm()
        vm.onAction(CalendarAction.SelectDay(LocalDate(2026, 12, 31)))
        vm.onAction(CalendarAction.SetViewMode(ViewMode.DAY))
        vm.onAction(CalendarAction.NextDay)
        var s = vm.state.value
        assertEquals(LocalDate(2027, 1, 1), s.cursor)
        assertEquals(LocalDate(2027, 1, 1), s.selectedDay)
        assertEquals(ViewMode.DAY, s.viewMode)
        vm.onAction(CalendarAction.PreviousDay)
        s = vm.state.value
        assertEquals(LocalDate(2026, 12, 31), s.cursor)
        assertEquals(LocalDate(2026, 12, 31), s.selectedDay)
        assertEquals(ViewMode.DAY, s.viewMode)
    }

    @Test
    fun `day and view changes close the open event but tick and editor actions keep it`() {
        val closing = listOf(
            CalendarAction.PreviousDay, CalendarAction.NextDay,
            CalendarAction.PreviousWeek, CalendarAction.NextWeek,
            CalendarAction.PreviousMonth, CalendarAction.NextMonth,
            CalendarAction.SelectDay(LocalDate(2026, 12, 20)),
            CalendarAction.OpenDay(LocalDate(2026, 12, 20)),
            CalendarAction.GoToToday,
            CalendarAction.SetViewMode(ViewMode.WEEK),
        )
        for (action in closing) {
            val vm = vmWith(ev)
            vm.onAction(CalendarAction.OpenEvent(ev))
            assertEquals("ev-a", vm.state.value.openEventId, "precondition for $action")
            vm.onAction(action)
            assertNull(vm.state.value.openEventId, "$action closes the open event")
        }
        val keeping = listOf(
            CalendarAction.Tick, CalendarAction.EditEvent(ev), CalendarAction.RequestCloseEditor, CalendarAction.EditorBack,
            CalendarAction.Refresh,
        )
        for (action in keeping) {
            val vm = vmWith(ev)
            vm.onAction(CalendarAction.OpenEvent(ev))
            vm.onAction(action)
            assertEquals("ev-a", vm.state.value.openEventId, "$action keeps the open event")
        }
    }

    @Test
    fun `ask delete sets the pending event and dismiss clears it`() {
        val vm = vmWith(ev)
        vm.onAction(CalendarAction.AskDelete(ev))
        assertEquals(ev, vm.state.value.pendingDelete)
        vm.onAction(CalendarAction.DismissDelete)
        assertNull(vm.state.value.pendingDelete)
    }

    @Test
    fun `a confirmed delete removes the event, clears editing, pending and open, and says Deleted`() = runTest {
        val repo = FakeCalendarRepository(listOf(ev))
        val vm = vm(repo)
        vm.onAction(CalendarAction.OpenEvent(ev))
        vm.onAction(CalendarAction.EditEvent(ev))
        vm.onAction(CalendarAction.AskDelete(ev))
        vm.onAction(CalendarAction.DeleteEvent(ev))
        val s = vm.state.value
        assertTrue(repo.stored.isEmpty())
        assertTrue(s.events.isEmpty())
        assertNull(s.pendingDelete)
        assertNull(s.editor)
        assertNull(s.openEventId)
        assertEquals(CalendarUiEvent.Deleted, vm.events.first())
    }

    @Test
    fun `deleting another event leaves the open event open`() {
        val vm = vmWith(ev, evB)
        vm.onAction(CalendarAction.OpenEvent(ev))
        vm.onAction(CalendarAction.DeleteEvent(evB))
        assertEquals("ev-a", vm.state.value.openEventId)
    }

    @Test
    fun `a throwing delete does not crash, says DeleteFailed and keeps the event open`() = runTest {
        val repo = FakeCalendarRepository(listOf(ev)).apply { deleteFailure = IllegalStateException("provider gone") }
        val vm = vm(repo)
        vm.onAction(CalendarAction.OpenEvent(ev))
        vm.onAction(CalendarAction.EditEvent(ev))
        vm.onAction(CalendarAction.AskDelete(ev))
        vm.onAction(CalendarAction.DeleteEvent(ev))
        val s = vm.state.value
        assertEquals(CalendarUiEvent.DeleteFailed, vm.events.first())
        assertNull(s.pendingDelete)
        assertEquals("ev-a", s.openEventId)
        assertEquals(ev, s.editor?.original)
        assertEquals(listOf(ev), s.events)
    }

    @Test
    fun `saving the open event keeps it open and shows the saved values`() {
        val vm = vmWith(ev)
        vm.onAction(CalendarAction.OpenEvent(ev))
        vm.onAction(CalendarAction.EditEvent(ev))
        vm.onAction(CalendarAction.EditorEdit(FormEdit.Title("A2")))
        vm.onAction(CalendarAction.SaveEditor)
        assertEquals("ev-a", vm.state.value.openEventId)
        assertEquals("A2", vm.state.value.openEvent?.title)
        assertNull(vm.state.value.editor)
    }

    @Test
    fun `saving the open event follows the id the repository returns`() {
        val repo = FakeCalendarRepository(listOf(ev)).apply { saveIdOverride = "ev-renamed" }
        val vm = vm(repo)
        vm.onAction(CalendarAction.OpenEvent(ev))
        vm.onAction(CalendarAction.EditEvent(ev))
        vm.onAction(CalendarAction.EditorEdit(FormEdit.Title("Renamed")))
        vm.onAction(CalendarAction.SaveEditor)
        assertEquals("ev-renamed", vm.state.value.openEventId)
        assertEquals("Renamed", vm.state.value.openEvent?.title)
    }

    @Test
    fun `a refresh that no longer finds the open event closes it`() {
        val repo = FakeCalendarRepository(listOf(ev))
        val vm = vm(repo)
        vm.onAction(CalendarAction.OpenEvent(ev))
        repo.stored.clear()
        vm.onAction(CalendarAction.Refresh)
        assertNull(vm.state.value.openEventId)
    }

    // ---- cache, silent sync and folder changes (1.9.0) ----

    @Test
    fun `cached events show while the folder is still being read`() {
        val gate = CompletableDeferred<Unit>()
        val repo = FakeCalendarRepository(listOf(ev)).apply { cached = listOf(ev); listGate = gate }
        val vm = vm(repo)
        assertEquals(listOf(ev), vm.state.value.events)
        gate.complete(Unit)
        assertEquals(listOf(ev), vm.state.value.events)
    }

    @Test
    fun `a failed sync is silent and a failed refresh says load failed`() = runTest {
        val repo = FakeCalendarRepository(listOf(ev))
        val vm = vm(repo)
        repo.listFailure = IllegalStateException("gone")
        vm.onAction(CalendarAction.Sync)
        assertEquals(2, repo.listCalls)
        assertEquals(listOf(ev), vm.state.value.events)
        // A marker event: had the sync said anything, it would come first.
        repo.listFailure = null
        vm.onAction(CalendarAction.UseDefaultFolder)
        assertEquals(CalendarUiEvent.UsingDefaultFolder, vm.events.first())
        repo.listFailure = IllegalStateException("gone")
        vm.onAction(CalendarAction.Refresh)
        assertEquals(CalendarUiEvent.LoadFailed, vm.events.first())
    }

    @Test
    fun `a sync picks up what changed outside`() {
        val repo = FakeCalendarRepository()
        val vm = vm(repo)
        repo.stored += ev
        vm.onAction(CalendarAction.Sync)
        assertEquals(listOf(ev), vm.state.value.events)
    }

    @Test
    fun `a sync is skipped with the editor open`() {
        val repo = FakeCalendarRepository()
        val vm = vm(repo)
        vm.onAction(CalendarAction.NewEvent)
        vm.onAction(CalendarAction.Sync)
        assertEquals(1, repo.listCalls)
    }

    @Test
    fun `a sync is skipped while a check is running`() {
        val repo = FakeCalendarRepository().apply { listGate = CompletableDeferred() }
        val vm = vm(repo)
        vm.onAction(CalendarAction.Sync)
        assertEquals(1, repo.listCalls)
    }

    @Test
    fun `a folder change empties the events at once`() = runTest {
        val repo = FakeCalendarRepository(listOf(ev))
        val vm = vm(repo)
        repo.listGate = CompletableDeferred()
        vm.onAction(CalendarAction.SetFolder("content://b", "b"))
        assertEquals(emptyList(), vm.state.value.events)
        repo.listGate?.complete(Unit)
        assertEquals(CalendarUiEvent.FolderChanged, vm.events.first())
    }

    private fun blocked(action: CalendarAction) = runTest {
        val repo = FakeCalendarRepository(listOf(ev)).apply { folder = "content://a" to "a" }
        val vm = vm(repo)
        repo.folderChange = FolderChange.Blocked(2)
        vm.onAction(action)
        assertEquals(listOf(ev), vm.state.value.events)
        assertEquals("a", vm.state.value.folderLabel)
        // A marker after it: nothing but the refusal was said for the change.
        repo.listFailure = IllegalStateException("marker")
        vm.onAction(CalendarAction.Refresh)
        assertEquals(listOf(CalendarUiEvent.FolderChangeBlocked(2), CalendarUiEvent.LoadFailed), vm.events.take(2).toList())
    }

    @Test
    fun `a blocked folder change keeps everything and says how many wait`() {
        blocked(CalendarAction.SetFolder("content://b", "b"))
    }

    @Test
    fun `a blocked change to the default folder keeps everything`() {
        blocked(CalendarAction.UseDefaultFolder)
    }

    @Test
    fun `events are read again when the queue empties`() {
        val repo = FakeCalendarRepository()
        val vm = vm(repo)
        repo.pendingWrites.value = PendingWrites(1, failing = false)
        repo.stored += ev
        repo.pendingWrites.value = PendingWrites(0, failing = false)
        assertEquals(listOf(ev), vm.state.value.events)
    }
}
