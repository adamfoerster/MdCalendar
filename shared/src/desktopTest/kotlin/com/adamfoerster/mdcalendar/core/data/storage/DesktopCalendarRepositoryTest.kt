package com.adamfoerster.mdcalendar.core.data.storage

import com.adamfoerster.mdcalendar.core.data.markdown.MarkdownCodec
import com.adamfoerster.mdcalendar.core.domain.CalendarEvent
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDateTime
import java.io.File
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class DesktopCalendarRepositoryTest {
    private val root = Files.createTempDirectory("mdcal").toFile()
    private val defaultDir = root.resolve("default")
    private val settings = DesktopSettingsStore(root.resolve("settings.properties"))
    private val repo = DesktopCalendarRepository(settings, defaultDir)

    private val monthDir = defaultDir.resolve("202612")

    private fun File.notes(): List<File> = walkTopDown().filter { it.isFile && it.name.endsWith(".md") }.toList()

    private fun File.paths(): List<String> = notes().map { it.relativeTo(this).invariantSeparatorsPath }.sorted()

    private fun File.write(path: String, text: String) = resolve(path).apply { parentFile.mkdirs(); writeText(text) }

    private fun note(start: String, title: String) = "---\nstart: ${start}T09:00\nend: ${start}T10:00\n---\n# $title\n"

    private fun event(title: String = "Dentist") = CalendarEvent(
        id = "", title = title,
        start = LocalDateTime(2026, 12, 20, 9, 30), end = LocalDateTime(2026, 12, 20, 10, 30),
        location = "Clinic",
    )

    @Test
    fun `saving writes one md file in the default folder and lists it back`() = runTest {
        val saved = repo.saveEvent(event())
        val files = monthDir.listFiles().orEmpty().map { it.name }
        assertEquals(1, files.size)
        assertTrue(files.single().endsWith(".md") && !files.single().endsWith(".md.md"))
        val listed = repo.listEvents().single()
        assertEquals(saved.id, listed.id)
        assertEquals("Dentist", listed.title)
        assertEquals("Clinic", listed.location)
    }

    @Test
    fun `saving an existing id replaces its file instead of duplicating`() = runTest {
        val saved = repo.saveEvent(event())
        repo.saveEvent(saved.copy(title = "Orthodontist"))
        val listed = repo.listEvents()
        assertEquals(1, listed.size)
        assertEquals("Orthodontist", listed.single().title)
        assertEquals(1, defaultDir.notes().size)
    }

    @Test
    fun `deleting removes the file`() = runTest {
        val saved = repo.saveEvent(event())
        repo.deleteEvent(saved)
        assertTrue(repo.listEvents().isEmpty())
    }

    @Test
    fun `a chosen folder is used and remembered, then null goes back to the default`() = runTest {
        val chosen = root.resolve("vault").apply { mkdirs() }
        repo.setFolder(chosen.absolutePath, "vault")
        assertEquals("vault", repo.activeFolderLabel())
        repo.saveEvent(event())
        assertEquals(1, chosen.resolve("202612").notes().size)
        assertTrue(defaultDir.notes().isEmpty())

        val again = DesktopCalendarRepository(settings, defaultDir)
        assertEquals(1, again.listEvents().size)

        repo.setFolder(null, null)
        assertNull(repo.activeFolderLabel())
        assertTrue(repo.listEvents().isEmpty())
    }

    @Test
    fun `a chosen folder that vanished falls back to the default folder`() = runTest {
        repo.setFolder(root.resolve("gone").absolutePath, "gone")
        repo.saveEvent(event())
        assertEquals(1, monthDir.notes().size)
    }

    @Test
    fun `a file that is not a decodable note is skipped`() = runTest {
        defaultDir.write("202612/notes.md", "just text")
        repo.saveEvent(event())
        assertEquals(1, repo.listEvents().size)
    }

    @Test
    fun `settings survive a new store on the same file`() {
        settings.onboardingDone = true
        settings.languageTag = "pt"
        val again = DesktopSettingsStore(root.resolve("settings.properties"))
        assertTrue(again.onboardingDone)
        assertEquals("pt", again.languageTag)
        assertNull(again.lastSeenVersion)
    }

    @Test
    fun `a saved file holds exactly the encoded event`() = runTest {
        val saved = repo.saveEvent(event().copy(category = com.adamfoerster.mdcalendar.core.domain.EventCategory.FAMILY))
        val file = monthDir.notes().single()
        assertEquals(com.adamfoerster.mdcalendar.core.data.markdown.MarkdownCodec.encode(saved), file.readText())
        assertEquals(saved, repo.listEvents().single())
        assertTrue(file.readText().contains("category: family\n"))
    }

    @Test
    fun `editing a legacy note rewrites it in format 2 in one file`() = runTest {
        monthDir.mkdirs()
        monthDir.resolve("2026-12-20_velho__ev-old.md")
            .writeText("# Velho\n\n- Início: 2026-12-20 09:30\n- Fim: 2026-12-20 10:30\n- Local: Casa\n\nTexto.\n\n")
        val listed = repo.listEvents().single()
        assertEquals("Velho", listed.title)
        repo.saveEvent(listed.copy(title = "Novo"))
        val files = defaultDir.notes()
        assertEquals(1, files.size)
        assertTrue(files.single().readText().startsWith("---\nstart: "))
        val again = repo.listEvents().single()
        assertEquals("ev-old", again.id)
        assertEquals("Novo", again.title)
        assertEquals("Casa", again.location)
    }

    @Test
    fun `editing a format 2 note keeps its unknown keys`() = runTest {
        monthDir.mkdirs()
        monthDir.resolve("2026-12-20_nota__ev-keep.md")
            .writeText("---\nstart: 2026-12-20T09:30\nend: 2026-12-20T10:30\ntags: [igreja]\n---\n# Nota\n")
        val listed = repo.listEvents().single()
        repo.saveEvent(listed.copy(title = "Nota 2"))
        val files = defaultDir.notes()
        assertEquals(1, files.size)
        assertTrue(files.single().readText().contains("tags: [igreja]\n"))
        assertEquals("Nota 2", repo.listEvents().single().title)
    }

    @Test
    fun `counting notes walks subfolders, skips dot folders and non markdown files`() = runTest {
        val dir = root.resolve("counted").apply { mkdirs() }
        dir.resolve("a.md").writeText("a")
        dir.resolve("notes/deep").mkdirs()
        dir.resolve("notes/b.md").writeText("b")
        dir.resolve("notes/deep/c.md").writeText("c")
        dir.resolve(".obsidian").mkdirs()
        dir.resolve(".obsidian/d.md").writeText("d")
        dir.resolve("x.txt").writeText("x")
        assertEquals(3, repo.countMarkdownNotes(dir.absolutePath))
    }

    @Test
    fun `counting notes in an empty folder gives zero and in a missing one gives null`() = runTest {
        val empty = root.resolve("empty").apply { mkdirs() }
        assertEquals(0, repo.countMarkdownNotes(empty.absolutePath))
        assertNull(repo.countMarkdownNotes(root.resolve("nope").absolutePath))
    }

    @Test
    fun `counting notes neither changes the active folder nor writes anything`() = runTest {
        val dir = root.resolve("readonly").apply { mkdirs() }
        dir.resolve("a.md").writeText("a")
        repo.setFolder(root.resolve("vault2").apply { mkdirs() }.absolutePath, "vault2")
        val before = dir.walkTopDown().map { it.name }.sorted().toList()
        repo.countMarkdownNotes(dir.absolutePath)
        assertEquals("vault2", repo.activeFolderLabel())
        assertEquals(before, dir.walkTopDown().map { it.name }.sorted().toList())
    }

    // ---- Write before delete (1.5.0): a failed write must never cost the old note ----

    /**
     * A write that cannot succeed on any file system: the new file name (date + 40 char slug + "__" + id + ".md") is longer
     * than the 255 character limit of one path component, while the old name (title "a") fits.
     */
    private fun longIdPair(): Pair<String, String> {
        val id = "x".repeat(233)
        val oldName = "2026-12-20_a__$id.md" // 250 characters
        assertEquals(250, oldName.length)
        return id to oldName
    }

    @Test
    fun a_save_whose_write_fails_leaves_the_old_note_untouched() = runTest {
        val (id, oldName) = longIdPair()
        monthDir.mkdirs()
        val oldText = "---\nstart: 2026-12-20T09:30\nend: 2026-12-20T10:30\ntags: [keep]\n---\n# a\n\nOld text.\n"
        monthDir.resolve(oldName).writeText(oldText)
        val old = repo.listEvents().single()
        assertEquals(id, old.id)

        val failure = runCatching { repo.saveEvent(old.copy(title = "b".repeat(40))) }.exceptionOrNull()

        // Whether the repository throws or swallows, the old note is still there, byte for byte, and it is the only file.
        assertEquals(listOf("202612/$oldName"), defaultDir.paths(), "failure was: $failure")
        assertEquals(oldText, monthDir.resolve(oldName).readText())
        // The refused write stays queued, so the app shows the waiting title (1.9.0).
        assertEquals("b".repeat(40), repo.listEvents().single().title)
    }

    @Test
    fun renaming_an_event_leaves_exactly_the_new_file_and_no_leftovers() = runTest {
        val saved = repo.saveEvent(event("Dentist"))
        val renamed = repo.saveEvent(saved.copy(title = "Orthodontist"))
        val names = defaultDir.notes().map { it.name }
        assertEquals(1, names.size, "$names")
        assertTrue(names.single().contains("orthodontist") && names.single().endsWith(".md"), names.single())
        assertEquals(names.single(), MarkdownCodec.fileNameFor(renamed))
        assertEquals("Orthodontist", repo.listEvents().single().title)
    }

    @Test
    fun saving_again_with_the_same_title_replaces_the_file_in_place_and_leaves_no_temporary_file() = runTest {
        val saved = repo.saveEvent(event("Dentist"))
        val again = repo.saveEvent(saved.copy(location = "Other clinic"))
        val files = defaultDir.notes()
        assertEquals(1, files.size, files.joinToString { it.name })
        assertTrue(files.single().name.endsWith(".md") && !files.single().name.endsWith(".md.md"), files.single().name)
        assertEquals("Other clinic", repo.listEvents().single().location)
        assertEquals(1, repo.listEvents().size)
        assertEquals(again.id, repo.listEvents().single().id)
    }

    // ---- Month folders (1.8.0), AC1-5 ----

    @Test
    fun a_new_event_is_written_in_its_start_month_folder_and_nothing_in_the_root() = runTest {
        repo.saveEvent(event())
        repo.saveEvent(
            CalendarEvent(
                id = "", title = "New year trip",
                start = LocalDateTime(2026, 12, 30, 9, 0), end = LocalDateTime(2027, 1, 2, 18, 0),
            ),
        )
        assertEquals(listOf("202612"), defaultDir.listFiles().orEmpty().map { it.name })
        assertEquals(2, monthDir.listFiles().orEmpty().count { it.isFile })
    }

    @Test
    fun moving_the_start_to_january_leaves_one_file_in_the_new_folder_with_the_same_id() = runTest {
        val saved = repo.saveEvent(event())
        val moved = repo.saveEvent(
            saved.copy(start = LocalDateTime(2027, 1, 5, 9, 30), end = LocalDateTime(2027, 1, 5, 10, 30)),
        )
        assertEquals(saved.id, moved.id)
        assertEquals(listOf("202701/" + MarkdownCodec.fileNameFor(moved)), defaultDir.paths())
        assertEquals(saved.id, repo.listEvents().single().id)
    }

    @Test
    fun only_notes_in_month_folders_and_recurring_are_listed() = runTest {
        for ((path, title) in listOf(
            "root.md" to "root", "notes/a.md" to "notes", "202613/b.md" to "month13", ".obsidian/c.md" to "hidden",
            "202612/deep/d.md" to "deep", "202612/in.md" to "in", "recurring/r.md" to "rec", "202601/misfiled.md" to "misfiled",
        )) {
            defaultDir.write(path, note("2026-12-20", title))
        }
        assertEquals(listOf("in", "misfiled", "rec"), repo.listEvents().map { it.title }.sorted())
    }

    @Test
    fun a_misfiled_note_moves_to_its_month_when_saved() = runTest {
        defaultDir.write("202601/misfiled__ev-m.md", note("2026-12-20", "misfiled"))
        val saved = repo.saveEvent(repo.listEvents().single())
        assertEquals(listOf("202612/" + MarkdownCodec.fileNameFor(saved)), defaultDir.paths())
    }

    private fun twoRents(): Pair<File, File> =
        defaultDir.write("202601/Rent.md", note("2026-01-05", "Rent")) to
            defaultDir.write("202602/Rent.md", note("2026-02-05", "Rent"))

    @Test
    fun the_same_file_name_in_two_folders_gets_distinct_ids() = runTest {
        twoRents()
        assertEquals(listOf("Rent", "202602-Rent"), repo.listEvents().map { it.id })
    }

    @Test
    fun saving_one_of_two_same_named_notes_leaves_the_other_byte_for_byte() = runTest {
        val (_, february) = twoRents()
        val before = february.readBytes()
        val january = repo.listEvents().first()
        val saved = repo.saveEvent(
            january.copy(start = LocalDateTime(2026, 3, 5, 9, 0), end = LocalDateTime(2026, 3, 5, 10, 0)),
        )
        assertContentEquals(before, february.readBytes())
        assertEquals(2, defaultDir.notes().size, "${defaultDir.paths()}")
        assertEquals(LocalDateTime(2026, 3, 5, 9, 0), repo.listEvents().single { it.id == saved.id }.start)
    }

    @Test
    fun deleting_one_of_two_same_named_notes_leaves_the_other_byte_for_byte() = runTest {
        val (january, february) = twoRents()
        val before = january.readBytes()
        repo.deleteEvent(repo.listEvents().single { it.start.date.monthNumber == 2 })
        assertFalse(february.exists())
        assertContentEquals(before, january.readBytes())
    }

    @Test
    fun a_failed_write_while_moving_month_leaves_the_old_note() = runTest {
        val (id, oldName) = longIdPair()
        val old = note("2026-12-20", "a")
        defaultDir.write("202612/$oldName", old)
        val listed = repo.listEvents().single { it.id == id }
        runCatching {
            repo.saveEvent(
                listed.copy(
                    title = "b".repeat(40),
                    start = LocalDateTime(2027, 1, 5, 9, 0), end = LocalDateTime(2027, 1, 5, 10, 0),
                ),
            )
        }
        assertEquals(listOf("202612/$oldName"), defaultDir.paths())
        assertEquals(old, monthDir.resolve(oldName).readText())
    }
}
