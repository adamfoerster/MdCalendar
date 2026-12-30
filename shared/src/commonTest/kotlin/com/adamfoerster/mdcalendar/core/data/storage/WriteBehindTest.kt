package com.adamfoerster.mdcalendar.core.data.storage

import com.adamfoerster.mdcalendar.core.data.markdown.MarkdownCodec
import com.adamfoerster.mdcalendar.core.domain.CalendarEvent
import com.adamfoerster.mdcalendar.core.domain.FolderChange
import com.adamfoerster.mdcalendar.core.domain.Frequency
import com.adamfoerster.mdcalendar.core.domain.PendingWrites
import com.adamfoerster.mdcalendar.core.domain.Recurrence
import com.adamfoerster.mdcalendar.core.domain.SeriesEdits
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFails
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The write queue (AC7, 8, 11-15) and series edits over it. */
@OptIn(ExperimentalCoroutinesApi::class)
class WriteBehindTest {

    private val path = notePath("ev-1", "dentist")
    private fun disk() = Disk().apply { files.put(path, noteText("Dentist")) }

    private suspend fun MarkdownCalendarRepository.titles() = listEvents().map { it.title }.sorted()
    private fun MarkdownCalendarRepository.pending() = pendingWrites.value

    // ---- AC7 ----

    @Test
    fun a_save_returns_before_the_file_is_written_and_writes_after_one_second() = runTest {
        val disk = Disk()
        with(disk) {
            val repo = launchApp()
            val saved = repo.saveEvent(newEvent("Dentist"))
            assertEquals(1, outbox.names().size)
            assertEquals(listOf(saved), repo.listEvents())
            after(999)
            assertEquals(0, files.writeAttempts)
            after(1)
            assertEquals(1, files.writes)
            assertEquals(MarkdownCodec.encode(saved), files.text(notePath(saved.id, "dentist")))
            assertEquals(emptyList(), outbox.names())
        }
    }

    @Test
    fun a_save_returns_while_an_earlier_write_is_stuck() = runTest {
        val disk = Disk()
        with(disk) {
            val repo = launchApp()
            files.writeGate = CompletableDeferred()
            repo.saveEvent(newEvent("One"))
            after(1_000)
            repo.saveEvent(newEvent("Two"))
            assertEquals(listOf("One", "Two"), repo.titles())
        }
    }

    // ---- AC8: being killed loses and duplicates nothing ----

    @Test
    fun killed_before_the_write_the_next_launch_shows_and_writes_it_even_with_no_cache() = runTest {
        val disk = Disk()
        with(disk) {
            val first = open()
            val saved = first.repo.saveEvent(newEvent("Dentist"))
            first.kill()
            cache.text = null
            val repo = launchApp()
            assertEquals(listOf("Dentist"), repo.titles())
            after(2_000)
            assertEquals(listOf(notePath(saved.id, "dentist")), files.paths())
            assertEquals(emptyList(), outbox.names())
        }
    }

    private suspend fun TestScope.killedBetweenWriteAndRowRemoval(existing: Boolean) {
        val disk = if (existing) disk() else Disk()
        with(disk) {
            val first = open()
            val event = if (existing) first.repo.listEvents().single().copy(location = "Here") else newEvent("Dentist")
            outbox.failDeletes = true
            val saved = first.repo.saveEvent(event)
            after(1_000)
            first.kill()
            assertEquals(1, outbox.names().size)
            assertEquals(1, files.paths().size)
            outbox.failDeletes = false
            val repo = launchApp()
            repo.listEvents()
            after(5_000)
            assertEquals(listOf(notePath(saved.id, "dentist")), files.paths())
            assertEquals(MarkdownCodec.encode(saved), files.text(files.paths().single()))
            assertEquals(emptyList(), outbox.names())
            assertEquals(listOf("Dentist"), repo.titles())
        }
    }

    @Test
    fun killed_after_writing_a_new_note_no_duplicate_appears() = runTest { killedBetweenWriteAndRowRemoval(existing = false) }

    @Test
    fun killed_after_writing_an_edit_no_conflict_copy_appears() = runTest { killedBetweenWriteAndRowRemoval(existing = true) }

    @Test
    fun a_half_written_new_note_is_overwritten() = runTest {
        val disk = Disk()
        with(disk) {
            val first = open()
            val saved = first.repo.saveEvent(newEvent("Dentist"))
            first.kill()
            val target = notePath(saved.id, "dentist")
            files.put(target, MarkdownCodec.encode(saved).take(20))
            val repo = launchApp()
            repo.listEvents()
            after(5_000)
            assertEquals(listOf(target), files.paths())
            assertEquals(MarkdownCodec.encode(saved), files.text(target))
        }
    }

    // ---- AC11: a refused write ----

    @Test
    fun a_refused_write_stays_shown_and_queued_and_goes_through_on_retry() = runTest {
        val disk = disk()
        with(disk) {
            val repo = launchApp()
            val event = repo.listEvents().single()
            files.refusingRoots += FakeVaultFiles.DEFAULT
            val saved = repo.saveEvent(event.copy(location = "Here"))
            after(1_000)
            assertEquals(PendingWrites(1, failing = true), repo.pending())
            assertEquals(listOf(saved), repo.listEvents())
            assertEquals(noteText("Dentist"), files.text(path))
            files.refusingRoots.clear()
            after(2_000)
            assertEquals(MarkdownCodec.encode(saved), files.text(path))
            assertEquals(PendingWrites(0, failing = false), repo.pending())
        }
    }

    @Test
    fun retries_double_from_2_seconds_and_stop_growing_at_30() = runTest {
        val disk = Disk()
        with(disk) {
            val repo = launchApp()
            files.refusingRoots += FakeVaultFiles.DEFAULT
            repo.saveEvent(newEvent("A"))
            // Attempts at 1, 3, 7, 15, 31 and 61 seconds.
            var now = 0L
            for ((at, attempts) in listOf(1_000L to 1, 3_000L to 2, 7_000L to 3, 15_000L to 4, 31_000L to 5, 61_000L to 6)) {
                after(at - 1 - now)
                assertEquals(attempts - 1, files.writeAttempts, "just before $at")
                after(1)
                assertEquals(attempts, files.writeAttempts, "at $at")
                now = at
            }
        }
    }

    @Test
    fun a_row_that_fails_does_not_hold_back_the_next() = runTest {
        val disk = Disk()
        with(disk) {
            val repo = launchApp()
            files.refuseWhen = { "stuck" in it }
            repo.saveEvent(newEvent("Stuck"))
            val free = repo.saveEvent(newEvent("Free"))
            after(1_000)
            assertEquals(listOf(notePath(free.id, "free")), files.paths())
            assertEquals(PendingWrites(1, failing = true), repo.pending())
        }
    }

    // ---- AC12: conflict at write time ----

    private val outside = noteText("Dentist", extra = "tags: [outside]\n", body = "\nWritten in Obsidian.\n")

    @Test
    fun an_outside_change_is_kept_in_a_conflict_copy_and_ours_takes_the_name() = runTest {
        val disk = disk()
        with(disk) {
            val repo = launchApp()
            val saved = repo.saveEvent(repo.listEvents().single().copy(location = "Ours"))
            files.put(path, outside, modified = 1500)
            after(1_000)
            val copy = "202612/2026-12-20_dentist__ev-1 (conflict 2026-12-29).md"
            assertEquals(listOf(copy, path).sorted(), files.paths())
            assertEquals(outside, files.text(copy))
            assertEquals(MarkdownCodec.encode(saved), files.text(path))
            assertEquals(emptyList(), outbox.names())
        }
    }

    @Test
    fun a_new_stamp_with_the_same_text_is_no_conflict() = runTest {
        val disk = disk()
        with(disk) {
            val repo = launchApp()
            val saved = repo.saveEvent(repo.listEvents().single().copy(location = "Ours"))
            files.put(path, noteText("Dentist"), modified = 1500)
            after(1_000)
            assertEquals(listOf(path), files.paths())
            assertEquals(MarkdownCodec.encode(saved), files.text(path))
        }
    }

    @Test
    fun a_note_renamed_outside_with_the_same_id_ends_as_one_file() = runTest {
        val disk = disk()
        with(disk) {
            val repo = launchApp()
            val saved = repo.saveEvent(repo.listEvents().single().copy(location = "Ours"))
            files.drop(path)
            files.put("202612/renamed__ev-1.md", noteText("Dentist"), modified = 1500)
            after(1_000)
            assertEquals(1, files.paths().size, "${files.paths()}")
            assertEquals(MarkdownCodec.encode(saved), files.text(files.paths().single()))
        }
    }

    // ---- AC13 ----

    @Test
    fun deleting_a_note_that_changed_outside_leaves_it_and_shows_it_again() = runTest {
        val disk = disk()
        with(disk) {
            val repo = launchApp()
            repo.deleteEvent(repo.listEvents().single())
            assertEquals(emptyList(), repo.listEvents())
            files.put(path, outside, modified = 1500)
            after(1_000)
            assertEquals(outside, files.text(path))
            assertEquals(emptyList(), outbox.names())
            assertEquals(listOf("ev-1"), repo.listEvents().map { it.id })
        }
    }

    @Test
    fun deleting_a_note_already_gone_is_done() = runTest {
        val disk = disk()
        with(disk) {
            val repo = launchApp()
            repo.deleteEvent(repo.listEvents().single())
            files.drop(path)
            after(1_000)
            assertEquals(emptyList(), outbox.names())
            assertEquals(PendingWrites(0, failing = false), repo.pending())
        }
    }

    // ---- AC14 ----

    @Test
    fun flush_writes_without_waiting_for_the_pause() = runTest {
        val disk = Disk()
        with(disk) {
            val repo = launchApp()
            repo.saveEvent(newEvent("A"))
            repo.flush()
            assertEquals(1, files.writes)
            assertEquals(0L, currentTime)
        }
    }

    // ---- AC15: changing folder ----

    @Test
    fun changing_folder_writes_the_pending_rows_to_the_old_one_first() = runTest {
        val disk = Disk()
        with(disk) {
            val repo = launchApp()
            repo.saveEvent(newEvent("A"))
            assertEquals(FolderChange.Changed, repo.setFolder("B", "b"))
            assertEquals(listOf(FakeVaultFiles.DEFAULT), files.writtenRoots)
            assertEquals(emptyList(), files.paths("B"))
            assertEquals("b", repo.activeFolderLabel())
            assertEquals(emptyList(), repo.listEvents())
        }
    }

    private suspend fun TestScope.blockedChange(target: String?, label: String?) {
        val disk = Disk()
        with(disk) {
            val repo = launchApp()
            assertEquals(FolderChange.Changed, repo.setFolder("A", "a"))
            files.refusingRoots += "A"
            repo.saveEvent(newEvent("One"))
            repo.saveEvent(newEvent("Two"))

            assertEquals(FolderChange.Blocked(2), repo.setFolder(target, label))
            assertEquals("a", repo.activeFolderLabel())
            assertEquals(listOf("One", "Two"), repo.titles())
            assertEquals(2, outbox.names().size)
            assertEquals(emptyList(), files.writtenRoots)

            files.refusingRoots.clear()
            assertEquals(FolderChange.Changed, repo.setFolder(target, label))
            assertEquals(listOf("A", "A"), files.writtenRoots)
            assertEquals(label, repo.activeFolderLabel())
            assertEquals(emptyList(), repo.listEvents())
        }
    }

    @Test
    fun a_refusing_folder_blocks_the_change_to_another_folder() = runTest { blockedChange("B", "b") }

    @Test
    fun a_refusing_folder_blocks_the_change_to_the_default_folder() = runTest { blockedChange(null, null) }

    @Test
    fun picking_the_same_folder_while_it_refuses_is_allowed_and_retries() = runTest {
        val disk = Disk()
        with(disk) {
            val repo = launchApp()
            repo.setFolder("A", "a")
            files.refusingRoots += "A"
            repo.saveEvent(newEvent("One"))
            assertEquals(FolderChange.Changed, repo.setFolder("A", "a"))
            runCurrent()
            assertEquals(1, files.writeAttempts)
            assertEquals(1, outbox.names().size)
        }
    }

    @Test
    fun a_load_of_the_old_folder_is_discarded_by_a_folder_change() = runTest {
        val disk = Disk()
        with(disk) {
            files.put(notePath("ev-1", "old"), noteText("Old"), root = "A")
            files.put(notePath("ev-2", "new"), noteText("New"), root = "B")
            val repo = launchApp()
            repo.setFolder("A", "a")
            val gate = CompletableDeferred<Unit>()
            files.readGate = gate
            files.gateReadsOf = { "old" in it }
            var loaded: List<String>? = null
            backgroundScope.launch { loaded = repo.titles() }
            runCurrent()
            assertNull(loaded)
            assertEquals(FolderChange.Changed, repo.setFolder("B", "b"))
            gate.complete(Unit)
            runCurrent()
            assertEquals(listOf("New"), loaded)
            assertEquals(listOf("New"), repo.cachedEvents()?.map { it.title })
        }
    }

    @Test
    fun at_launch_a_missing_folder_with_pending_rows_does_not_fall_back() = runTest {
        val disk = Disk()
        with(disk) {
            val first = open()
            first.repo.setFolder("A", "a")
            first.repo.listEvents()
            files.refusingRoots += "A"
            first.repo.saveEvent(newEvent("Waiting"))
            after(1_000)
            first.kill()

            files.missingRoots += "A"
            val repo = launchApp()
            assertEquals(listOf("Waiting"), repo.cachedEvents()?.map { it.title })
            runCatching { repo.listEvents() }
            after(60_000)
            assertEquals("a", repo.activeFolderLabel())
            assertEquals(PendingWrites(1, failing = true), repo.pending())
            assertEquals(emptyList(), files.writtenRoots)
            assertEquals(emptyList(), files.paths())
        }
    }

    @Test
    fun at_launch_a_missing_folder_with_an_empty_queue_falls_back_to_the_default() = runTest {
        val disk = Disk()
        with(disk) {
            files.put(path, noteText("Dentist"))
            val first = open()
            first.repo.setFolder("A", "a")
            first.kill()
            files.missingRoots += "A"
            val repo = launchApp()
            assertEquals(listOf("Dentist"), repo.titles())
            assertNull(repo.activeFolderLabel())
        }
    }

    // ---- series edits over the queue ----

    private val seriesPath = "recurring/2026-12-21_class__s.md"
    private val seriesText = "---\nstart: 2026-12-21T09:00\nend: 2026-12-21T10:00\nrrule: FREQ=DAILY\n---\n# Class\n"

    private suspend fun split(repo: MarkdownCalendarRepository, series: CalendarEvent) =
        SeriesEdits.split(repo, series, LocalDate(2026, 12, 23), series.copy(title = "Later", recurrence = Recurrence(Frequency.DAILY)))

    @Test
    fun a_split_whose_second_half_cannot_be_queued_leaves_no_row() = runTest {
        val disk = Disk()
        with(disk) {
            files.put(seriesPath, seriesText)
            val repo = launchApp()
            val series = repo.listEvents().single()
            outbox.failWrites += 2
            assertFails { split(repo, series) }
            assertEquals(emptyList(), outbox.names())
            assertEquals(listOf(series), repo.listEvents())
            after(5_000)
            assertEquals(listOf(seriesPath), files.paths())
        }
    }

    @Test
    fun a_split_whose_second_write_fails_shows_both_and_keeps_one_row() = runTest {
        val disk = Disk()
        with(disk) {
            files.put(seriesPath, seriesText)
            val repo = launchApp()
            val series = repo.listEvents().single()
            files.refuseWhen = { "__s" in it }
            split(repo, series)
            after(1_000)
            assertEquals(listOf("Class", "Later"), repo.titles())
            assertEquals(1, outbox.names().size)
            assertEquals(2, files.paths().size)
            assertTrue(files.text(seriesPath) == seriesText)
        }
    }
}
