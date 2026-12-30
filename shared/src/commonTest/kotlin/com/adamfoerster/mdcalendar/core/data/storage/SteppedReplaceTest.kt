package com.adamfoerster.mdcalendar.core.data.storage

import com.adamfoerster.mdcalendar.core.data.markdown.MarkdownCodec
import com.adamfoerster.mdcalendar.core.domain.Today
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.job
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds

private enum class Step { CREATE, WRITE, DELETE, RENAME }

/**
 * A folder that writes the way SAF does, one step at a time. [killAt] makes the process die there (that step and all after
 * it do nothing; a write is left cut off), [refuse] makes one step fail while the app lives on.
 */
private class SteppedVaultFiles(val disk: FakeVaultFiles = FakeVaultFiles()) : VaultFiles by disk {
    var killAt: Step? = null
    var dead = false
    var refuse: (Step, String) -> Boolean = { _, _ -> false }
    private var clock = 5000L

    private fun step(step: Step, path: String) {
        if (killAt == step) dead = true
        check(!dead) { "killed at $step" }
        check(!refuse(step, path)) { "$step refused: $path" }
    }

    private inner class Folder(val folder: String) : StepFolder<String> {
        override fun find(name: String): String? = "$folder/$name".takeIf { disk.text(it) != null }
        override fun create(name: String): String = "$folder/$name".also {
            step(Step.CREATE, it)
            disk.put(it, "", ++clock)
        }

        override fun writeText(file: String, text: String) {
            if (killAt == Step.WRITE && !dead) disk.put(file, text.take(text.length / 2), ++clock)
            step(Step.WRITE, file)
            disk.put(file, text, ++clock)
        }

        override fun delete(file: String): Boolean {
            step(Step.DELETE, file)
            disk.drop(file)
            return true
        }

        override fun rename(file: String, name: String): String {
            step(Step.RENAME, file)
            val to = "$folder/$name"
            disk.put(to, disk.text(file)!!, ++clock)
            disk.drop(file)
            return to
        }
    }

    override suspend fun write(folder: String, name: String, text: String, inPlaceOf: String?): VaultFile {
        check(!dead) { "killed" }
        val path = Folder(folder).put(name, text, inPlaceOf == "$folder/$name")
        val stamp = disk.stat(path)!!
        return VaultFile(folder, path.substringAfter('/'), path, stamp)
    }

    override suspend fun delete(ref: String) {
        step(Step.DELETE, ref)
        disk.delete(ref)
    }
}

/** A replace that is interrupted or refused half way (AC8). */
@OptIn(ExperimentalCoroutinesApi::class)
class SteppedReplaceTest {

    private val old = notePath("ev-1", "dentist")

    private class World(val files: SteppedVaultFiles = SteppedVaultFiles()) {
        val cache = MemoryCacheStore()
        val outbox = MemoryOutboxStore()
        private var job: Job? = null

        fun TestScope.launchApp(): MarkdownCalendarRepository {
            job?.cancel()
            files.dead = false
            files.killAt = null
            val next = SupervisorJob(backgroundScope.coroutineContext.job)
            job = next
            return MarkdownCalendarRepository(
                files, cache, VaultOutbox(outbox), Today { LocalDate(2026, 12, 29) },
                CoroutineScope(backgroundScope.coroutineContext + next), 1.seconds,
            )
        }
    }

    private fun world() = World().apply { files.disk.put(old, noteText("Dentist")) }

    private suspend fun TestScope.killedDuringReplace(step: Step, editAgain: Boolean) {
        with(world()) {
            val first = launchApp()
            val event = first.listEvents().single()
            files.killAt = step
            var saved = first.saveEvent(event.copy(location = "Here"))
            after(1_000)
            assertEquals(1, outbox.names().size, "$step")
            val repo = launchApp()
            if (editAgain) saved = repo.saveEvent(saved.copy(location = "There"))
            after(60_000)
            val paths = files.disk.paths()
            assertEquals(1, paths.size, "$step $paths")
            assertEquals(MarkdownCodec.encode(saved), files.disk.text(paths.single()), "$step")
            assertEquals(emptyList(), outbox.names(), "$step")
            assertEquals(listOf("Dentist"), repo.listEvents().map { it.title }, "$step")
        }
    }

    @Test
    fun killed_at_any_step_of_a_replace_leaves_one_file() = runTest {
        for (step in Step.entries) killedDuringReplace(step, editAgain = false)
    }

    @Test
    fun killed_at_any_step_and_edited_again_leaves_one_file() = runTest {
        for (step in Step.entries) killedDuringReplace(step, editAgain = true)
    }

    @Test
    fun an_old_file_that_cannot_be_deleted_never_piles_up_copies() = runTest {
        with(world()) {
            val repo = launchApp()
            val event = repo.listEvents().single()
            files.refuse = { step, path -> step == Step.DELETE && path == old }
            val saved = repo.saveEvent(event.copy(location = "Here"))
            after(120_000)
            assertEquals(listOf(old), files.disk.paths())
            assertEquals(noteText("Dentist"), files.disk.text(old))
            assertTrue(repo.pendingWrites.value.failing)
            files.refuse = { _, _ -> false }
            after(60_000)
            assertEquals(listOf(old), files.disk.paths())
            assertEquals(MarkdownCodec.encode(saved), files.disk.text(old))
        }
    }

    @Test
    fun a_folder_that_refuses_every_delete_gets_at_most_one_extra_file() = runTest {
        with(world()) {
            val repo = launchApp()
            val event = repo.listEvents().single()
            files.refuse = { step, _ -> step == Step.DELETE }
            repo.saveEvent(event.copy(location = "Here"))
            after(120_000)
            assertTrue(files.disk.paths().size <= 2, "${files.disk.paths()}")
        }
    }

    @Test
    fun a_refused_create_write_or_rename_leaves_one_file() = runTest {
        for (refused in listOf(Step.CREATE, Step.WRITE, Step.RENAME)) {
            with(world()) {
                val repo = launchApp()
                val event = repo.listEvents().single()
                files.refuse = { step, _ -> step == refused }
                val saved = repo.saveEvent(event.copy(location = "Here"))
                after(10_000)
                files.refuse = { _, _ -> false }
                after(60_000)
                val paths = files.disk.paths()
                assertEquals(1, paths.size, "$refused $paths")
                assertEquals(MarkdownCodec.encode(saved), files.disk.text(paths.single()), "$refused")
            }
        }
    }

    @Test
    fun a_new_note_cut_off_and_then_edited_leaves_one_file() = runTest {
        with(World()) {
            val first = launchApp()
            files.killAt = Step.WRITE
            val saved = first.saveEvent(newEvent("Dentist"))
            after(1_000)
            val repo = launchApp()
            val edited = repo.saveEvent(saved.copy(location = "There"))
            after(60_000)
            assertEquals(listOf(notePath(saved.id, "dentist")), files.disk.paths())
            assertEquals(MarkdownCodec.encode(edited), files.disk.text(files.disk.paths().single()))
        }
    }

    @Test
    fun a_new_note_cut_off_and_then_renamed_leaves_one_file() = runTest {
        with(World()) {
            val first = launchApp()
            files.killAt = Step.WRITE
            val saved = first.saveEvent(newEvent("Dentist"))
            after(1_000)
            val repo = launchApp()
            repo.saveEvent(saved.copy(title = "Doctor"))
            after(60_000)
            assertEquals(listOf(notePath(saved.id, "doctor")), files.disk.paths())
        }
    }

    @Test
    fun a_conflict_copy_cut_off_is_completed_not_duplicated() = runTest {
        with(world()) {
            val first = launchApp()
            val event = first.listEvents().single()
            val outside = noteText("Dentist", body = "\nWritten outside.\n")
            first.saveEvent(event.copy(location = "Here"))
            files.disk.put(old, outside, 1500)
            files.killAt = Step.WRITE
            after(1_000)
            launchApp()
            after(60_000)
            val copy = old.removeSuffix(".md") + " (conflict 2026-12-29).md"
            assertEquals(listOf(copy, old).sorted(), files.disk.paths())
            assertEquals(outside, files.disk.text(copy))
        }
    }

    @Test
    fun a_numbered_note_with_other_content_is_never_touched() = runTest {
        with(world()) {
            val other = old.removeSuffix(".md") + "~1.md"
            val mine = noteText("Dentist", body = "\nSomeone else's.\n")
            files.disk.put(other, mine)
            val repo = launchApp()
            val event = repo.listEvents().first { it.description == null }
            repo.saveEvent(event.copy(location = "Here"))
            after(60_000)
            assertEquals(mine, files.disk.text(other))
        }
    }
}
