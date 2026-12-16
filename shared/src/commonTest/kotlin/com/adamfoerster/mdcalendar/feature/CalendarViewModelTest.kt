package com.adamfoerster.mdcalendar.feature

import com.adamfoerster.mdcalendar.core.domain.CalendarEvent
import com.adamfoerster.mdcalendar.core.domain.CurrentTime
import com.adamfoerster.mdcalendar.core.domain.Today
import com.adamfoerster.mdcalendar.feature.calendar.CalendarAction
import com.adamfoerster.mdcalendar.feature.calendar.CalendarUiEvent
import com.adamfoerster.mdcalendar.feature.calendar.CalendarViewModel
import com.adamfoerster.mdcalendar.feature.calendar.ViewMode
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
        val e = vm.state.value.editing!!
        assertEquals("", e.id)
        assertEquals(LocalDateTime(2026, 12, 20, 9, 0), e.start)
        assertEquals(LocalDateTime(2026, 12, 20, 10, 0), e.end)
    }

    @Test
    fun `saving stores the event, closes the editor and shows it in the state`() {
        val repo = FakeCalendarRepository()
        val vm = vm(repo)
        vm.onAction(CalendarAction.NewEvent)
        vm.onAction(CalendarAction.SaveEvent(ev))
        assertNull(vm.state.value.editing)
        assertEquals(listOf(ev), vm.state.value.events)
    }

    @Test
    fun `a failing save keeps the editor open and reports it`() = runTest {
        val repo = FakeCalendarRepository().apply { failSave = true }
        val vm = vm(repo)
        vm.onAction(CalendarAction.EditEvent(ev))
        vm.onAction(CalendarAction.SaveEvent(ev))
        assertEquals(ev, vm.state.value.editing)
        assertEquals(CalendarUiEvent.SaveFailed, vm.events.first())
    }

    @Test
    fun `deleting removes the event and closes the editor`() {
        val vm = vm(FakeCalendarRepository(listOf(ev)))
        vm.onAction(CalendarAction.EditEvent(ev))
        vm.onAction(CalendarAction.DeleteEvent(ev))
        assertNull(vm.state.value.editing)
        assertTrue(vm.state.value.events.isEmpty())
    }

    @Test
    fun `importing reports how many were imported`() = runTest {
        val repo = FakeCalendarRepository().apply { importResult = 3 }
        val vm = vm(repo)
        vm.onAction(CalendarAction.ImportIcs("BEGIN:VCALENDAR\nBEGIN:VEVENT\nDTSTART:20261215T090000\nSUMMARY:A\nEND:VEVENT\nEND:VCALENDAR"))
        assertEquals(CalendarUiEvent.Imported(3), vm.events.first())
    }

    @Test
    fun `importing only duplicates says they already exist`() = runTest {
        val vm = vm(FakeCalendarRepository())
        vm.onAction(CalendarAction.ImportIcs("BEGIN:VCALENDAR\nBEGIN:VEVENT\nDTSTART:20261215T090000\nSUMMARY:A\nEND:VEVENT\nEND:VCALENDAR"))
        assertEquals(CalendarUiEvent.AllAlreadyExist, vm.events.first())
    }

    @Test
    fun `a file with no events is not sent to the repository`() = runTest {
        val repo = FakeCalendarRepository()
        val vm = vm(repo)
        vm.onAction(CalendarAction.ImportIcs("BEGIN:VCALENDAR\nEND:VCALENDAR"))
        assertEquals(CalendarUiEvent.NoEventsInFile, vm.events.first())
        assertTrue(repo.imports.isEmpty())
    }

    @Test
    fun `an unreadable file is reported`() = runTest {
        val vm = vm()
        vm.onAction(CalendarAction.ImportIcs(null))
        assertEquals(CalendarUiEvent.ReadFailed, vm.events.first())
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
            category = com.adamfoerster.mdcalendar.core.domain.EventCategory.STUDY,
            extraFrontmatter = listOf("tags: [x]"),
        )
        vm.onAction(CalendarAction.NewEvent)
        vm.onAction(CalendarAction.SaveEvent(e))
        assertEquals(listOf(e), vm.state.value.events)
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
        assertEquals(LocalDateTime(2026, 12, 20, 9, 0), vm.state.value.editing?.start)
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
        assertEquals(LocalDateTime(2026, 12, 22, 9, 0), vm.state.value.editing?.start)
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
}
