package com.adamfoerster.mdcalendar.core.data.storage

import com.adamfoerster.mdcalendar.core.domain.CalendarEvent
import com.adamfoerster.mdcalendar.core.domain.Today
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import java.nio.file.Files
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.hours

/** The cache and the outbox over real files (AC1, AC2, AC8). */
class DesktopStoresTest {
    private val root = Files.createTempDirectory("mdcal-stores").toFile()
    private val defaultDir = root.resolve("default")
    private val settings = DesktopSettingsStore(root.resolve("settings.properties"))
    private val scope = CoroutineScope(Job() + Dispatchers.Unconfined)

    @AfterTest
    fun tearDown() {
        scope.cancel()
        root.deleteRecursively()
    }

    private fun note(title: String) = "---\nstart: 2026-12-20T09:00\nend: 2026-12-20T10:00\n---\n# $title\n"

    private val event = CalendarEvent("", "Queued", LocalDateTime(2026, 12, 20, 9, 0), LocalDateTime(2026, 12, 20, 10, 0))

    @Test
    fun the_cache_is_a_file_that_another_instance_reads() = runTest {
        defaultDir.resolve("202612").apply { mkdirs() }.resolve("a__ev-1.md").writeText(note("A"))
        val cacheFile = root.resolve("vault-cache.json")
        val first = DesktopCalendarRepository(settings, defaultDir)
        assertNull(first.cachedEvents())
        first.listEvents()
        assertEquals(true, cacheFile.isFile)
        assertEquals(listOf("A"), DesktopCalendarRepository(settings, defaultDir).cachedEvents()?.map { it.title })
    }

    @Test
    fun a_queued_edit_survives_in_the_outbox_folder_and_is_written_by_the_next_instance() = runTest {
        val slow = MarkdownCalendarRepository(
            DesktopVaultFiles(settings, defaultDir),
            FileCacheStore(root.resolve("vault-cache.json")),
            VaultOutbox(FileOutboxStore(root.resolve("outbox"))),
            Today { LocalDate(2026, 12, 29) },
            scope,
            1.hours,
        )
        val saved = slow.saveEvent(event)
        scope.cancel()
        assertEquals(1, root.resolve("outbox").listFiles().orEmpty().count { it.name.endsWith(".json") })
        assertEquals(emptyList(), defaultDir.walkTopDown().filter { it.name.endsWith(".md") }.toList())

        val next = DesktopCalendarRepository(settings, defaultDir)
        assertEquals(listOf(saved.id), next.listEvents().map { it.id })
        next.flush()
        assertEquals(1, defaultDir.walkTopDown().filter { it.name.endsWith(".md") }.count())
        assertEquals(emptyList(), root.resolve("outbox").listFiles().orEmpty().toList())
    }

    @Test
    fun an_outside_edit_that_only_moves_the_modified_time_back_is_seen() = runTest {
        val file = defaultDir.resolve("202612").apply { mkdirs() }.resolve("a__ev-1.md")
        file.writeText(note("A"))
        val repo = DesktopCalendarRepository(settings, defaultDir)
        repo.listEvents()
        val before = file.lastModified()
        file.writeText(note("B")) // same size
        file.setLastModified(before - 60_000)
        assertEquals(listOf("B"), repo.listEvents().map { it.title })
    }
}
