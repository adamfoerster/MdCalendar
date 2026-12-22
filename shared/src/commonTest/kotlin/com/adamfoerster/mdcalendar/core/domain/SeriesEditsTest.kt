package com.adamfoerster.mdcalendar.core.domain

import com.adamfoerster.mdcalendar.core.domain.RecurrenceFixtures.d
import com.adamfoerster.mdcalendar.core.domain.RecurrenceFixtures.daily
import com.adamfoerster.mdcalendar.core.domain.RecurrenceFixtures.series
import com.adamfoerster.mdcalendar.feature.FakeCalendarRepository
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFails
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * AC8. Assumed API: `object SeriesEdits` in core.domain with suspend `detach(repo, series, date, edited)`,
 * `split(repo, series, date, edited)`, `skip(repo, series, date)`, `endBefore(repo, series, date)` and
 * `hasEarlierOccurrence(series, date): Boolean`. `edited` is the occurrence copy with the user's changes.
 */
class SeriesEditsTest {
    private fun shown(e: CalendarEvent) = occurrencesBetween(e, d(2026, 1, 1), d(2028, 1, 1)).map { it.start.date }

    private fun occurrence(e: CalendarEvent, date: LocalDate) = occurrencesBetween(e, date, date).single()

    private val five = series(d(2026, 12, 21), daily(RecurrenceEnd.Count(5)), exDates = setOf(d(2026, 12, 22), d(2026, 12, 25)))
        .copy(extraFrontmatter = listOf("uid: \"a@x\"", "alarm: -30m"))

    @Test
    fun splitting_a_counted_series_divides_the_count_and_the_excluded_dates() = runTest {
        val repo = FakeCalendarRepository(listOf(five))
        val date = d(2026, 12, 24)
        SeriesEdits.split(repo, five, date, occurrence(five, date).copy(title = "New"))

        val old = repo.stored.single { it.id == "s" }
        assertEquals(RecurrenceEnd.Until(d(2026, 12, 23)), old.recurrence?.end)
        assertEquals(setOf(d(2026, 12, 22)), old.exDates)
        assertEquals(listOf(d(2026, 12, 21), d(2026, 12, 23)), shown(old))

        val new = repo.stored.single { it.id != "s" }
        assertEquals("New", new.title)
        assertNull(new.occurrence)
        assertEquals(RecurrenceEnd.Count(2), new.recurrence?.end)
        assertEquals(setOf(d(2026, 12, 25)), new.exDates)
        assertEquals(listOf(d(2026, 12, 24)), shown(new))
        assertEquals(listOf("alarm: -30m"), new.extraFrontmatter)
    }

    @Test
    fun splitting_an_every_two_weeks_series_keeps_the_rhythm() = runTest {
        val s = series(
            d(2026, 12, 21),
            Recurrence(
                Frequency.WEEKLY, interval = 2, weekdays = setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY),
                end = RecurrenceEnd.Until(d(2027, 1, 20)),
            ),
        )
        val repo = FakeCalendarRepository(listOf(s))
        SeriesEdits.split(repo, s, d(2027, 1, 6), occurrence(s, d(2027, 1, 6)))
        assertEquals(listOf(d(2027, 1, 6), d(2027, 1, 18), d(2027, 1, 20)), shown(repo.stored.single { it.id != "s" }))
        assertEquals(listOf(d(2026, 12, 21), d(2026, 12, 23), d(2027, 1, 4)), shown(repo.stored.single { it.id == "s" }))
    }

    @Test
    fun splitting_with_repeat_set_to_none_makes_a_normal_event() = runTest {
        val repo = FakeCalendarRepository(listOf(five))
        val date = d(2026, 12, 23)
        SeriesEdits.split(repo, five, date, occurrence(five, date).copy(recurrence = null))
        val new = repo.stored.single { it.id != "s" }
        assertNull(new.recurrence)
        assertNull(new.occurrence)
        assertTrue(new.exDates.isEmpty())
        assertEquals(d(2026, 12, 23), new.start.date)
    }

    @Test
    fun detaching_writes_a_standalone_note_and_excludes_the_date() = runTest {
        val repo = FakeCalendarRepository(listOf(five))
        val date = d(2026, 12, 23)
        SeriesEdits.detach(repo, five, date, occurrence(five, date).copy(title = "Moved"))
        val note = repo.stored.single { it.id != "s" }
        assertEquals("Moved", note.title)
        assertNull(note.recurrence)
        assertNull(note.occurrence)
        assertTrue("recurrence-id: 2026-12-23" in note.extraFrontmatter, "${note.extraFrontmatter}")
        assertEquals(setOf(d(2026, 12, 22), d(2026, 12, 23), d(2026, 12, 25)), repo.stored.single { it.id == "s" }.exDates)
    }

    @Test
    fun a_failed_second_write_of_a_detach_removes_the_new_note() = runTest {
        val repo = FakeCalendarRepository(listOf(five)).apply { saveFailWhen = { it.id == "s" } }
        val date = d(2026, 12, 23)
        assertFails { SeriesEdits.detach(repo, five, date, occurrence(five, date).copy(title = "Moved")) }
        assertEquals(2, repo.saveCalls.size)
        assertEquals(listOf(five), repo.stored)
    }

    @Test
    fun a_failed_second_write_of_a_split_removes_the_new_series() = runTest {
        val repo = FakeCalendarRepository(listOf(five)).apply { saveFailWhen = { it.id == "s" } }
        val date = d(2026, 12, 24)
        assertFails { SeriesEdits.split(repo, five, date, occurrence(five, date)) }
        assertEquals(2, repo.saveCalls.size)
        assertEquals(listOf(five), repo.stored)
    }

    @Test
    fun skipping_excludes_one_date() = runTest {
        val repo = FakeCalendarRepository(listOf(five))
        SeriesEdits.skip(repo, five, d(2026, 12, 23))
        assertEquals(listOf(d(2026, 12, 21), d(2026, 12, 24)), shown(repo.stored.single()))
    }

    @Test
    fun skipping_the_only_occurrence_left_deletes_the_note() = runTest {
        val one = series(d(2026, 12, 21), daily(RecurrenceEnd.Count(2)), exDates = setOf(d(2026, 12, 22)))
        val repo = FakeCalendarRepository(listOf(one))
        SeriesEdits.skip(repo, one, d(2026, 12, 21))
        assertTrue(repo.stored.isEmpty())
    }

    @Test
    fun ending_before_a_date_keeps_only_the_earlier_ones() = runTest {
        val s = series(d(2026, 12, 21), daily())
        val repo = FakeCalendarRepository(listOf(s))
        SeriesEdits.endBefore(repo, s, d(2026, 12, 23))
        assertEquals(RecurrenceEnd.Until(d(2026, 12, 22)), repo.stored.single().recurrence?.end)
    }

    @Test
    fun following_is_offered_only_when_a_visible_occurrence_comes_before() {
        assertFalse(SeriesEdits.hasEarlierOccurrence(five, d(2026, 12, 21)))
        assertTrue(SeriesEdits.hasEarlierOccurrence(five, d(2026, 12, 23)))
        val firstExcluded = series(d(2026, 12, 21), daily(), exDates = setOf(d(2026, 12, 21)))
        assertFalse(SeriesEdits.hasEarlierOccurrence(firstExcluded, d(2026, 12, 22)))
    }
}
