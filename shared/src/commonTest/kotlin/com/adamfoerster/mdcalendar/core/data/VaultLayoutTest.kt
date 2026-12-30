package com.adamfoerster.mdcalendar.core.data

import com.adamfoerster.mdcalendar.core.data.markdown.VaultLayout
import com.adamfoerster.mdcalendar.core.domain.CalendarEvent
import com.adamfoerster.mdcalendar.core.domain.Frequency
import com.adamfoerster.mdcalendar.core.domain.Recurrence
import kotlinx.datetime.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * AC1-4. Assumed API: `object VaultLayout { folderFor(event): String; isEventFolder(name): Boolean;
 * resolveIds(files: List<Pair<folder, fileName>>): List<String> }` (ids in input order).
 */
class VaultLayoutTest {
    @Test
    fun a_sync_conflict_copy_is_not_a_note() {
        assertTrue(VaultLayout.isNote("2026-12-20_dentist__ev-1.md"))
        assertTrue(VaultLayout.isNote("2026-12-20_dentist__ev-1 (conflict 2026-12-29).md"))
        assertFalse(VaultLayout.isNote("2026-12-20_dentist__ev-1.sync-conflict-20261229-101010-ABC.md"))
        assertFalse(VaultLayout.isNote("photo.png"))
    }

    private fun event(month: Int, year: Int = 2026) =
        CalendarEvent("x", "X", LocalDateTime(year, month, 3, 9, 0), LocalDateTime(year, month, 3, 10, 0))

    @Test
    fun the_folder_is_the_month_of_the_start_or_recurring() {
        assertEquals("202612", VaultLayout.folderFor(event(12)))
        assertEquals("202701", VaultLayout.folderFor(event(1, 2027)))
        assertEquals("recurring", VaultLayout.folderFor(event(12).copy(recurrence = Recurrence(Frequency.DAILY))))
        assertEquals("recurring", VaultLayout.folderFor(event(12).copy(extraFrontmatter = listOf("rrule: FREQ=HOURLY"))))
    }

    @Test
    fun only_valid_month_folders_and_recurring_are_event_folders() {
        for (name in listOf("202612", "202601", "recurring", "Recurring")) assertTrue(VaultLayout.isEventFolder(name), name)
        for (name in listOf("202600", "202613", "2026-12", "20261", "notes", ".obsidian", "")) {
            assertFalse(VaultLayout.isEventFolder(name), name)
        }
    }

    @Test
    fun the_first_folder_in_name_order_keeps_a_shared_id() {
        assertEquals(listOf("202602-Rent", "Rent"), VaultLayout.resolveIds(listOf("202602" to "Rent.md", "202601" to "Rent.md")))
    }
}
