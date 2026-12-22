package com.adamfoerster.mdcalendar.core.data.storage

import android.content.Context
import android.content.SharedPreferences
import android.net.Uri
import android.provider.DocumentsContract
import androidx.documentfile.provider.DocumentFile
import com.adamfoerster.mdcalendar.core.data.markdown.IcsImporter
import com.adamfoerster.mdcalendar.core.data.markdown.MarkdownCodec
import com.adamfoerster.mdcalendar.core.data.markdown.VaultLayout
import com.adamfoerster.mdcalendar.core.domain.CalendarEvent
import com.adamfoerster.mdcalendar.core.domain.CalendarRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Implementação Android do repositório:
 * - Usa a árvore SAF escolhida pelo usuário quando definida (com permissão persistida).
 * - Caso contrário, usa uma pasta dentro de [Context.filesDir].
 */
class AndroidCalendarRepository(
    private val context: Context,
    private val io: CoroutineDispatcher = Dispatchers.IO,
) : CalendarRepository {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences("mdcalendar", Context.MODE_PRIVATE)

    private val defaultFolderName = "mdcalendar-events"

    private var treeUri: String?
        get() = prefs.getString("treeUri", null)
        set(value) = prefs.edit().putString("treeUri", value).apply()

    private var folderLabel: String?
        get() = prefs.getString("folderLabel", null)
        set(value) = prefs.edit().putString("folderLabel", value).apply()

    override suspend fun activeFolderLabel(): String? = withContext(io) { folderLabel }

    override suspend fun setFolder(treeUri: String?, label: String?): Unit = withContext(io) {
        this@AndroidCalendarRepository.treeUri = treeUri
        folderLabel = label
        ensureFolderExists()
    }

    private fun eventsFolder(): Pair<DocumentFile, Boolean> {
        val uri = treeUri
        return if (uri != null) {
            val tree = DocumentFile.fromTreeUri(context, Uri.parse(uri))
            if (tree != null && tree.exists()) Pair(tree, true)
            else {
                // permissão/árvore sumiu → cai no padrão
                treeUri = null
                Pair(ensureDefaultFolder(), false)
            }
        } else {
            Pair(ensureDefaultFolder(), false)
        }
    }

    private fun ensureDefaultFolder(): DocumentFile {
        val root = context.filesDir
        val dir = java.io.File(root, defaultFolderName)
        if (!dir.exists()) dir.mkdirs()
        return DocumentFile.fromFile(dir)
    }

    private suspend fun ensureFolderExists() = withContext(io) {
        val uri = treeUri
        if (uri != null) {
            val tree = DocumentFile.fromTreeUri(context, Uri.parse(uri))
            if (tree == null || !tree.exists()) treeUri = null
        } else {
            ensureDefaultFolder()
        }
    }

    /** A note in one of the event folders, with the event id resolved across folders. */
    private class Note(val file: DocumentFile, val name: String, val folder: String, val id: String)

    /**
     * Every note in the month folders and `recurring`, one level deep; the root and other folders are not read. Names are
     * checked before `isDirectory` / `isFile`, which are provider queries.
     */
    private fun notes(root: DocumentFile): List<Note> {
        val files = root.listFiles()
            .flatMap { dir ->
                val folder = dir.name
                if (folder == null || !VaultLayout.isEventFolder(folder) || !dir.isDirectory) {
                    emptyList()
                } else {
                    dir.listFiles().mapNotNull { file ->
                        val name = file.name
                        if (name != null && name.endsWith(".md") && file.isFile) Triple(folder, name, file) else null
                    }
                }
            }
            .sortedWith(compareBy({ it.first }, { it.second }))
        val ids = VaultLayout.resolveIds(files.map { it.first to it.second })
        return files.mapIndexed { i, (folder, name, file) -> Note(file, name, folder, ids[i]) }
    }

    override suspend fun listEvents(): List<CalendarEvent> = withContext(io) {
        notes(eventsFolder().first).mapNotNull { note ->
            runCatching { MarkdownCodec.decode(note.name, readText(note.file))?.copy(id = note.id) }.getOrNull()
        }.sortedBy { it.start }
    }

    /** The existing folder of that name, ignoring case, or a new one. Throws when the provider will not give that name. */
    private fun eventFolder(root: DocumentFile, name: String): DocumentFile {
        root.listFiles().firstOrNull { it.name.equals(name, ignoreCase = true) && it.isDirectory }?.let { return it }
        val created = root.createDirectory(name) ?: throw IllegalStateException("Could not create the folder $name")
        if (created.name != name) {
            runCatching { created.delete() } // the empty folder just made under another name
            throw IllegalStateException("Could not name the folder $name")
        }
        return created
    }

    /**
     * Writes the new note first and only then removes the old file(s) of the same id, so a failed write never costs the
     * note that was already there. SAF cannot rename over an existing name, so a note that keeps its name is written
     * under a free one (`name~1.md`), the old file is deleted, and the new one is renamed back; if that rename is
     * refused the note simply stays as `name~1.md` (the returned id says so), with nothing lost.
     */
    override suspend fun saveEvent(event: CalendarEvent): CalendarEvent = withContext(io) {
        require(event.occurrence == null) { "An occurrence of a series is not a note" }
        var ev = event.copy(id = event.id.ifBlank { CalendarEvent.newId() })
        if (!ev.isValid()) return@withContext ev
        val (root, _) = eventsFolder()
        val notes = notes(root)
        val old = notes.filter { it.id == ev.id }
        // A file name shared with another folder cannot stay this note's identity.
        val shared = old.any { mine ->
            val raw = MarkdownCodec.idFromFile(mine.name)
            notes.any { it.folder != mine.folder && MarkdownCodec.idFromFile(it.name) == raw }
        }
        if (shared) ev = ev.copy(id = CalendarEvent.newId())
        val folder = eventFolder(root, VaultLayout.folderFor(ev))
        val folderName = folder.name
        val desired = MarkdownCodec.fileNameFor(ev)
        val keepsName = old.any { it.folder == folderName && it.name == desired }
        val tempName = uniqueFileName(folder, desired) // the old file still holds [desired], so this is a free name
        // Some providers append the extension of the MIME type to the name (".md.md"), others don't:
        // create without it and rename if the final name is not the one we want.
        val newFile = folder.createFile("text/markdown", tempName.removeSuffix(".md"))
            ?: throw IllegalStateException("Could not create the file $tempName")
        try {
            val created = if (newFile.name == tempName || newFile.renameTo(tempName)) newFile
            else throw IllegalStateException("Could not name the file $tempName")
            writeText(created, MarkdownCodec.encode(ev))
        } catch (e: Exception) {
            // Nothing was written: remove the empty document, the old note is untouched.
            runCatching { newFile.delete() }
            throw e
        }
        // The new content is on disk: now the old versions can go.
        val allOldDeleted = old.map { note -> runCatching { note.file.delete() }.getOrDefault(false) }.all { it }
        var fileName = tempName
        if (keepsName && tempName != desired && allOldDeleted && newFile.renameTo(desired)) fileName = desired
        ev.copy(id = MarkdownCodec.idFromFile(fileName))
    }

    private fun readText(file: DocumentFile): String =
        context.contentResolver.openInputStream(file.uri)?.use { it.readBytes().toString(Charsets.UTF_8) }.orEmpty()

    private fun writeText(file: DocumentFile, text: String) {
        context.contentResolver.openOutputStream(file.uri, "wt")?.use { it.write(text.toByteArray(Charsets.UTF_8)) }
            ?: throw IllegalStateException("Não foi possível escrever em ${file.name}")
    }

    /** [desired] se estiver livre; senão `nome~1.md`, `nome~2.md`… (sempre terminando em `.md`). */
    private fun uniqueFileName(folder: DocumentFile, desired: String): String {
        if (folder.findFile(desired) == null) return desired
        val base = desired.removeSuffix(".md")
        var i = 1
        while (folder.findFile("$base~$i.md") != null) i++
        return "$base~$i.md"
    }

    override suspend fun deleteEvent(event: CalendarEvent): Unit = withContext(io) {
        for (note in notes(eventsFolder().first).filter { it.id == event.id }) runCatching { note.file.delete() }
    }

    override suspend fun importIcs(text: String): Int = withContext(io) {
        IcsImporter.import(text, listEvents()) { saveEvent(it) }
    }

    /** Recursive count through the SAF tree with direct `ContentResolver` queries (much faster than `DocumentFile.listFiles`). */
    override suspend fun countMarkdownNotes(treeUri: String): Int? = withContext(io) {
        runCatching {
            val tree = Uri.parse(treeUri)
            val rootId = DocumentsContract.getTreeDocumentId(tree)
            var count = 0
            val pending = ArrayDeque<String>().apply { add(rootId) }
            var rootListed = false
            while (pending.isNotEmpty()) {
                val parentId = pending.removeFirst()
                val children = DocumentsContract.buildChildDocumentsUriUsingTree(tree, parentId)
                val listed = runCatching {
                    context.contentResolver.query(
                        children,
                        arrayOf(
                            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                            DocumentsContract.Document.COLUMN_MIME_TYPE,
                        ),
                        null, null, null,
                    )?.use { cursor ->
                        while (cursor.moveToNext()) {
                            val id = cursor.getString(0)
                            val name = cursor.getString(1).orEmpty()
                            val mime = cursor.getString(2).orEmpty()
                            if (mime == DocumentsContract.Document.MIME_TYPE_DIR) {
                                if (!name.startsWith(".")) pending.add(id)
                            } else if (name.endsWith(".md")) {
                                count++
                            }
                        }
                        true
                    } ?: false
                }.getOrDefault(false)
                if (parentId == rootId) rootListed = listed
            }
            if (rootListed) count else null
        }.getOrNull()
    }
}
