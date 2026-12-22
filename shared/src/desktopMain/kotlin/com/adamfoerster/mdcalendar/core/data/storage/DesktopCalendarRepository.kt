package com.adamfoerster.mdcalendar.core.data.storage

import com.adamfoerster.mdcalendar.core.data.markdown.IcsImporter
import com.adamfoerster.mdcalendar.core.data.markdown.MarkdownCodec
import com.adamfoerster.mdcalendar.core.data.markdown.VaultLayout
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

    /** A note in one of the event folders, with the event id resolved across folders. */
    private class Note(val file: File, val folder: String, val id: String)

    /** Every note in the month folders and `recurring`, one level deep; the root and other folders are not read. */
    private fun notes(): List<Note> {
        val files = folder().listFiles().orEmpty()
            .filter { VaultLayout.isEventFolder(it.name) && it.isDirectory }
            .flatMap { dir ->
                dir.listFiles().orEmpty().filter { it.name.endsWith(".md") && it.isFile }.map { dir.name to it }
            }
            .sortedWith(compareBy({ it.first }, { it.second.name }))
        val ids = VaultLayout.resolveIds(files.map { it.first to it.second.name })
        return files.mapIndexed { i, (folder, file) -> Note(file, folder, ids[i]) }
    }

    override suspend fun listEvents(): List<CalendarEvent> = withContext(io) {
        notes().mapNotNull { note ->
            runCatching { MarkdownCodec.decode(note.file.name, note.file.readText(Charsets.UTF_8))?.copy(id = note.id) }.getOrNull()
        }.sortedBy { it.start }
    }

    /** The existing folder of that name, ignoring case (on macOS `Recurring` and `recurring` are one), or a new one. */
    private fun eventFolder(name: String): File {
        val root = folder()
        val dir = root.listFiles().orEmpty().firstOrNull { it.name.equals(name, ignoreCase = true) && it.isDirectory }
            ?: File(root, name).also { it.mkdirs() }
        check(dir.isDirectory) { "Could not create the folder $name" }
        return dir
    }

    /**
     * Writes the new note first and only then removes the old file(s) of the same id (the title, the date or the folder may
     * have changed). A failed write therefore never costs the note that was already there.
     */
    override suspend fun saveEvent(event: CalendarEvent): CalendarEvent = withContext(io) {
        require(event.occurrence == null) { "An occurrence of a series is not a note" }
        var ev = event.copy(id = event.id.ifBlank { CalendarEvent.newId() })
        if (!ev.isValid()) return@withContext ev
        val notes = notes()
        val old = notes.filter { it.id == ev.id }
        // A file name shared with another folder cannot stay this note's identity.
        val shared = old.any { mine ->
            val raw = MarkdownCodec.idFromFile(mine.file.name)
            notes.any { it.folder != mine.folder && MarkdownCodec.idFromFile(it.file.name) == raw }
        }
        if (shared) ev = ev.copy(id = CalendarEvent.newId())
        val dir = eventFolder(VaultLayout.folderFor(ev))
        val desired = MarkdownCodec.fileNameFor(ev)
        // A note that keeps its folder and name is replaced in place; any other name must be free.
        val keeps = old.any { it.folder == dir.name && it.file.name == desired }
        val target = File(dir, if (keeps) desired else uniqueFileName(dir, desired))
        writeReplacing(target, MarkdownCodec.encode(ev))
        for (note in old) {
            if (note.folder != dir.name || note.file.name != target.name) runCatching { note.file.delete() }
        }
        ev.copy(id = MarkdownCodec.idFromFile(target.name))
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
        for (note in notes().filter { it.id == event.id }) runCatching { note.file.delete() }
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
