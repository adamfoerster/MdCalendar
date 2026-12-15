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
}
