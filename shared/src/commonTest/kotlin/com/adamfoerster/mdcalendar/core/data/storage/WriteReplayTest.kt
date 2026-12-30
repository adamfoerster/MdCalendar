package com.adamfoerster.mdcalendar.core.data.storage

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.hours

/** Replays after a kill that left the file written and the row behind. */
@OptIn(ExperimentalCoroutinesApi::class)
class WriteReplayTest {

    @Test
    fun deleting_after_a_kill_also_removes_the_note_the_row_had_already_written() = runTest {
        val disk = Disk()
        with(disk) {
            val first = open()
            outbox.failDeletes = true
            first.repo.saveEvent(newEvent("Dentist"))
            after(1_000)
            first.kill()
            outbox.failDeletes = false
            cache.text = null // killed before the cache was saved
            // The delete comes before the replay has run.
            val repo = launchApp(pause = 1.hours)
            repo.deleteEvent(repo.listEvents().single())
            repo.flush()
            assertEquals(emptyList(), files.paths())
            assertEquals(emptyList(), repo.listEvents())
        }
    }

    @Test
    fun an_old_file_changed_outside_between_a_kill_and_the_replay_is_kept() = runTest {
        val old = notePath("ev-1", "dentist")
        val disk = Disk().apply { files.put(old, noteText("Dentist")) }
        with(disk) {
            val first = open()
            val event = first.repo.listEvents().single()
            files.refuseWhen = { it == old } // the new name is written, the old one cannot be removed
            first.repo.saveEvent(event.copy(title = "Renamed"))
            after(1_000)
            first.kill()
            files.refuseWhen = null
            val outside = noteText("Dentist", body = "\nWritten outside.\n")
            files.put(old, outside, modified = 1500)
            launchApp()
            after(5_000)
            assertTrue(files.paths().any { files.text(it) == outside }, "${files.paths()}")
            assertEquals(emptyList(), outbox.names())
        }
    }
}
