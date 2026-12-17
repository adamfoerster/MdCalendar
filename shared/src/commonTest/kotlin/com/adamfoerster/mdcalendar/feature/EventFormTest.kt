package com.adamfoerster.mdcalendar.feature

import com.adamfoerster.mdcalendar.core.data.markdown.MarkdownCodec
import com.adamfoerster.mdcalendar.core.domain.CalendarEvent
import com.adamfoerster.mdcalendar.core.domain.EventCategory
import com.adamfoerster.mdcalendar.feature.calendar.EditorError
import com.adamfoerster.mdcalendar.feature.calendar.EventForm
import com.adamfoerster.mdcalendar.feature.calendar.FormEdit
import com.adamfoerster.mdcalendar.feature.calendar.buildMonthGrid
import com.adamfoerster.mdcalendar.feature.calendar.parseTimeInput
import com.adamfoerster.mdcalendar.feature.calendar.toEvent
import com.adamfoerster.mdcalendar.feature.calendar.validate
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The editor's pure form logic (AC1-5, 7). Expected values are hand-computed. */
class EventFormTest {
    private val d15 = LocalDate(2026, 12, 15)

    private fun timed(title: String = "A") = CalendarEvent(
        id = "ev-1", title = title,
        start = LocalDateTime(2026, 12, 15, 19, 0), end = LocalDateTime(2026, 12, 15, 20, 30),
    )

    private fun allDay(lastDay: Int = 17) = CalendarEvent(
        id = "ev-2", title = "Trip",
        start = LocalDateTime(2026, 12, 15, 0, 0), end = LocalDateTime(2026, 12, lastDay + 1, 0, 0), allDay = true,
    )

    private fun form(
        title: String = "A", allDay: Boolean = false,
        startDate: LocalDate = d15, startTime: String = "19:00",
        endDate: LocalDate = d15, endTime: String = "20:00",
    ) = EventForm(
        title = title, allDay = allDay, startDate = startDate, startTime = startTime, endDate = endDate, endTime = endTime,
        category = null, location = "", description = "",
    )

    // ---- AC1: from(event) ----

    @Test
    fun from_a_timed_event_takes_dates_and_hh_mm_and_turns_null_text_into_empty() {
        val f = EventForm.from(timed().copy(category = EventCategory.WORK))
        assertEquals("A", f.title)
        assertFalse(f.allDay)
        assertEquals(d15, f.startDate)
        assertEquals("19:00", f.startTime)
        assertEquals(d15, f.endDate)
        assertEquals("20:30", f.endTime)
        assertEquals(EventCategory.WORK, f.category)
        assertEquals("", f.location)
        assertEquals("", f.description)
    }

    @Test
    fun from_an_all_day_event_uses_the_inclusive_last_day_and_the_default_times() {
        val f = EventForm.from(allDay(lastDay = 17))
        assertTrue(f.allDay)
        assertEquals(d15, f.startDate)
        assertEquals(LocalDate(2026, 12, 17), f.endDate)
        assertEquals("09:00", f.startTime)
        assertEquals("10:00", f.endTime)
    }

    @Test
    fun from_a_one_day_all_day_event_ends_on_the_same_day() {
        assertEquals(d15, EventForm.from(allDay(lastDay = 15)).endDate)
    }

    // ---- AC2: lenient time parsing ----

    @Test
    fun parses_the_lenient_time_formats() {
        val cases = mapOf(
            "9" to LocalTime(9, 0), "09" to LocalTime(9, 0), "930" to LocalTime(9, 30), "0930" to LocalTime(9, 30),
            "1930" to LocalTime(19, 30), "123" to LocalTime(1, 23), "19h30" to LocalTime(19, 30),
            "19.30" to LocalTime(19, 30), " 8:15 " to LocalTime(8, 15), "14:30" to LocalTime(14, 30),
            "0" to LocalTime(0, 0), "23:59" to LocalTime(23, 59),
        )
        for ((text, expected) in cases) assertEquals(expected, parseTimeInput(text), "'$text'")
    }

    @Test
    fun rejects_what_is_not_a_time() {
        for (text in listOf("", "   ", "ab", "24:00", "7:60", "9:5", "12345", "25", "1:2:3")) {
            assertNull(parseTimeInput(text), "'$text'")
        }
    }

    // ---- AC3: apply ----

    @Test
    fun moving_the_start_date_moves_the_end_date_by_the_same_days() {
        val timed = form(startDate = d15, endDate = d15).apply(FormEdit.StartDate(LocalDate(2026, 12, 20)))
        assertEquals(LocalDate(2026, 12, 20), timed.startDate)
        assertEquals(LocalDate(2026, 12, 20), timed.endDate)
        val span = form(allDay = true, startDate = d15, endDate = LocalDate(2026, 12, 17))
            .apply(FormEdit.StartDate(LocalDate(2026, 12, 20)))
        assertEquals(LocalDate(2026, 12, 20), span.startDate)
        assertEquals(LocalDate(2026, 12, 22), span.endDate)
    }

    @Test
    fun moving_the_start_date_back_moves_the_end_back_and_crosses_a_month() {
        val f = form(startDate = LocalDate(2027, 1, 2), endDate = LocalDate(2027, 1, 3))
            .apply(FormEdit.StartDate(LocalDate(2026, 12, 30)))
        assertEquals(LocalDate(2026, 12, 30), f.startDate)
        assertEquals(LocalDate(2026, 12, 31), f.endDate)
    }

    @Test
    fun moving_the_start_time_keeps_the_duration() {
        val f = form(startTime = "19:00", endTime = "20:00").apply(FormEdit.StartTime("18:30")).apply(FormEdit.CommitStartTime)
        assertEquals("18:30", f.startTime)
        assertEquals("19:30", f.endTime)
        assertEquals(d15, f.endDate)
    }

    @Test
    fun moving_the_start_time_past_midnight_moves_the_end_to_the_next_day() {
        val f = form(startTime = "19:00", endTime = "20:00").apply(FormEdit.StartTime("23:30")).apply(FormEdit.CommitStartTime)
        assertEquals("23:30", f.startTime)
        assertEquals("00:30", f.endTime)
        assertEquals(LocalDate(2026, 12, 16), f.endDate)
    }

    @Test
    fun moving_the_start_time_keeps_a_duration_that_crosses_midnight() {
        // 23:00 on the 15th to 01:00 on the 16th is 2 h; a start of 22:00 ends at 00:00 on the 16th.
        val f = form(startTime = "23:00", endDate = LocalDate(2026, 12, 16), endTime = "01:00").apply(FormEdit.StartTime("22:00")).apply(FormEdit.CommitStartTime)
        assertEquals("22:00", f.startTime)
        assertEquals("00:00", f.endTime)
        assertEquals(LocalDate(2026, 12, 16), f.endDate)
    }

    @Test
    fun an_unparseable_start_time_only_sets_the_text() {
        val f = form(startTime = "19:00", endTime = "20:00").apply(FormEdit.StartTime("ab")).apply(FormEdit.CommitStartTime)
        assertEquals("ab", f.startTime)
        assertEquals("20:00", f.endTime)
        assertEquals(d15, f.endDate)
    }

    @Test
    fun when_the_old_start_does_not_parse_the_end_is_left_alone() {
        val f = form(startTime = "xx", endTime = "20:00").apply(FormEdit.StartTime("18:30")).apply(FormEdit.CommitStartTime)
        assertEquals("18:30", f.startTime)
        assertEquals("20:00", f.endTime)
    }

    @Test
    fun the_other_edits_set_only_their_own_field() {
        val base = form(startTime = "19:00", endTime = "20:00")
        assertEquals(base.copy(endDate = LocalDate(2026, 12, 18)), base.apply(FormEdit.EndDate(LocalDate(2026, 12, 18))))
        assertEquals(base.copy(endTime = "21:15"), base.apply(FormEdit.EndTime("21:15")))
        assertEquals(base.copy(title = "Novo"), base.apply(FormEdit.Title("Novo")))
        assertEquals(base.copy(location = "Sala 1"), base.apply(FormEdit.Location("Sala 1")))
        assertEquals(base.copy(description = "x\ny"), base.apply(FormEdit.Description("x\ny")))
        assertEquals(base.copy(category = EventCategory.STUDY), base.apply(FormEdit.Category(EventCategory.STUDY)))
        assertEquals(base.copy(category = null), base.copy(category = EventCategory.STUDY).apply(FormEdit.Category(null)))
    }

    @Test
    fun the_all_day_switch_flips_only_the_flag_and_toggling_twice_is_a_no_op() {
        val base = form(startTime = "19:00", endTime = "20:00")
        val on = base.apply(FormEdit.AllDay(true))
        assertEquals(base.copy(allDay = true), on)
        assertEquals("19:00", on.startTime)
        assertEquals(base, on.apply(FormEdit.AllDay(false)))
    }

    @Test
    fun typing_and_reverting_the_title_gives_back_the_original_form() {
        val original = EventForm.from(timed())
        val back = original.apply(FormEdit.Title("Aa")).apply(FormEdit.Title("A"))
        assertEquals(original, back)
    }

    // ---- AC4: validate ----

    @Test
    fun a_valid_timed_form_has_no_errors_and_a_zero_length_event_is_valid() {
        assertEquals(emptySet(), validate(form()))
        assertEquals(emptySet(), validate(form(startTime = "19:00", endTime = "19:00")))
    }

    @Test
    fun a_blank_title_is_required() {
        assertEquals(setOf(EditorError.TitleRequired), validate(form(title = "   ")))
    }

    @Test
    fun bad_time_texts_are_reported_per_field() {
        assertEquals(setOf(EditorError.InvalidStartTime), validate(form(startTime = "ab")))
        assertEquals(setOf(EditorError.InvalidEndTime), validate(form(endTime = "25:00")))
        assertEquals(
            setOf(EditorError.InvalidStartTime, EditorError.InvalidEndTime),
            validate(form(startTime = "", endTime = "7:60")),
        )
    }

    @Test
    fun an_end_before_the_start_is_an_error_only_when_both_times_parse() {
        assertEquals(setOf(EditorError.EndBeforeStart), validate(form(startTime = "20:00", endTime = "19:59")))
        assertEquals(setOf(EditorError.EndBeforeStart), validate(form(endDate = LocalDate(2026, 12, 14))))
        assertEquals(emptySet(), validate(form(startTime = "23:00", endDate = LocalDate(2026, 12, 16), endTime = "01:00")))
        // An unreadable time reports itself, not also EndBeforeStart.
        assertEquals(setOf(EditorError.InvalidStartTime), validate(form(startTime = "zz", endTime = "10:00")))
    }

    @Test
    fun errors_add_up() {
        assertEquals(
            setOf(EditorError.TitleRequired, EditorError.EndBeforeStart),
            validate(form(title = "", startTime = "20:00", endTime = "19:00")),
        )
    }

    @Test
    fun all_day_ignores_the_time_texts_and_checks_only_the_dates() {
        assertEquals(emptySet(), validate(form(allDay = true, startTime = "zz", endTime = "")))
        assertEquals(
            setOf(EditorError.EndBeforeStart),
            validate(form(allDay = true, startDate = d15, endDate = LocalDate(2026, 12, 14))),
        )
        assertEquals(emptySet(), validate(form(allDay = true, startDate = d15, endDate = d15)))
    }

    // ---- AC5: toEvent ----

    @Test
    fun a_new_event_keeps_the_empty_id_and_builds_start_and_end_from_the_form() {
        val original = CalendarEvent("", "", LocalDateTime(2026, 12, 15, 9, 0), LocalDateTime(2026, 12, 15, 10, 0))
        val e = toEvent(original, form(title = "  Dentist  ", startTime = "14:30", endDate = LocalDate(2026, 12, 16), endTime = "01:05"))
        assertEquals("", e.id)
        assertEquals("Dentist", e.title)
        assertEquals(LocalDateTime(2026, 12, 15, 14, 30), e.start)
        assertEquals(LocalDateTime(2026, 12, 16, 1, 5), e.end)
        assertFalse(e.allDay)
    }

    @Test
    fun the_time_texts_are_read_leniently_when_building() {
        val e = toEvent(timed(), form(startTime = "9", endTime = "19h30"))
        assertEquals(LocalDateTime(2026, 12, 15, 9, 0), e.start)
        assertEquals(LocalDateTime(2026, 12, 15, 19, 30), e.end)
    }

    @Test
    fun the_title_loses_newlines_and_the_texts_are_trimmed_and_empty_becomes_null() {
        val e = toEvent(
            timed(),
            form(title = "Line one\nline two\r\nthree").copy(location = "   ", description = "  first\n\nsecond  "),
        )
        assertEquals("Line one line two three", e.title)
        assertNull(e.location)
        assertEquals("first\n\nsecond", e.description)
        assertNull(toEvent(timed(), form().copy(description = "")).description)
        assertEquals("Sala 1", toEvent(timed(), form().copy(location = " Sala 1 ")).location)
    }

    @Test
    fun an_all_day_event_runs_from_midnight_to_midnight_after_the_last_day() {
        val e = toEvent(
            allDay(), form(allDay = true, startDate = d15, endDate = LocalDate(2026, 12, 17), startTime = "zz", endTime = ""),
        )
        assertTrue(e.allDay)
        assertEquals(LocalDateTime(2026, 12, 15, 0, 0), e.start)
        assertEquals(LocalDateTime(2026, 12, 18, 0, 0), e.end)
    }

    @Test
    fun the_id_and_the_unknown_frontmatter_survive() {
        val original = timed().copy(extraFrontmatter = listOf("alarm: -30m", "tags: [a, b]"))
        val e = toEvent(original, EventForm.from(original).apply(FormEdit.Title("B")))
        assertEquals("ev-1", e.id)
        assertEquals(listOf("alarm: -30m", "tags: [a, b]"), e.extraFrontmatter)
    }

    @Test
    fun an_unedited_form_builds_the_same_event() {
        val original = timed().copy(location = "Sala 1", description = "Texto", category = EventCategory.FAMILY)
        assertEquals(original, toEvent(original, EventForm.from(original)))
        val day = allDay(17)
        assertEquals(day, toEvent(day, EventForm.from(day)))
    }

    @Test
    fun an_edited_note_round_trips_through_the_markdown_codec_with_unknown_keys_and_prose() {
        val original = timed().copy(
            description = "Intro line\n\n# Not a title\nlast line",
            extraFrontmatter = listOf("alarm: -30m", "tags: [a, b]"),
        )
        val edited = EventForm.from(original).apply(FormEdit.Title("New title")).apply(FormEdit.Category(EventCategory.STUDY))
        val text = MarkdownCodec.encode(toEvent(original, edited))
        val back = MarkdownCodec.decode("2026-12-15_x__ev-1.md", text)!!
        assertEquals("New title", back.title)
        assertEquals(EventCategory.STUDY, back.category)
        assertEquals(listOf("alarm: -30m", "tags: [a, b]"), back.extraFrontmatter)
        assertEquals("Intro line\n\n# Not a title\nlast line", back.description)
        assertEquals(LocalDateTime(2026, 12, 15, 19, 0), back.start)
        assertEquals(LocalDateTime(2026, 12, 15, 20, 30), back.end)
        assertTrue(text.contains("alarm: -30m\n") && text.contains("tags: [a, b]\n"), text)
    }

    @Test
    fun an_all_day_range_is_written_with_the_inclusive_last_day() {
        val e = toEvent(allDay(), form(allDay = true, startDate = d15, endDate = LocalDate(2026, 12, 17)))
        val text = MarkdownCodec.encode(e)
        assertTrue(text.contains("start: 2026-12-15\n"), text)
        assertTrue(text.contains("end: 2026-12-17\n"), text)
        assertTrue(text.contains("allDay: true\n"), text)
    }

    // ---- Review MUST 1: the duration moves with a COMMITTED start only ----
    // Assumed API: FormEdit.StartTime(text) only sets the text (typing, no shift); the data object FormEdit.CommitStartTime
    // (focus lost) normalises a readable start to HH:MM and shifts the end by (committed start - the previously committed
    // start). The form remembers the previously committed start itself (any representation; tests never name it).

    @Test
    fun typing_a_start_time_keystroke_by_keystroke_leaves_the_end_alone_until_it_is_committed() {
        var f = form(startTime = "19:00", endTime = "20:00")
        for (typed in listOf("", "1", "19", "193", "1930")) {
            f = f.apply(FormEdit.StartTime(typed))
            assertEquals(typed, f.startTime)
            assertEquals("20:00", f.endTime, "after typing '$typed'")
            assertEquals(d15, f.endDate, "after typing '$typed'")
        }
        f = f.apply(FormEdit.CommitStartTime)
        assertEquals("19:30", f.startTime)
        assertEquals("20:30", f.endTime)
        assertEquals(d15, f.endDate)
        assertEquals(emptySet(), validate(f))
    }

    @Test
    fun retyping_a_new_events_start_from_scratch_gives_the_same_duration() {
        var f = form(startTime = "09:00", endTime = "10:00")
        for (typed in listOf("", "1", "19", "193", "1930")) f = f.apply(FormEdit.StartTime(typed))
        f = f.apply(FormEdit.CommitStartTime)
        assertEquals("19:30", f.startTime)
        assertEquals("20:30", f.endTime)
        assertEquals(emptySet(), validate(f))
        assertEquals(LocalDateTime(2026, 12, 15, 20, 30), toEvent(timed(), f).end)
    }

    @Test
    fun committing_twice_does_not_shift_twice_and_a_second_retype_measures_from_the_first_commit() {
        val once = form(startTime = "19:00", endTime = "20:00").apply(FormEdit.StartTime("1830")).apply(FormEdit.CommitStartTime)
        assertEquals("18:30", once.startTime)
        assertEquals("19:30", once.endTime)
        assertEquals(once, once.apply(FormEdit.CommitStartTime))
        val twice = once.apply(FormEdit.StartTime("9")).apply(FormEdit.CommitStartTime)
        assertEquals("09:00", twice.startTime)
        assertEquals("10:00", twice.endTime)
    }

    @Test
    fun committing_an_unreadable_start_keeps_the_text_and_the_end_and_reports_it() {
        val f = form(startTime = "19:00", endTime = "20:00").apply(FormEdit.StartTime("19:")).apply(FormEdit.CommitStartTime)
        assertEquals("19:", f.startTime)
        assertEquals("20:00", f.endTime)
        assertEquals(setOf(EditorError.InvalidStartTime), validate(f))
    }

    @Test
    fun committing_an_untouched_start_changes_nothing() {
        val f = EventForm.from(timed())
        assertEquals(f, f.apply(FormEdit.CommitStartTime))
    }

    // ---- AC7: the date picker grid follows firstDayOfWeek ----

    @Test
    fun the_picker_grid_starts_on_the_configured_first_weekday() {
        val sunday = buildMonthGrid(LocalDate(2026, 12, 1), d15, d15, DayOfWeek.SUNDAY, emptyList())
        assertEquals(LocalDate(2026, 11, 29), sunday.weeks[0][0].date)
        val monday = buildMonthGrid(LocalDate(2026, 12, 1), d15, d15, DayOfWeek.MONDAY, emptyList())
        assertEquals(LocalDate(2026, 11, 30), monday.weeks[0][0].date)
    }
}
