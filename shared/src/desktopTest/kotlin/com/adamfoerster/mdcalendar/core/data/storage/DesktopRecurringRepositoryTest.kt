package com.adamfoerster.mdcalendar.core.data.storage

import com.adamfoerster.mdcalendar.core.domain.CalendarEvent
import com.adamfoerster.mdcalendar.core.domain.Frequency
import com.adamfoerster.mdcalendar.core.domain.Recurrence
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFails

/** AC2 and AC5 for the `recurring/` folder. */
class DesktopRecurringRepositoryTest {
    private val root = Files.createTempDirectory("mdcal-rec").toFile()
    private val dir = root.resolve("default")
    private val repo = DesktopCalendarRepository(DesktopSettingsStore(root.resolve("settings.properties")), dir)

    private val plain = CalendarEvent(
        "", "Class", LocalDateTime(2026, 12, 21, 9, 0), LocalDateTime(2026, 12, 21, 10, 0),
    )
    private val series = plain.copy(recurrence = Recurrence(Frequency.DAILY))

    private fun folders() = dir.walkTopDown().filter { it.isFile }.map { it.parentFile.name }.toList()

    @Test
    fun turning_repeat_on_and_off_moves_the_note_to_and_from_recurring() = runTest {
        val saved = repo.saveEvent(plain)
        repo.saveEvent(saved.copy(recurrence = Recurrence(Frequency.DAILY)))
        assertEquals(listOf("recurring"), folders())
        val on = repo.listEvents().single()
        assertEquals(saved.id, on.id)
        repo.saveEvent(on.copy(recurrence = null))
        assertEquals(listOf("202612"), folders())
        assertEquals(saved.id, repo.listEvents().single().id)
    }

    @Test
    fun an_existing_Recurring_folder_is_reused_without_losing_notes() = runTest {
        dir.resolve("Recurring").mkdirs()
        dir.resolve("Recurring/old__ev-old.md")
            .writeText("---\nstart: 2026-12-21T09:00\nend: 2026-12-21T10:00\nrrule: FREQ=DAILY\n---\n# Old\n")
        repo.saveEvent(series)
        repo.saveEvent(repo.listEvents().single { it.id == "ev-old" }.copy(location = "Here"))
        assertEquals(listOf("Recurring"), dir.listFiles().orEmpty().map { it.name })
        assertEquals(listOf("Class", "Old"), repo.listEvents().map { it.title }.sorted())
    }

    @Test
    fun saving_an_occurrence_is_rejected_and_the_series_is_untouched() = runTest {
        val saved = repo.saveEvent(series)
        assertFails { repo.saveEvent(saved.copy(occurrence = LocalDate(2026, 12, 23))) }
        assertEquals(listOf(saved), repo.listEvents())
    }
}
