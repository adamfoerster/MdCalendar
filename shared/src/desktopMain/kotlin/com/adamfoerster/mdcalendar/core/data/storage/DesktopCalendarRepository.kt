package com.adamfoerster.mdcalendar.core.data.storage

import com.adamfoerster.mdcalendar.core.data.markdown.IcsImporter
import com.adamfoerster.mdcalendar.core.data.markdown.MarkdownCodec
import com.adamfoerster.mdcalendar.core.domain.CalendarEvent
import com.adamfoerster.mdcalendar.core.domain.CalendarRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Desktop repository over plain files: the folder the user chose (its absolute path is the "uri"),
 * or [defaultDir] when none is set or the chosen one no longer exists.
 */
class DesktopCalendarRepository(
    private val settings: DesktopSettingsStore,
    private val defaultDir: File,
    private val io: CoroutineDispatcher = Dispatchers.IO,
) : CalendarRepository {

    override suspend fun activeFolderLabel(): String? = withContext(io) { settings.folderLabel }

    override suspend fun setFolder(treeUri: String?, label: String?): Unit = withContext(io) {
        settings.folderPath = treeUri
        settings.folderLabel = label
        folder()
    }

    private fun folder(): File {
        val chosen = settings.folderPath?.let(::File)
        if (chosen != null && chosen.isDirectory) return chosen
        if (chosen != null) {
            // The chosen folder is gone: fall back to the default one, like the Android repository does.
            settings.folderPath = null
            settings.folderLabel = null
        }
        return defaultDir.also { it.mkdirs() }
    }

    private fun mdFiles(): List<File> =
        folder().listFiles().orEmpty().filter { it.isFile && it.name.endsWith(".md") }

    override suspend fun listEvents(): List<CalendarEvent> = withContext(io) {
        mdFiles().mapNotNull { file ->
            runCatching { MarkdownCodec.decode(file.name, file.readText(Charsets.UTF_8)) }.getOrNull()
        }.sortedBy { it.start }
    }

    override suspend fun saveEvent(event: CalendarEvent): CalendarEvent = withContext(io) {
        val ev = event.copy(id = event.id.ifBlank { CalendarEvent.newId() })
        if (!ev.isValid()) return@withContext ev
        deleteById(ev.id) // the title or the date may have changed, and the file name carries both
        val dir = folder()
        val fileName = uniqueFileName(dir, MarkdownCodec.fileNameFor(ev))
        File(dir, fileName).writeText(MarkdownCodec.encode(ev), Charsets.UTF_8)
        ev.copy(id = MarkdownCodec.idFromFile(fileName))
    }

    private fun deleteById(id: String) {
        for (file in mdFiles()) {
            if (MarkdownCodec.idFromFile(file.name) == id) runCatching { file.delete() }
        }
    }

    /** [desired] if free; otherwise `name~1.md`, `name~2.md`… (always ending in `.md`). */
    private fun uniqueFileName(dir: File, desired: String): String {
        if (!File(dir, desired).exists()) return desired
        val base = desired.removeSuffix(".md")
        var i = 1
        while (File(dir, "$base~$i.md").exists()) i++
        return "$base~$i.md"
    }

    override suspend fun deleteEvent(event: CalendarEvent): Unit = withContext(io) { deleteById(event.id) }

    override suspend fun importIcs(text: String): Int = withContext(io) {
        IcsImporter.import(text, listEvents()) { saveEvent(it) }
    }

    override suspend fun countMarkdownNotes(treeUri: String): Int? = withContext(io) {
        runCatching {
            val root = File(treeUri)
            if (!root.isDirectory) return@runCatching null
            root.walkTopDown()
                .onEnter { it == root || (!it.name.startsWith(".") && !java.nio.file.Files.isSymbolicLink(it.toPath())) }
                .count { it.isFile && it.name.endsWith(".md") }
        }.getOrNull()
    }
}
