package com.adamfoerster.mdcalendar.feature

import com.adamfoerster.mdcalendar.core.domain.CalendarEvent
import com.adamfoerster.mdcalendar.core.domain.CurrentTime
import com.adamfoerster.mdcalendar.core.domain.EventCategory
import com.adamfoerster.mdcalendar.core.domain.Today
import com.adamfoerster.mdcalendar.feature.calendar.CalendarState
import com.adamfoerster.mdcalendar.feature.search.SearchAction
import com.adamfoerster.mdcalendar.feature.search.SearchPhase
import com.adamfoerster.mdcalendar.feature.search.SearchUiEvent
import com.adamfoerster.mdcalendar.feature.search.SearchViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * AC6-10 (plan.md). Assumed API (`feature.search`): `SearchViewModel(today: Today, currentTime: CurrentTime, compute: CoroutineDispatcher)`
 * with `state: StateFlow<SearchState>`, `events: Flow<SearchUiEvent>`, `onAction(SearchAction)`;
 * `SearchState(query, filter, phase: SearchPhase { Idle, NoResults, Results }, results: SearchResults, activeIndex)` and the derived
 * `visible: List<SearchHit>`; `SearchAction.SetEvents/SetCategoryNames/SetQuery/Clear/SetFilter/MoveActive/OpenActive/Open`;
 * `SearchUiEvent.Open(event)`. There is no repository parameter: the ViewModel only filters events it is fed.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class SearchViewModelTest {
    @AfterTest fun tearDown() = Dispatchers.resetMain()

    private var date = SearchFixtures.today
    private var time = SearchFixtures.time

    private class Rig(val vm: SearchViewModel, val scope: TestScope, val opened: MutableList<CalendarEvent>) {
        fun act(a: SearchAction) { vm.onAction(a); scope.runCurrent() }
        val ids get() = vm.state.value.visible.map { it.event.id }
    }

    private fun TestScope.rig(feed: Boolean = true): Rig {
        val dispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(dispatcher)
        val vm = SearchViewModel(Today { date }, CurrentTime { time }, dispatcher)
        val opened = mutableListOf<CalendarEvent>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            vm.events.collect { if (it is SearchUiEvent.Open) opened += it.event }
        }
        val r = Rig(vm, this, opened)
        if (feed) {
            r.act(SearchAction.SetCategoryNames(SearchFixtures.ptNames))
            r.act(SearchAction.SetEvents(SearchFixtures.all))
        }
        return r
    }

    /** A query with the debounce elapsed. */
    private fun Rig.query(text: String) {
        vm.onAction(SearchAction.SetQuery(text))
        scope.advanceTimeBy(150)
        scope.runCurrent()
    }

    @Test
    fun starts_idle_with_nothing_to_show() = runTest {
        val r = rig()
        val s = r.vm.state.value
        assertEquals("", s.query)
        assertEquals(null, s.filter)
        assertEquals(SearchPhase.Idle, s.phase)
        assertEquals(0, s.activeIndex)
        assertEquals(emptyList(), r.ids)
    }

    @Test
    fun a_query_of_two_or_more_letters_shows_results_grouped_upcoming_then_past() = runTest {
        val r = rig()
        r.query("reunião")
        val s = r.vm.state.value
        assertEquals(SearchPhase.Results, s.phase)
        assertEquals(listOf("a", "b", "c"), s.results.upcoming.map { it.event.id })
        assertEquals(listOf("d", "e", "f"), s.results.past.map { it.event.id })
        assertEquals(listOf("a", "b", "c", "d", "e", "f"), r.ids)
        assertEquals(6, s.results.total)
    }

    @Test
    fun one_letter_or_blank_stays_idle_and_a_miss_says_no_results() = runTest {
        val r = rig()
        r.query("r")
        assertEquals(SearchPhase.Idle, r.vm.state.value.phase)
        r.query("    ")
        assertEquals(SearchPhase.Idle, r.vm.state.value.phase)
        r.query("xyz")
        assertEquals(SearchPhase.NoResults, r.vm.state.value.phase)
        assertEquals("xyz", r.vm.state.value.query)
        assertEquals(emptyList(), r.ids)
    }

    @Test
    fun the_query_updates_at_once_and_the_results_after_150_ms() = runTest {
        val r = rig()
        r.vm.onAction(SearchAction.SetQuery("re"))
        r.vm.onAction(SearchAction.SetQuery("reunião"))
        runCurrent()
        assertEquals("reunião", r.vm.state.value.query, "the field text is not debounced")
        advanceTimeBy(149)
        runCurrent()
        assertEquals(SearchPhase.Idle, r.vm.state.value.phase, "still idle at 149 ms")
        advanceTimeBy(1)
        runCurrent()
        assertEquals(SearchPhase.Results, r.vm.state.value.phase, "results at 150 ms")
        assertEquals(listOf("a", "b", "c", "d", "e", "f"), r.ids, "for the latest text only, not for 're'")
    }

    @Test
    fun the_latest_query_wins_when_typing_fast() = runTest {
        val r = rig()
        r.vm.onAction(SearchAction.SetQuery("reuniao"))
        advanceTimeBy(100)
        r.vm.onAction(SearchAction.SetQuery("remoto"))
        advanceTimeBy(149)
        runCurrent()
        assertEquals(SearchPhase.Idle, r.vm.state.value.phase, "the first query's timer was cancelled")
        advanceTimeBy(1)
        runCurrent()
        assertEquals(listOf("i"), r.ids)
    }

    @Test
    fun clear_resets_at_once_and_cancels_a_pending_query() = runTest {
        val r = rig()
        r.query("reunião")
        r.vm.onAction(SearchAction.SetQuery("escola"))
        r.act(SearchAction.Clear)
        assertEquals("", r.vm.state.value.query)
        assertEquals(SearchPhase.Idle, r.vm.state.value.phase)
        advanceTimeBy(500)
        runCurrent()
        assertEquals(SearchPhase.Idle, r.vm.state.value.phase, "the cancelled query never lands")
        assertEquals(emptyList(), r.ids)
    }

    @Test
    fun the_active_row_moves_and_stops_at_both_ends() = runTest {
        val r = rig()
        r.query("reunião")
        r.act(SearchAction.MoveActive(1))
        r.act(SearchAction.MoveActive(1))
        assertEquals(2, r.vm.state.value.activeIndex)
        repeat(10) { r.act(SearchAction.MoveActive(1)) }
        assertEquals(5, r.vm.state.value.activeIndex, "clamped to the last of six")
        repeat(10) { r.act(SearchAction.MoveActive(-1)) }
        assertEquals(0, r.vm.state.value.activeIndex, "clamped to the first")
    }

    @Test
    fun filtering_by_calendar_keeps_the_counts_and_narrows_the_visible_rows() = runTest {
        val r = rig()
        r.query("reunião")
        r.act(SearchAction.SetFilter(EventCategory.WORK))
        assertEquals(listOf("b", "d", "e"), r.ids)
        assertEquals(mapOf(EventCategory.WORK to 3, EventCategory.FAMILY to 3), r.vm.state.value.results.counts)
        assertEquals(EventCategory.WORK, r.vm.state.value.filter)
        r.act(SearchAction.MoveActive(1))
        r.act(SearchAction.OpenActive)
        assertEquals(listOf("d"), r.opened.map { it.id })
        r.act(SearchAction.SetFilter(null))
        assertEquals(6, r.ids.size)
    }

    @Test
    fun a_new_query_or_filter_goes_back_to_the_first_row() = runTest {
        val r = rig()
        r.query("reunião")
        r.act(SearchAction.MoveActive(1))
        r.act(SearchAction.MoveActive(1))
        r.act(SearchAction.SetFilter(EventCategory.FAMILY))
        assertEquals(0, r.vm.state.value.activeIndex)
        r.act(SearchAction.MoveActive(1))
        r.query("reuniao pais")
        assertEquals(0, r.vm.state.value.activeIndex)
    }

    @Test
    fun the_filter_resets_when_its_calendar_has_no_hit_any_more() = runTest {
        val r = rig()
        r.query("reunião")
        r.act(SearchAction.SetFilter(EventCategory.WORK))
        r.query("escola")
        assertEquals(null, r.vm.state.value.filter)
        assertEquals(listOf("a", "c"), r.ids)
        assertEquals(0, r.vm.state.value.activeIndex)
    }

    @Test
    fun feeding_events_without_one_result_drops_it_and_clamps_the_active_row() = runTest {
        val r = rig()
        r.query("reunião")
        repeat(10) { r.act(SearchAction.MoveActive(1)) }
        assertEquals(5, r.vm.state.value.activeIndex)
        r.act(SearchAction.SetEvents(SearchFixtures.all.filterNot { it.id == "c" }))
        assertEquals(listOf("a", "b", "d", "e", "f"), r.ids)
        assertEquals(4, r.vm.state.value.activeIndex, "clamped, not reset, when only the events changed")
    }

    @Test
    fun events_and_category_names_recompute_at_once_without_a_new_query() = runTest {
        val r = rig(feed = false)
        r.query("family")
        assertEquals(SearchPhase.NoResults, r.vm.state.value.phase, "no events fed yet")
        r.act(SearchAction.SetEvents(SearchFixtures.all))
        assertEquals(SearchPhase.NoResults, r.vm.state.value.phase, "no category names yet")
        r.act(SearchAction.SetCategoryNames(SearchFixtures.enNames))
        assertEquals(SearchPhase.Results, r.vm.state.value.phase)
        assertEquals(listOf("a", "c", "h", "f"), r.ids)
    }

    @Test
    fun now_is_read_from_the_injected_today_and_time_at_every_recompute() = runTest {
        val r = rig()
        r.query("reunião")
        assertEquals(listOf("a", "b", "c"), r.vm.state.value.results.upcoming.map { it.event.id })
        date = LocalDate(2026, 12, 18)
        time = LocalTime(12, 0)
        r.act(SearchAction.SetEvents(SearchFixtures.all))
        assertEquals(listOf("c"), r.vm.state.value.results.upcoming.map { it.event.id })
        assertEquals(listOf("b", "a", "d", "e", "f"), r.vm.state.value.results.past.map { it.event.id })
    }

    @Test
    fun open_by_id_emits_only_for_a_visible_result() = runTest {
        val r = rig()
        r.query("reunião")
        r.act(SearchAction.Open("b"))
        assertEquals(listOf("b"), r.opened.map { it.id })
        r.act(SearchAction.Open("g"))
        r.act(SearchAction.Open("nope"))
        assertEquals(listOf("b"), r.opened.map { it.id }, "g is not a result and nope does not exist")
        r.act(SearchAction.SetFilter(EventCategory.WORK))
        r.act(SearchAction.Open("a"))
        assertEquals(listOf("b"), r.opened.map { it.id }, "a is hidden by the filter")
    }

    @Test
    fun open_active_with_an_empty_list_emits_nothing() = runTest {
        val r = rig()
        r.act(SearchAction.OpenActive)
        r.query("xyz")
        r.act(SearchAction.OpenActive)
        assertTrue(r.opened.isEmpty(), "nothing to open: ${r.opened}")
    }

    @Test
    fun open_active_opens_the_highlighted_row() = runTest {
        val r = rig()
        r.query("reunião")
        r.act(SearchAction.OpenActive)
        assertEquals(listOf("a"), r.opened.map { it.id })
        r.act(SearchAction.MoveActive(1))
        r.act(SearchAction.OpenActive)
        assertEquals(listOf("a", "b"), r.opened.map { it.id })
    }

    // ---- duplicate ids (review r1, MUST 1) ----

    private val dupFirst = SearchFixtures.event("dup", "Duplicado original", SearchFixtures.at(12, 22, 9, 0), SearchFixtures.at(12, 22, 10, 0))
    private val dupSecond = SearchFixtures.event("dup", "Duplicado cópia", SearchFixtures.at(12, 23, 9, 0), SearchFixtures.at(12, 23, 10, 0))

    @Test
    fun two_notes_with_the_same_id_are_both_listed_and_open_by_id_opens_the_first_in_the_list() = runTest {
        val r = rig(feed = false)
        r.act(SearchAction.SetEvents(listOf(dupSecond, dupFirst)))
        r.query("duplicado")
        assertEquals(listOf("Duplicado original", "Duplicado cópia"), r.vm.state.value.visible.map { it.event.title }, "both rows, soonest first")
        r.act(SearchAction.Open("dup"))
        assertEquals(listOf("Duplicado original"), r.opened.map { it.title }, "the first visible match")
        r.act(SearchAction.MoveActive(1))
        r.act(SearchAction.OpenActive)
        assertEquals(listOf("Duplicado original", "Duplicado cópia"), r.opened.map { it.title }, "the active row opens its own event")
    }

    @Test
    fun the_event_page_resolves_a_duplicate_id_to_the_first_event_of_the_calendar_list() {
        val state = CalendarState(today = SearchFixtures.today, cursor = SearchFixtures.today, events = listOf(dupFirst, dupSecond), openEventId = "dup")
        assertEquals("Duplicado original", state.openEvent?.title)
    }

    // ---- across midnight (review r1, SHOULD 3) ----
    // Assumed API: SearchAction.Tick (data object): the shell sends it on every calendar Tick; it searches again with the same terms at the current Today/CurrentTime.

    @Test
    fun open_results_move_to_past_and_say_yesterday_after_midnight_on_a_tick() = runTest {
        val r = rig()
        r.query("reunião")
        assertEquals(listOf("a", "b", "c"), r.vm.state.value.results.upcoming.map { it.event.id })
        assertEquals(SearchFixtures.today, r.vm.state.value.results.today)
        date = LocalDate(2026, 12, 16)
        time = LocalTime(0, 5)
        r.act(SearchAction.Tick)
        val s = r.vm.state.value
        assertEquals(listOf("b", "c"), s.results.upcoming.map { it.event.id }, "a ended on the 15th")
        assertEquals(listOf("a", "d", "e", "f"), s.results.past.map { it.event.id })
        assertEquals(LocalDate(2026, 12, 16), s.results.today, "the rows label days against the new day")
        assertEquals("reunião", s.query)
        assertEquals(SearchPhase.Results, s.phase)
    }

    @Test
    fun a_tick_on_the_same_day_changes_nothing_but_the_split_by_time() = runTest {
        val r = rig()
        r.query("reunião")
        time = LocalTime(19, 30)
        r.act(SearchAction.Tick)
        assertEquals(listOf("a", "b", "c"), r.vm.state.value.results.upcoming.map { it.event.id }, "a runs until 20:00")
        time = LocalTime(20, 0)
        r.act(SearchAction.Tick)
        assertEquals(listOf("b", "c"), r.vm.state.value.results.upcoming.map { it.event.id }, "a ended at 20:00")
    }

    @Test
    fun a_tick_with_an_empty_query_stays_idle() = runTest {
        val r = rig()
        r.act(SearchAction.Tick)
        assertEquals(SearchPhase.Idle, r.vm.state.value.phase)
    }
}
