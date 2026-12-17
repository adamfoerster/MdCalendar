package com.adamfoerster.mdcalendar.core.data.storage

import com.adamfoerster.mdcalendar.core.data.markdown.IcsImporter
import com.adamfoerster.mdcalendar.core.data.markdown.MarkdownCodec
import com.adamfoerster.mdcalendar.core.domain.CalendarEvent
import com.adamfoerster.mdcalendar.core.domain.CalendarRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Files
import java.nio.file.StandardCopyOption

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

    /**
     * Writes the new note first and only then removes the old file(s) of the same id (the title or the date may have
     * changed, and the file name carries both). A failed write therefore never costs the note that was already there.
     */
    override suspend fun saveEvent(event: CalendarEvent): CalendarEvent = withContext(io) {
        val ev = event.copy(id = event.id.ifBlank { CalendarEvent.newId() })
        if (!ev.isValid()) return@withContext ev
        val dir = folder()
        val old = filesWithId(ev.id)
        val desired = MarkdownCodec.fileNameFor(ev)
        // A note that keeps its name is replaced in place; any other name must be free.
        val fileName = if (old.any { it.name == desired }) desired else uniqueFileName(dir, desired)
        writeReplacing(File(dir, fileName), MarkdownCodec.encode(ev))
        for (file in old) {
            if (file.name != fileName) runCatching { file.delete() }
        }
        ev.copy(id = MarkdownCodec.idFromFile(fileName))
    }

    /** The text goes to a temporary file first and is then moved over [target], so [target] is never half written. */
    private fun writeReplacing(target: File, text: String) {
        val temp = File.createTempFile(TEMP_PREFIX, TEMP_SUFFIX, target.parentFile)
        try {
            temp.writeText(text, Charsets.UTF_8)
            try {
                Files.move(temp.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE)
            } catch (_: AtomicMoveNotSupportedException) {
                Files.move(temp.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING)
            }
        } finally {
            runCatching { temp.delete() } // nothing left after a successful move
        }
    }

    private fun filesWithId(id: String): List<File> = mdFiles().filter { MarkdownCodec.idFromFile(it.name) == id }

    private companion object {
        // Not ending in ".md", so a leftover is never read as a note.
        const val TEMP_PREFIX = ".mdcalendar-"
        const val TEMP_SUFFIX = ".tmp"
    }

    /** [desired] if free; otherwise `name~1.md`, `name~2.md`… (always ending in `.md`). */
    private fun uniqueFileName(dir: File, desired: String): String {
        if (!File(dir, desired).exists()) return desired
        val base = desired.removeSuffix(".md")
        var i = 1
        while (File(dir, "$base~$i.md").exists()) i++
        return "$base~$i.md"
    }

    override suspend fun deleteEvent(event: CalendarEvent): Unit = withContext(io) {
        for (file in filesWithId(event.id)) runCatching { file.delete() }
    }

    override suspend fun importIcs(text: String): Int = withContext(io) {
        IcsImporter.import(text, listEvents()) { saveEvent(it) }
    }

    override suspend fun countMarkdownNotes(treeUri: String): Int? = withContext(io) {
        runCatching {
            val root = File(treeUri)
            if (!root.isDirectory) return@runCatching null
            root.walkTopDown()
                .onEnter { it == root || (!it.name.startsWith(".") && !Files.isSymbolicLink(it.toPath())) }
                .count { it.isFile && it.name.endsWith(".md") }
        }.getOrNull()
    }
}
