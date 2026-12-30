package com.adamfoerster.mdcalendar.core.data

import com.adamfoerster.mdcalendar.core.data.markdown.DuplicatePolicy
import com.adamfoerster.mdcalendar.core.data.markdown.IcsParser
import com.adamfoerster.mdcalendar.core.data.markdown.ImportOutcome
import com.adamfoerster.mdcalendar.core.data.markdown.ImportTarget
import com.adamfoerster.mdcalendar.core.data.markdown.PlanKind
import com.adamfoerster.mdcalendar.core.data.markdown.planIcsImport
import com.adamfoerster.mdcalendar.core.data.markdown.runIcsImport
import com.adamfoerster.mdcalendar.core.domain.CalendarEvent
import com.adamfoerster.mdcalendar.core.domain.EventCategory
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * AC1-7 (plan.md): the pure import plan. Assumed API, all in `core.data.markdown`:
 * `planIcsImport(raw: List<IcsParser.RawEvent>, existing: List<CalendarEvent>, policy: DuplicatePolicy, target: ImportTarget): ImportPlan`,
 * `ImportPlan(items, total, duplicates)` + `toWrite`, `PlannedItem(raw, kind, event, existing)`,
 * `runIcsImport(plan, save: suspend (CalendarEvent) -> CalendarEvent): ImportOutcome(created, updated, failed)`.
 */
class IcsImportPlanTest {
    private val raw get() = IcsParser.parse(TestIcs.HOLIDAYS).events
    private val both = listOf(TestIcs.E1, TestIcs.E2)

    private fun plan(
        policy: DuplicatePolicy, target: ImportTarget = ImportTarget.FromFile,
        existing: List<CalendarEvent> = both, text: String = TestIcs.HOLIDAYS,
    ) = planIcsImport(IcsParser.parse(text).events, existing, policy, target)

    @Test
    fun progress_counts_the_events_written_and_not_the_skipped_ones() = runTest {
        val seen = mutableListOf<Pair<Int, Int>>()
        // E1 and E2 are duplicates of two of the three events: with COPY all three are written.
        runIcsImport(plan(DuplicatePolicy.COPY), { done, total -> seen += done to total }) { it }
        assertEquals(listOf(1 to 3, 2 to 3, 3 to 3), seen)
        seen.clear()
        runIcsImport(plan(DuplicatePolicy.SKIP), { done, total -> seen += done to total }) { it }
        assertEquals(listOf(1 to 1), seen)
    }

    @Test
    fun the_fixture_has_three_valid_raw_events_and_the_one_without_a_start_is_dropped_by_the_parser() {
        assertEquals(listOf("Confraternização Universal", "Carnaval", "Tiradentes"), raw.map { it.title })
    }

    @Test
    fun skip_marks_the_uid_match_and_the_title_and_start_match_and_counts_them() {
        val p = plan(DuplicatePolicy.SKIP)
        assertEquals(listOf(PlanKind.SKIP, PlanKind.NEW, PlanKind.SKIP), p.items.map { it.kind })
        assertEquals(3, p.total)
        assertEquals(2, p.duplicates)
        assertEquals(1, p.toWrite)
        assertEquals("e1", p.items[0].existing?.id)
        assertEquals("e2", p.items[2].existing?.id)
        assertNull(p.items[1].existing)
    }

    @Test
    fun the_same_plan_comes_out_of_an_lf_file() {
        val crlf = plan(DuplicatePolicy.SKIP).items.map { it.kind to it.event }
        val lf = plan(DuplicatePolicy.SKIP, text = TestIcs.HOLIDAYS_LF).items.map { it.kind to it.event }
        assertEquals(crlf, lf)
    }

    @Test
    fun a_new_event_is_built_with_an_empty_id_the_unmatched_label_and_the_quoted_uid() {
        val b = plan(DuplicatePolicy.SKIP).items[1].event
        assertEquals("", b.id)
        assertEquals("Carnaval", b.title)
        assertEquals(LocalDateTime(2027, 2, 8, 0, 0), b.start)
        assertEquals(LocalDateTime(2027, 2, 9, 0, 0), b.end)
        assertTrue(b.allDay)
        assertNull(b.category)
        assertEquals(listOf("category: \"Feriado\"", "uid: \"b@x\""), b.extraFrontmatter)
    }

    @Test
    fun update_keeps_the_existing_id_and_unknown_lines_and_replaces_the_uid_block() {
        val p = plan(DuplicatePolicy.UPDATE)
        assertEquals(listOf(PlanKind.UPDATE, PlanKind.NEW, PlanKind.UPDATE), p.items.map { it.kind })
        assertEquals(3, p.toWrite)
        val a = p.items[0].event
        assertEquals("e1", a.id)
        assertEquals("Confraternização Universal", a.title)
        assertEquals(listOf("alarm: -30m", "uid: \"a@x\""), a.extraFrontmatter)
        val c = p.items[2].event
        assertEquals("e2", c.id)
        assertEquals("Tiradentes", c.title)
        assertEquals(emptyList(), c.extraFrontmatter)
    }

    @Test
    fun update_drops_the_old_category_block_of_the_existing_note_and_keeps_the_rest_in_order() {
        val existing = TestIcs.E1.copy(extraFrontmatter = listOf("tags: [a]", "category: [\"X\", \"Y\"]", "alarm: -30m", "uid: \"a@x\"", "aliases:", "  - Z"))
        val a = plan(DuplicatePolicy.UPDATE, existing = listOf(existing)).items[0].event
        assertEquals(listOf("tags: [a]", "alarm: -30m", "aliases:", "  - Z", "uid: \"a@x\""), a.extraFrontmatter)
    }

    @Test
    fun update_replaces_description_and_location_when_the_file_has_them() {
        val e1 = TestIcs.E1.copy(description = "Minha nota", location = "Casa")
        val withText = raw.map { if (it.uid == "a@x") it.copy(description = "Do arquivo", location = "Praça") else it }
        val a = planIcsImport(withText, listOf(e1), DuplicatePolicy.UPDATE, ImportTarget.FromFile).items[0].event
        assertEquals("Do arquivo", a.description)
        assertEquals("Praça", a.location)
    }

    @Test
    fun update_keeps_the_existing_description_and_location_when_the_file_has_none() {
        val e1 = TestIcs.E1.copy(description = "Minha nota", location = "Casa")
        val a = planIcsImport(raw, listOf(e1), DuplicatePolicy.UPDATE, ImportTarget.FromFile).items[0].event
        assertEquals("Minha nota", a.description)
        assertEquals("Casa", a.location)
        assertEquals("e1", a.id)
        assertEquals("Confraternização Universal", a.title)
    }

    @Test
    fun update_replaces_only_the_field_the_file_has() {
        val e1 = TestIcs.E1.copy(description = "Minha nota", location = "Casa")
        val onlyLocation = raw.map { if (it.uid == "a@x") it.copy(location = "Praça") else it }
        val a = planIcsImport(onlyLocation, listOf(e1), DuplicatePolicy.UPDATE, ImportTarget.FromFile).items[0].event
        assertEquals("Minha nota", a.description)
        assertEquals("Praça", a.location)
    }

    @Test
    fun a_new_or_copied_event_takes_exactly_what_the_file_says() {
        val e1 = TestIcs.E1.copy(description = "Minha nota", location = "Casa")
        val copy = planIcsImport(raw, listOf(e1), DuplicatePolicy.COPY, ImportTarget.FromFile).items[0].event
        assertNull(copy.description)
        assertNull(copy.location)
    }

    @Test
    fun copy_makes_a_new_note_for_each_duplicate() {
        val p = plan(DuplicatePolicy.COPY)
        assertEquals(listOf(PlanKind.COPY, PlanKind.NEW, PlanKind.COPY), p.items.map { it.kind })
        assertEquals(3, p.toWrite)
        assertEquals(listOf("", "", ""), p.items.map { it.event.id })
    }

    @Test
    fun a_chosen_category_overrides_the_file_and_leaves_no_category_lines() {
        val p = plan(DuplicatePolicy.SKIP, ImportTarget.Category(EventCategory.FAMILY))
        assertEquals(List(3) { EventCategory.FAMILY }, p.items.map { it.event.category })
        assertTrue(p.items.none { item -> item.event.extraFrontmatter.any { it.startsWith("category:") } })
        assertEquals(listOf("uid: \"b@x\""), p.items[1].event.extraFrontmatter)
    }

    @Test
    fun no_category_clears_the_category_and_the_label_lines() {
        val b = plan(DuplicatePolicy.SKIP, ImportTarget.NoCategory).items[1].event
        assertNull(b.category)
        assertEquals(listOf("uid: \"b@x\""), b.extraFrontmatter)
    }

    @Test
    fun a_label_that_resolves_sets_the_category_from_the_file() {
        val text = TestIcs.HOLIDAYS.replace("CATEGORIES:Feriado", "CATEGORIES:Work")
        val b = plan(DuplicatePolicy.SKIP, text = text).items[1].event
        assertEquals(EventCategory.WORK, b.category)
        assertEquals(listOf("uid: \"b@x\""), b.extraFrontmatter)
    }

    @Test
    fun the_same_uid_twice_in_the_file_matches_only_the_item_with_the_same_start() {
        val p = plan(DuplicatePolicy.SKIP, existing = listOf(TestIcs.E1), text = TestIcs.SAME_UID_TWICE)
        assertEquals(listOf(PlanKind.SKIP, PlanKind.NEW), p.items.map { it.kind })
        assertEquals(LocalDateTime(2027, 1, 2, 0, 0), p.items[1].event.start)
        assertEquals(2, p.total)
        assertEquals(1, p.duplicates)
    }

    @Test
    fun a_second_item_with_the_same_title_and_start_in_the_file_is_a_duplicate_of_the_first() {
        val one = raw[0]
        val p = planIcsImport(listOf(raw[2], raw[2].copy(uid = null), one), emptyList(), DuplicatePolicy.SKIP, ImportTarget.FromFile)
        // sorted by start: Confraternização (01-01), then the two Tiradentes
        assertEquals(listOf(PlanKind.NEW, PlanKind.NEW, PlanKind.SKIP), p.items.map { it.kind })
        assertEquals(3, p.total)
        assertEquals(1, p.duplicates)
        assertEquals(2, p.toWrite)
    }

    @Test
    fun items_are_sorted_by_start_and_invalid_raw_events_are_dropped_and_not_counted() {
        val bad = raw[0].copy(title = "  ")
        val p = planIcsImport(listOf(raw[2], bad, raw[1], raw[0]), emptyList(), DuplicatePolicy.SKIP, ImportTarget.FromFile)
        assertEquals(listOf("Confraternização Universal", "Carnaval", "Tiradentes"), p.items.map { it.event.title })
        assertEquals(3, p.total)
    }

    @Test
    fun nothing_to_plan_gives_an_empty_plan() {
        val p = planIcsImport(emptyList(), both, DuplicatePolicy.SKIP, ImportTarget.FromFile)
        assertEquals(0, p.total)
        assertEquals(0, p.toWrite)
        assertEquals(emptyList(), p.items)
    }

    // ---- AC7: runIcsImport ----

    @Test
    fun a_failing_save_is_counted_and_the_run_goes_on() = runTest {
        val p = plan(DuplicatePolicy.UPDATE, existing = listOf(TestIcs.E1))
        assertEquals(listOf(PlanKind.UPDATE, PlanKind.NEW, PlanKind.NEW), p.items.map { it.kind })
        val calls = mutableListOf<String>()
        val outcome = runIcsImport(p) { e ->
            calls += e.title
            if (e.title == "Carnaval") error("disk full")
            e.copy(id = "saved")
        }
        assertEquals(listOf("Confraternização Universal", "Carnaval", "Tiradentes"), calls)
        assertEquals(ImportOutcome(created = 1, updated = 1, failed = 1), outcome)
    }

    @Test
    fun skipped_items_never_reach_save() = runTest {
        val calls = mutableListOf<String>()
        val outcome = runIcsImport(plan(DuplicatePolicy.SKIP)) { e -> calls += e.title; e.copy(id = "x") }
        assertEquals(listOf("Carnaval"), calls)
        assertEquals(ImportOutcome(created = 1, updated = 0, failed = 0), outcome)
    }

    @Test
    fun a_cancellation_is_rethrown_and_not_counted() = runTest {
        assertFailsWith<CancellationException> {
            runIcsImport(plan(DuplicatePolicy.COPY)) { throw CancellationException("scope gone") }
        }
    }
}
