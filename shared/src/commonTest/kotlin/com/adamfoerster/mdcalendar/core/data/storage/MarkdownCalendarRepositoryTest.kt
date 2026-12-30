package com.adamfoerster.mdcalendar.core.data.storage

import com.adamfoerster.mdcalendar.core.domain.LoadPhase
import com.adamfoerster.mdcalendar.core.domain.LoadProgress
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFails
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Reading: cache, change detection, failures and progress (AC1-5, AC16, AC17). */
@OptIn(ExperimentalCoroutinesApi::class)
class MarkdownCalendarRepositoryTest {

    private fun disk(vararg titles: String) = Disk().apply {
        titles.forEachIndexed { i, t -> files.put(notePath("ev-${i + 1}", t.lowercase()), noteText(t)) }
    }

    private fun many(count: Int) = Disk().apply {
        for (i in 1..count) files.put(notePath("ev-$i", "n$i"), noteText("N$i"))
    }

    private suspend fun MarkdownCalendarRepository.titles() = listEvents().map { it.title }.sorted()

    // ---- AC1: a second launch over an unchanged vault reads nothing ----

    @Test
    fun a_second_launch_reads_no_note_and_shows_the_cache_before_listing() = runTest {
        val disk = disk("A", "B", "C")
        with(disk) {
            val first = open()
            assertNull(first.repo.cachedEvents())
            assertEquals(listOf("A", "B", "C"), first.repo.titles())
            assertEquals(3, files.reads)
            first.kill()

            val second = launchApp()
            val listings = files.listings
            assertEquals(listOf("A", "B", "C"), second.cachedEvents()?.map { it.title }?.sorted())
            assertEquals(listings, files.listings)
            assertEquals(listOf("A", "B", "C"), second.titles())
            assertEquals(3, files.reads)
        }
    }

    // ---- AC2: only what differs is read again ----

    @Test
    fun a_note_with_an_older_modified_time_is_read_again_and_the_others_are_not() = runTest {
        val disk = disk("A", "B")
        with(disk) {
            val repo = launchApp()
            repo.listEvents()
            files.put(notePath("ev-1", "a"), noteText("Z"), modified = 900)
            assertEquals(listOf("B", "Z"), repo.titles())
            assertEquals(3, files.reads)
        }
    }

    @Test
    fun new_notes_appear_and_removed_notes_go() = runTest {
        val disk = disk("A", "B")
        with(disk) {
            val repo = launchApp()
            repo.listEvents()
            files.drop(notePath("ev-1", "a"))
            files.put(notePath("ev-3", "c"), noteText("C"))
            assertEquals(listOf("B", "C"), repo.titles())
            assertEquals(3, files.reads)
        }
    }

    @Test
    fun a_note_without_a_modified_time_is_read_on_every_pass() = runTest {
        val disk = Disk()
        with(disk) {
            files.put(notePath("ev-1", "a"), noteText("A"), modified = 0)
            val repo = launchApp()
            repo.listEvents()
            repo.listEvents()
            assertEquals(2, files.reads)
        }
    }

    // ---- AC3: the cache is disposable ----

    @Test
    fun a_corrupt_cache_is_ignored_and_the_folder_is_read_again() = runTest {
        val disk = disk("A", "B", "C")
        with(disk) {
            open().also { it.repo.listEvents(); it.kill() }
            cache.text = "{garbage"
            val repo = launchApp()
            assertNull(repo.cachedEvents())
            assertEquals(listOf("A", "B", "C"), repo.titles())
            assertEquals(6, files.reads)
        }
    }

    @Test
    fun a_cache_with_another_format_number_is_ignored() = runTest {
        val disk = disk("A", "B", "C")
        with(disk) {
            open().also { it.repo.listEvents(); it.kill() }
            val written = assertNotNull(cache.text)
            val format = Regex(""""format"\s*:\s*\d+""")
            assertTrue(format.containsMatchIn(written), written)
            cache.text = written.replace(format, "\"format\":9999")
            val repo = launchApp()
            assertNull(repo.cachedEvents())
            assertEquals(listOf("A", "B", "C"), repo.titles())
        }
    }

    @Test
    fun a_corrupt_cache_does_not_lose_a_pending_edit() = runTest {
        val disk = disk("A")
        with(disk) {
            val first = open()
            val a = first.repo.listEvents().single()
            first.repo.saveEvent(a.copy(title = "Edited"))
            first.kill()
            cache.text = "{garbage"
            assertEquals(listOf("Edited"), launchApp().titles())
        }
    }

    // ---- AC4: a failure never removes events ----

    @Test
    fun a_failed_root_listing_throws_and_keeps_the_events() = runTest {
        val disk = disk("A")
        with(disk) {
            val repo = launchApp()
            repo.listEvents()
            files.failRoot = true
            assertFails { repo.listEvents() }
            assertEquals(listOf("A"), repo.cachedEvents()?.map { it.title })
        }
    }

    @Test
    fun a_folder_that_cannot_be_listed_keeps_its_notes() = runTest {
        val disk = disk("A")
        with(disk) {
            files.put("202701/2027-01-05_b__ev-b.md", "---\nstart: 2027-01-05T09:00\nend: 2027-01-05T10:00\n---\n# B\n")
            val repo = launchApp()
            repo.listEvents()
            files.failFolders += "202612"
            assertEquals(listOf("A", "B"), repo.titles())
        }
    }

    @Test
    fun a_note_that_cannot_be_read_keeps_its_content_and_is_retried() = runTest {
        val disk = disk("A")
        with(disk) {
            val repo = launchApp()
            repo.listEvents()
            val path = notePath("ev-1", "a")
            files.put(path, noteText("Changed"), modified = 1500)
            files.failReads += path
            assertEquals(listOf("A"), repo.titles())
            files.failReads -= path
            assertEquals(listOf("Changed"), repo.titles())
        }
    }

    // ---- AC5 ----

    @Test
    fun sync_conflict_files_are_ignored() = runTest {
        val disk = disk("A")
        with(disk) {
            files.put("202612/2026-12-20_a__ev-1.sync-conflict-20261229-101010-ABC.md", noteText("Conflict"))
            assertEquals(listOf("A"), launchApp().titles())
        }
    }

    // ---- AC16: progress ----

    /** Every value `progress` took. Reads are spread over virtual time, so none is conflated away. */
    private fun TestScope.record(repo: MarkdownCalendarRepository): List<LoadProgress?> {
        val seen = mutableListOf<LoadProgress?>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { repo.progress.collect { seen += it } }
        return seen
    }

    private fun reading(done: Int, total: Int) = LoadProgress(LoadPhase.READING, done, total)

    @Test
    fun a_first_read_counts_then_reports_each_of_25_notes() = runTest {
        val disk = many(25)
        with(disk) {
            val repo = launchApp()
            val seen = record(repo)
            assertEquals(25, repo.listEvents().size)
            val expected = listOf(null, reading(0, 0)) + (0..25).map { reading(it, 25) } + listOf(null)
            assertEquals(expected, seen)
        }
    }

    private suspend fun TestScope.totalsWhenChanged(changed: Int): List<Int> {
        val disk = many(25)
        with(disk) {
            val repo = launchApp()
            repo.listEvents()
            val seen = record(repo)
            for (i in 1..changed) files.put(notePath("ev-$i", "n$i"), noteText("M$i"), modified = 1500)
            assertEquals(changed, repo.listEvents().count { it.title.startsWith("M") })
            return seen.filterNotNull().map { it.total }.distinct()
        }
    }

    @Test
    fun a_cached_read_of_9_changed_notes_shows_no_progress() = runTest {
        assertEquals(emptyList(), totalsWhenChanged(9))
    }

    @Test
    fun a_cached_read_of_10_changed_notes_shows_progress() = runTest {
        assertEquals(listOf(10), totalsWhenChanged(10))
    }

    // ---- AC17: an interrupted first load resumes ----

    @Test
    fun a_first_load_killed_after_250_reads_resumes_from_the_saved_200() = runTest {
        val disk = many(450)
        with(disk) {
            files.hangAfterReads = 250
            val first = open()
            backgroundScope.launch { first.repo.listEvents() }
            runCurrent()
            assertEquals(250, files.reads)
            first.kill()
            runCurrent()

            files.hangAfterReads = Int.MAX_VALUE
            assertEquals(450, launchApp().listEvents().size)
            val again = files.reads - 250
            assertTrue(again in 200..250, "read again: $again")
        }
    }

    // ---- AC10: a load never reverts, drops or duplicates a pending change ----

    private suspend fun TestScope.editDuringLoad(writeFirst: Boolean) {
        val disk = disk("A", "B", "C")
        with(disk) {
            val repo = launchApp()
            val events = repo.listEvents()
            listOf("ev-1" to "a", "ev-2" to "b", "ev-3" to "c").forEach { (id, slug) ->
                files.put(notePath(id, slug), noteText(slug.uppercase()), modified = 1500)
            }
            val gate = CompletableDeferred<Unit>()
            files.gateReadsOf = { it == notePath("ev-3", "c") }
            files.readGate = gate
            var loaded: List<String>? = null
            backgroundScope.launch { loaded = repo.titles() }
            runCurrent()
            assertNull(loaded, "the load is waiting")

            repo.saveEvent(events.single { it.id == "ev-1" }.copy(title = "Edited"))
            repo.deleteEvent(events.single { it.id == "ev-2" })
            if (writeFirst) {
                after(1_000)
                assertEquals(2, files.paths().size)
                assertEquals(emptyList(), outbox.names())
            }
            gate.complete(Unit)
            runCurrent()
            assertEquals(listOf("C", "Edited"), loaded)
            assertEquals(listOf("C", "Edited"), repo.titles())
        }
    }

    @Test
    fun a_load_that_ends_before_the_write_keeps_the_pending_edit_and_delete() = runTest { editDuringLoad(writeFirst = false) }

    @Test
    fun a_load_that_ends_after_the_write_keeps_the_written_edit_and_delete() = runTest { editDuringLoad(writeFirst = true) }

    // ---- AC18, AC19: import ----

    private fun ics(count: Int) = buildString {
        append("BEGIN:VCALENDAR\nVERSION:2.0\n")
        for (i in 1..count) append("BEGIN:VEVENT\nUID:u$i\nSUMMARY:E$i\nDTSTART:20261220T090000\nDTEND:20261220T100000\nEND:VEVENT\n")
        append("END:VCALENDAR\n")
    }

    @Test
    fun importing_12_events_lists_the_vault_once_and_reports_importing_then_writing() = runTest {
        val disk = Disk()
        with(disk) {
            val repo = launchApp()
            val seen = record(repo)
            assertEquals(12, repo.importIcs(ics(12)))
            after(5_000)
            assertEquals(12, files.writes)
            assertEquals(1, files.listings)
            val importing = seen.indexOf(LoadProgress(LoadPhase.IMPORTING, 12, 12))
            val written = seen.indexOfLast { it?.phase == LoadPhase.WRITING }
            assertTrue(importing >= 0 && written > importing, "$seen")
            assertEquals(12, seen[written]!!.total)
            assertNull(seen.last())
            assertNull(repo.progress.value)
        }
    }

    @Test
    fun importing_9_events_never_shows_the_writing_phase() = runTest {
        val disk = Disk()
        with(disk) {
            val repo = launchApp()
            val seen = record(repo)
            assertEquals(9, repo.importIcs(ics(9)))
            after(5_000)
            assertEquals(9, files.writes)
            assertTrue(LoadProgress(LoadPhase.IMPORTING, 9, 9) in seen, "$seen")
            assertEquals(emptyList(), seen.filter { it?.phase == LoadPhase.WRITING })
        }
    }
}
