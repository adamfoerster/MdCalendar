package com.adamfoerster.mdcalendar.core.data.storage

import com.adamfoerster.mdcalendar.core.domain.CalendarEvent
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDateTime
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class DesktopCalendarRepositoryTest {
    private val root = Files.createTempDirectory("mdcal").toFile()
    private val defaultDir = root.resolve("default")
    private val settings = DesktopSettingsStore(root.resolve("settings.properties"))
    private val repo = DesktopCalendarRepository(settings, defaultDir)

    private fun event(title: String = "Dentist") = CalendarEvent(
        id = "", title = title,
        start = LocalDateTime(2026, 12, 20, 9, 30), end = LocalDateTime(2026, 12, 20, 10, 30),
        location = "Clinic",
    )

    @Test
    fun `saving writes one md file in the default folder and lists it back`() = runTest {
        val saved = repo.saveEvent(event())
        val files = defaultDir.listFiles().orEmpty().map { it.name }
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
        assertEquals(1, defaultDir.listFiles().orEmpty().size)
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
        assertEquals(1, chosen.listFiles().orEmpty().size)
        assertTrue(defaultDir.listFiles().orEmpty().isEmpty())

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
        assertEquals(1, defaultDir.listFiles().orEmpty().size)
    }

    @Test
    fun `a file that is not a decodable note is skipped`() = runTest {
        defaultDir.mkdirs()
        defaultDir.resolve("notes.md").writeText("just text")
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
        val file = defaultDir.listFiles().orEmpty().single()
        assertEquals(com.adamfoerster.mdcalendar.core.data.markdown.MarkdownCodec.encode(saved), file.readText())
        assertEquals(saved, repo.listEvents().single())
        assertTrue(file.readText().contains("category: family\n"))
    }

    @Test
    fun `editing a legacy note rewrites it in format 2 in one file`() = runTest {
        defaultDir.mkdirs()
        defaultDir.resolve("2026-12-20_velho__ev-old.md")
            .writeText("# Velho\n\n- Início: 2026-12-20 09:30\n- Fim: 2026-12-20 10:30\n- Local: Casa\n\nTexto.\n\n")
        val listed = repo.listEvents().single()
        assertEquals("Velho", listed.title)
        repo.saveEvent(listed.copy(title = "Novo"))
        val files = defaultDir.listFiles().orEmpty()
        assertEquals(1, files.size)
        assertTrue(files.single().readText().startsWith("---\nstart: "))
        val again = repo.listEvents().single()
        assertEquals("ev-old", again.id)
        assertEquals("Novo", again.title)
        assertEquals("Casa", again.location)
    }

    @Test
    fun `editing a format 2 note keeps its unknown keys`() = runTest {
        defaultDir.mkdirs()
        defaultDir.resolve("2026-12-20_nota__ev-keep.md")
            .writeText("---\nstart: 2026-12-20T09:30\nend: 2026-12-20T10:30\ntags: [igreja]\n---\n# Nota\n")
        val listed = repo.listEvents().single()
        repo.saveEvent(listed.copy(title = "Nota 2"))
        val files = defaultDir.listFiles().orEmpty()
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
}
