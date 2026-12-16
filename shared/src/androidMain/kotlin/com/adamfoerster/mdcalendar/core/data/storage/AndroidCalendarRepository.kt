package com.adamfoerster.mdcalendar.core.data.storage

import android.content.Context
import android.content.SharedPreferences
import android.net.Uri
import android.provider.DocumentsContract
import androidx.documentfile.provider.DocumentFile
import com.adamfoerster.mdcalendar.core.data.markdown.IcsImporter
import com.adamfoerster.mdcalendar.core.data.markdown.MarkdownCodec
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

    private fun mdFiles(): List<DocumentFile> {
        val (folder, _) = eventsFolder()
        return folder.listFiles()
            .orEmpty()
            .filter { it.isFile && it.name?.endsWith(".md") == true }
    }

    override suspend fun listEvents(): List<CalendarEvent> = withContext(io) {
        mdFiles().mapNotNull { file ->
            runCatching {
                val content = readText(file)
                MarkdownCodec.decode(file.name ?: return@runCatching null, content)
            }.getOrNull()
        }.sortedBy { it.start }
    }

    override suspend fun saveEvent(event: CalendarEvent): CalendarEvent = withContext(io) {
        val ev = event.copy(id = event.id.ifBlank { CalendarEvent.newId() })
        if (!ev.isValid()) return@withContext ev
        // remove versão antiga do mesmo id (título/hora podem ter mudado)
        for (file in mdFiles()) {
            if (file.name?.let { MarkdownCodec.idFromFile(it) } == ev.id) {
                runCatching { file.delete() }
            }
        }
        val (folder, _) = eventsFolder()
        val fileName = uniqueFileName(folder, MarkdownCodec.fileNameFor(ev))
        // Some providers append the extension of the MIME type to the name (".md.md"), others don't:
        // create without it and rename if the final name is not the one we want.
        val newFile = folder.createFile("text/markdown", fileName.removeSuffix(".md"))
            ?: throw IllegalStateException("Não foi possível criar o arquivo $fileName")
        val created = if (newFile.name == fileName || newFile.renameTo(fileName)) newFile
        else throw IllegalStateException("Não foi possível nomear o arquivo $fileName")
        writeText(created, MarkdownCodec.encode(ev))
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
        for (file in mdFiles()) {
            if (file.name?.let { MarkdownCodec.idFromFile(it) } == event.id) {
                runCatching { file.delete() }
            }
        }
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
