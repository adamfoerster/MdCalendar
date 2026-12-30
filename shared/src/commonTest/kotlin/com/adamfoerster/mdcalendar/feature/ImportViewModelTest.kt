package com.adamfoerster.mdcalendar.feature

import com.adamfoerster.mdcalendar.core.data.TestIcs
import com.adamfoerster.mdcalendar.core.data.markdown.DuplicatePolicy
import com.adamfoerster.mdcalendar.core.data.markdown.ImportOutcome
import com.adamfoerster.mdcalendar.core.data.markdown.ImportTarget
import com.adamfoerster.mdcalendar.core.data.markdown.PlanKind
import com.adamfoerster.mdcalendar.core.domain.CalendarEvent
import com.adamfoerster.mdcalendar.core.domain.EventCategory
import com.adamfoerster.mdcalendar.core.presentation.PickedIcs
import com.adamfoerster.mdcalendar.feature.importics.ImportAction
import com.adamfoerster.mdcalendar.feature.importics.ImportUiEvent
import com.adamfoerster.mdcalendar.feature.importics.ImportViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalDateTime
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * AC13-16 (plan.md). Assumed API (`feature.importics`):
 * `ImportViewModel(repository, planningDispatcher)` with `state: StateFlow<ImportState>`, `events: Flow<ImportUiEvent>`, `onAction(ImportAction)`;
 * `ImportState(session: ImportSession?)`, `ImportSession(fileName, sizeBytes, raw, existing, target, policy, plan, importing)`;
 * `ImportAction.FilePicked(PickedIcs) / SetTarget / SetPolicy / Confirm / Close`;
 * `ImportUiEvent.ReadFailed / LoadFailed / Failed / Done(outcome, total)`; `PickedIcs(name, sizeBytes, text)` in `core.presentation`.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ImportViewModelTest {
    @BeforeTest fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())
    @AfterTest fun tearDown() = Dispatchers.resetMain()

    private val holidays = PickedIcs("feriados.ics", 14_336L, TestIcs.HOLIDAYS)

    /** Parsing and planning run on the injected dispatcher. */
    private fun viewModel(repository: FakeCalendarRepository) = ImportViewModel(repository, UnconfinedTestDispatcher())

    private fun repo(vararg stored: CalendarEvent) = FakeCalendarRepository(stored.toList())

    /** Proves nothing else was emitted before it: a file with no text always says ReadFailed. */
    private suspend fun ImportViewModel.nextEventAfterMarker(): ImportUiEvent {
        onAction(ImportAction.FilePicked(PickedIcs("marker.ics", null, null)))
        return events.first()
    }

    private fun ImportViewModel.open(file: PickedIcs = holidays) = onAction(ImportAction.FilePicked(file))

    private fun ImportViewModel.kinds() = state.value.session!!.plan.items.map { it.kind }

    // ---- opening ----

    @Test
    fun nothing_is_open_at_the_start() {
        assertNull(viewModel(repo()).state.value.session)
    }

    @Test
    fun picking_a_readable_file_parses_it_lists_the_vault_once_and_opens_the_preview_with_the_defaults() {
        val fake = repo(TestIcs.E1, TestIcs.E2)
        val vm = viewModel(fake)
        vm.open()
        val s = assertNotNull(vm.state.value.session)
        assertEquals("feriados.ics", s.fileName)
        assertEquals(14_336L, s.sizeBytes)
        assertEquals(3, s.raw.size)
        assertEquals(listOf(TestIcs.E1, TestIcs.E2), s.existing)
        assertEquals(ImportTarget.FromFile, s.target)
        assertEquals(DuplicatePolicy.SKIP, s.policy)
        assertFalse(s.importing)
        assertEquals(listOf(PlanKind.SKIP, PlanKind.NEW, PlanKind.SKIP), vm.kinds())
        assertEquals(3, s.plan.total)
        assertEquals(2, s.plan.duplicates)
        assertEquals(1, fake.listCalls)
        assertEquals(emptyList(), fake.saveCalls)
    }

    @Test
    fun an_unknown_file_size_stays_unknown() {
        val vm = viewModel(repo())
        vm.open(PickedIcs("a.ics", null, TestIcs.HOLIDAYS))
        assertNull(vm.state.value.session!!.sizeBytes)
    }

    @Test
    fun an_unreadable_file_with_no_page_open_only_says_read_failed() = runTest {
        val fake = repo()
        val vm = viewModel(fake)
        vm.onAction(ImportAction.FilePicked(PickedIcs("a.ics", 10L, null)))
        assertEquals(ImportUiEvent.ReadFailed, vm.events.first())
        assertNull(vm.state.value.session)
        assertEquals(0, fake.listCalls)
    }

    @Test
    fun an_unreadable_file_picked_by_change_keeps_the_current_session_unchanged() = runTest {
        val vm = viewModel(repo())
        vm.open()
        vm.onAction(ImportAction.SetPolicy(DuplicatePolicy.COPY))
        val before = vm.state.value
        vm.onAction(ImportAction.FilePicked(PickedIcs("other.ics", 10L, null)))
        assertEquals(ImportUiEvent.ReadFailed, vm.events.first())
        assertEquals(before, vm.state.value)
    }

    @Test
    fun a_failing_listing_on_open_says_load_failed_and_opens_nothing() = runTest {
        val fake = repo().apply { listFailure = IllegalStateException("tree vanished") }
        val vm = viewModel(fake)
        vm.open()
        assertEquals(ImportUiEvent.LoadFailed, vm.events.first())
        assertNull(vm.state.value.session)
    }

    @Test
    fun a_failing_listing_when_changing_the_file_keeps_the_current_session() = runTest {
        val fake = repo()
        val vm = viewModel(fake)
        vm.open()
        val before = vm.state.value
        fake.listFailure = IllegalStateException("tree vanished")
        vm.open(PickedIcs("other.ics", 1L, TestIcs.SAME_UID_TWICE))
        assertEquals(ImportUiEvent.LoadFailed, vm.events.first())
        assertEquals(before, vm.state.value)
    }

    @Test
    fun a_cancellation_while_listing_on_open_is_rethrown_and_says_nothing() = runTest {
        val fake = repo().apply { listFailure = CancellationException("scope gone") }
        val vm = viewModel(fake)
        vm.open()
        assertNull(vm.state.value.session)
        assertEquals(ImportUiEvent.ReadFailed, vm.nextEventAfterMarker())
    }

    @Test
    fun a_file_with_no_events_opens_the_page_with_a_total_of_zero_and_confirm_writes_nothing() = runTest {
        val fake = repo()
        val vm = viewModel(fake)
        vm.open(PickedIcs("empty.ics", 60L, TestIcs.EMPTY))
        val s = vm.state.value.session!!
        assertEquals(0, s.plan.total)
        assertEquals(0, s.plan.toWrite)
        vm.onAction(ImportAction.Confirm)
        assertEquals(emptyList(), fake.saveCalls)
        assertNotNull(vm.state.value.session)
        assertEquals(ImportUiEvent.ReadFailed, vm.nextEventAfterMarker(), "Confirm said nothing")
    }

    @Test
    fun text_that_is_not_a_calendar_opens_the_page_with_a_total_of_zero() {
        val vm = viewModel(repo())
        vm.open(PickedIcs("notes.ics", 5L, "hello"))
        assertEquals(0, vm.state.value.session!!.plan.total)
    }

    @Test
    fun a_second_file_replaces_the_session() {
        val vm = viewModel(repo())
        vm.open()
        vm.open(PickedIcs("two.ics", 99L, TestIcs.SAME_UID_TWICE))
        val s = vm.state.value.session!!
        assertEquals("two.ics", s.fileName)
        assertEquals(2, s.plan.total)
    }

    // ---- progress (1.9.0) ----

    @Test
    fun opening_is_true_while_the_file_is_being_prepared_and_false_on_the_preview() {
        val gate = CompletableDeferred<Unit>()
        val vm = viewModel(repo().apply { listGate = gate })
        assertFalse(vm.state.value.opening)
        vm.open()
        assertTrue(vm.state.value.opening)
        gate.complete(Unit)
        assertFalse(vm.state.value.opening)
        assertNotNull(vm.state.value.session)
    }

    @Test
    fun opening_is_false_again_after_a_failure() {
        val gate = CompletableDeferred<Unit>()
        val vm = viewModel(repo().apply { listGate = gate })
        vm.open()
        assertTrue(vm.state.value.opening)
        gate.completeExceptionally(IllegalStateException("gone"))
        assertFalse(vm.state.value.opening)
        assertNull(vm.state.value.session)
    }

    @Test
    fun written_counts_each_event_queued() {
        val tickets = Channel<Unit>()
        val fake = repo(TestIcs.E1, TestIcs.E2).apply { beforeSave = { tickets.receive() } }
        val vm = viewModel(fake)
        vm.open()
        vm.onAction(ImportAction.SetPolicy(DuplicatePolicy.UPDATE))
        vm.onAction(ImportAction.Confirm)
        assertEquals(0, vm.state.value.session!!.written)
        tickets.trySend(Unit)
        assertEquals(1, vm.state.value.session!!.written)
        tickets.trySend(Unit)
        assertEquals(2, vm.state.value.session!!.written)
        tickets.trySend(Unit)
        assertNull(vm.state.value.session)
    }

    // ---- target and policy ----

    @Test
    fun changing_the_policy_recomputes_the_plan_without_listing_the_vault_again() {
        val fake = repo(TestIcs.E1, TestIcs.E2)
        val vm = viewModel(fake)
        vm.open()
        assertEquals(1, fake.listCalls)
        vm.onAction(ImportAction.SetPolicy(DuplicatePolicy.UPDATE))
        assertEquals(DuplicatePolicy.UPDATE, vm.state.value.session!!.policy)
        assertEquals(listOf(PlanKind.UPDATE, PlanKind.NEW, PlanKind.UPDATE), vm.kinds())
        vm.onAction(ImportAction.SetPolicy(DuplicatePolicy.COPY))
        assertEquals(listOf(PlanKind.COPY, PlanKind.NEW, PlanKind.COPY), vm.kinds())
        assertEquals(1, fake.listCalls)
    }

    @Test
    fun changing_the_target_recomputes_the_plan_without_listing_the_vault_again() {
        val fake = repo()
        val vm = viewModel(fake)
        vm.open()
        vm.onAction(ImportAction.SetTarget(ImportTarget.Category(EventCategory.STUDY)))
        assertEquals(ImportTarget.Category(EventCategory.STUDY), vm.state.value.session!!.target)
        assertEquals(List(3) { EventCategory.STUDY }, vm.state.value.session!!.plan.items.map { it.event.category })
        vm.onAction(ImportAction.SetTarget(ImportTarget.NoCategory))
        assertEquals(List(3) { null }, vm.state.value.session!!.plan.items.map { it.event.category })
        assertEquals(1, fake.listCalls)
    }

    @Test
    fun target_and_policy_do_nothing_with_no_session() {
        val vm = viewModel(repo())
        vm.onAction(ImportAction.SetPolicy(DuplicatePolicy.UPDATE))
        vm.onAction(ImportAction.SetTarget(ImportTarget.NoCategory))
        assertNull(vm.state.value.session)
    }

    // ---- confirm ----

    @Test
    fun confirm_writes_what_the_plan_says_lists_again_closes_and_reports_the_counts() = runTest {
        val fake = repo(TestIcs.E1, TestIcs.E2)
        val vm = viewModel(fake)
        vm.open()
        vm.onAction(ImportAction.Confirm)
        assertEquals(listOf("Carnaval"), fake.saveCalls.map { it.title })
        assertEquals("", fake.saveCalls.single().id)
        assertEquals(listOf("category: \"Feriado\"", "uid: \"b@x\""), fake.saveCalls.single().extraFrontmatter)
        assertNull(vm.state.value.session)
        assertEquals(2, fake.listCalls, "once on open, once on confirm")
        assertEquals(ImportUiEvent.Done(ImportOutcome(created = 1, updated = 0, failed = 0), total = 1), vm.events.first())
    }

    @Test
    fun confirm_plans_again_against_the_fresh_vault() = runTest {
        val fake = repo(TestIcs.E1, TestIcs.E2)
        val vm = viewModel(fake)
        vm.open()
        // The note appeared in the vault between the preview and the tap.
        fake.stored += TestIcs.E1.copy(id = "e3", title = "Carnaval", start = LocalDateTime(2027, 2, 8, 0, 0), extraFrontmatter = listOf("uid: \"b@x\""))
        vm.onAction(ImportAction.Confirm)
        assertEquals(emptyList(), fake.saveCalls)
    }

    @Test
    fun update_policy_sends_the_existing_id_and_keeps_its_unknown_frontmatter() = runTest {
        val fake = repo(TestIcs.E1, TestIcs.E2)
        val vm = viewModel(fake)
        vm.open()
        vm.onAction(ImportAction.SetPolicy(DuplicatePolicy.UPDATE))
        vm.onAction(ImportAction.Confirm)
        assertEquals(listOf("e1", "", "e2"), fake.saveCalls.map { it.id })
        assertEquals(listOf("alarm: -30m", "uid: \"a@x\""), fake.saveCalls[0].extraFrontmatter)
        assertEquals(ImportUiEvent.Done(ImportOutcome(created = 1, updated = 2, failed = 0), total = 3), vm.events.first())
    }

    @Test
    fun confirm_with_nothing_to_write_does_nothing() = runTest {
        val fake = repo(TestIcs.E1, TestIcs.E2, TestIcs.E1.copy(id = "e3", title = "Carnaval", start = LocalDateTime(2027, 2, 8, 0, 0), extraFrontmatter = listOf("uid: \"b@x\"")))
        val vm = viewModel(fake)
        vm.open()
        assertEquals(0, vm.state.value.session!!.plan.toWrite)
        vm.onAction(ImportAction.Confirm)
        assertEquals(emptyList(), fake.saveCalls)
        assertNotNull(vm.state.value.session)
        assertEquals(1, fake.listCalls)
    }

    @Test
    fun every_write_failing_keeps_the_page_clears_importing_and_says_failed() = runTest {
        val fake = repo().apply { failSave = true }
        val vm = viewModel(fake)
        vm.open()
        vm.onAction(ImportAction.Confirm)
        assertEquals(3, fake.saveCalls.size, "each event was tried")
        val s = assertNotNull(vm.state.value.session)
        assertFalse(s.importing)
        assertEquals(ImportUiEvent.Failed, vm.events.first())
    }

    @Test
    fun a_failing_re_listing_on_confirm_keeps_the_page_and_says_failed_without_writing() = runTest {
        val fake = repo()
        val vm = viewModel(fake)
        vm.open()
        fake.listFailure = IllegalStateException("tree vanished")
        vm.onAction(ImportAction.Confirm)
        assertEquals(emptyList(), fake.saveCalls)
        assertFalse(vm.state.value.session!!.importing)
        assertEquals(ImportUiEvent.Failed, vm.events.first())
    }

    @Test
    fun a_partial_failure_closes_and_reports_how_many_were_not_saved_out_of_those_written() = runTest {
        val fake = repo(TestIcs.E1).apply { saveFailWhen = { it.title == "Carnaval" } }
        val vm = viewModel(fake)
        vm.open()
        vm.onAction(ImportAction.Confirm)
        assertNull(vm.state.value.session)
        assertEquals(ImportUiEvent.Done(ImportOutcome(created = 1, updated = 0, failed = 1), total = 2), vm.events.first())
    }

    @Test
    fun a_cancellation_while_saving_is_rethrown_and_never_reported_as_a_failure() = runTest {
        val fake = repo().apply { saveFailure = CancellationException("scope gone") }
        val vm = viewModel(fake)
        vm.open()
        vm.onAction(ImportAction.Confirm)
        assertEquals(1, fake.saveCalls.size, "the run stopped at the cancellation")
        assertEquals(ImportUiEvent.ReadFailed, vm.nextEventAfterMarker(), "no Failed and no Done came out first")
    }

    @Test
    fun a_cancellation_while_re_listing_on_confirm_is_rethrown_and_never_reported() = runTest {
        val fake = repo()
        val vm = viewModel(fake)
        vm.open()
        fake.listFailure = CancellationException("scope gone")
        vm.onAction(ImportAction.Confirm)
        assertEquals(emptyList(), fake.saveCalls)
        assertEquals(ImportUiEvent.ReadFailed, vm.nextEventAfterMarker())
    }

    @Test
    fun a_second_confirm_while_the_first_is_running_is_ignored_and_close_is_ignored_too() = runTest {
        val gate = CompletableDeferred<Unit>()
        val fake = repo(TestIcs.E1, TestIcs.E2).apply { saveGate = gate }
        val vm = viewModel(fake)
        vm.open()
        vm.onAction(ImportAction.Confirm)
        assertTrue(vm.state.value.session!!.importing)
        vm.onAction(ImportAction.Confirm)
        assertEquals(1, fake.saveCalls.size)
        vm.onAction(ImportAction.Close)
        assertNotNull(vm.state.value.session, "Close is ignored while importing")
        gate.complete(Unit)
        assertNull(vm.state.value.session)
        assertEquals(1, fake.saveCalls.size)
        assertEquals(ImportUiEvent.Done(ImportOutcome(created = 1, updated = 0, failed = 0), total = 1), vm.events.first())
    }

    // ---- close ----

    @Test
    fun close_drops_the_session_at_once_with_no_question_and_writes_nothing() {
        val fake = repo()
        val vm = viewModel(fake)
        vm.open()
        vm.onAction(ImportAction.Close)
        assertNull(vm.state.value.session)
        assertEquals(emptyList(), fake.saveCalls)
    }

    @Test
    fun close_with_no_session_is_harmless() {
        val vm = viewModel(repo())
        vm.onAction(ImportAction.Close)
        assertNull(vm.state.value.session)
    }

    @Test
    fun a_file_can_be_opened_again_after_a_close_and_after_a_done() {
        val vm = viewModel(repo())
        vm.open(); vm.onAction(ImportAction.Close)
        vm.open(); vm.onAction(ImportAction.Confirm)
        assertNull(vm.state.value.session)
        vm.open()
        assertNotNull(vm.state.value.session)
    }
}
