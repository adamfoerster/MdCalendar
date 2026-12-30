package com.adamfoerster.mdcalendar.core.data.storage

import com.adamfoerster.mdcalendar.core.data.markdown.MarkdownCodec
import com.adamfoerster.mdcalendar.core.domain.FolderChange
import com.adamfoerster.mdcalendar.core.domain.PendingWrites
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** AC9: how edits merge into rows and in which order they are written. */
@OptIn(ExperimentalCoroutinesApi::class)
class VaultOutboxTest {

    private val path = notePath("ev-1", "a")
    private fun disk() = Disk().apply { files.put(path, noteText("A")) }

    @Test
    fun two_edits_become_one_row_and_one_write_over_the_original_base() = runTest {
        val disk = disk()
        with(disk) {
            val repo = launchApp()
            val a = repo.listEvents().single()
            val first = repo.saveEvent(a.copy(location = "One"))
            val second = repo.saveEvent(first.copy(location = "Two"))
            assertEquals(1, outbox.names().size)
            after(1_000)
            assertEquals(1, files.writes)
            assertEquals(listOf(path), files.paths())
            assertEquals(MarkdownCodec.encode(second), files.text(path))
            assertEquals(emptyList(), outbox.names())
        }
    }

    @Test
    fun an_event_created_and_deleted_before_its_write_never_reaches_the_folder() = runTest {
        val disk = Disk()
        with(disk) {
            val repo = launchApp()
            val saved = repo.saveEvent(newEvent("New"))
            repo.deleteEvent(saved)
            assertEquals(emptyList(), outbox.names())
            after(60_000)
            assertEquals(0, files.writeAttempts)
            assertEquals(emptyList(), files.paths())
        }
    }

    @Test
    fun a_new_event_deleted_while_being_written_is_removed_afterwards() = runTest {
        val disk = Disk()
        with(disk) {
            val repo = launchApp()
            val gate = CompletableDeferred<Unit>()
            files.writeGate = gate
            val saved = repo.saveEvent(newEvent("New"))
            after(1_000)
            assertEquals(1, files.writeAttempts)
            repo.deleteEvent(saved)
            assertEquals(emptyList(), repo.cachedEvents().orEmpty())
            gate.complete(Unit)
            after(5_000)
            assertEquals(emptyList(), files.paths())
            assertEquals(emptyList(), outbox.names())
            assertEquals(emptyList(), repo.listEvents())
        }
    }

    @Test
    fun an_edit_made_while_the_row_is_being_written_is_written_next() = runTest {
        val disk = disk()
        with(disk) {
            val repo = launchApp()
            val a = repo.listEvents().single()
            val gate = CompletableDeferred<Unit>()
            files.writeGate = gate
            val first = repo.saveEvent(a.copy(location = "One"))
            after(1_000)
            assertEquals(1, files.writeAttempts)
            val second = repo.saveEvent(first.copy(location = "Two"))
            files.writeGate = null
            gate.complete(Unit)
            after(5_000)
            assertEquals(listOf(path), files.paths(), "no conflict copy")
            assertEquals(MarkdownCodec.encode(second), files.text(path))
            assertEquals(emptyList(), outbox.names())
        }
    }

    @Test
    fun an_existing_event_edited_then_deleted_is_one_delete_row() = runTest {
        val disk = disk()
        with(disk) {
            val repo = launchApp()
            val a = repo.listEvents().single()
            repo.deleteEvent(repo.saveEvent(a.copy(location = "One")))
            assertEquals(1, outbox.names().size)
            after(1_000)
            assertEquals(0, files.writeAttempts)
            assertEquals(emptyList(), files.paths())
            assertEquals(emptyList(), outbox.names())
        }
    }

    @Test
    fun rows_are_written_oldest_first() = runTest {
        val disk = Disk()
        with(disk) {
            val repo = launchApp()
            val first = repo.saveEvent(newEvent("First"))
            val second = repo.saveEvent(newEvent("Second"))
            repo.saveEvent(first.copy(location = "Again"))
            after(1_000)
            assertEquals(listOf(notePath(first.id, "first"), notePath(second.id, "second")), files.writtenPaths)
        }
    }

    @Test
    fun an_unreadable_row_is_kept_counted_and_does_not_block_a_folder_change() = runTest {
        val disk = Disk()
        with(disk) {
            outbox.files["1.json"] = "{garbage"
            val repo = launchApp()
            repo.listEvents()
            after(60_000)
            assertEquals("{garbage", outbox.files["1.json"])
            assertEquals(1, repo.pendingWrites.value.count)
            assertEquals(FolderChange.Changed, repo.setFolder("B", "b"))
            assertTrue("1.json" in outbox.files)
        }
    }

    @Test
    fun a_save_that_cannot_be_queued_throws_and_shows_nothing() = runTest {
        val disk = Disk()
        with(disk) {
            val repo = launchApp()
            repo.listEvents()
            outbox.failWrites += 1
            assertTrue(runCatching { repo.saveEvent(newEvent("New")) }.isFailure)
            runCurrent()
            assertEquals(emptyList(), repo.listEvents())
            assertEquals(PendingWrites(0, failing = false), repo.pendingWrites.value)
        }
    }
}
