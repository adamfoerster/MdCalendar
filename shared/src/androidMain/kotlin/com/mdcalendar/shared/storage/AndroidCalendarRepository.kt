package com.mdcalendar.shared.storage

import android.content.Context
import android.content.SharedPreferences
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import com.mdcalendar.shared.CalendarRepository
import com.mdcalendar.shared.IcsImportResult
import com.mdcalendar.shared.io.IcsParser
import com.mdcalendar.shared.io.MarkdownCodec
import com.mdcalendar.shared.model.CalendarEvent
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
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
            if (file.name?.endsWith("__${ev.id}.md") == true) {
                runCatching { file.delete() }
            }
        }
        val (folder, _) = eventsFolder()
        val fileName = uniqueFileName(folder, MarkdownCodec.fileNameFor(ev))
        val newFile = folder.createFile("text/markdown", fileName)
            ?: throw IllegalStateException("Não foi possível criar o arquivo $fileName")
        writeText(newFile, MarkdownCodec.encode(ev))
        ev.copy(id = idFromFileName(fileName))
    }

    private fun readText(file: DocumentFile): String =
        context.contentResolver.openInputStream(file.uri)?.use { it.readBytes().toString(Charsets.UTF_8) }.orEmpty()

    private fun writeText(file: DocumentFile, text: String) {
        context.contentResolver.openOutputStream(file.uri, "wt")?.use { it.write(text.toByteArray(Charsets.UTF_8)) }
            ?: throw IllegalStateException("Não foi possível escrever em ${file.name}")
    }

    private fun uniqueFileName(folder: DocumentFile, desired: String): String {
        if (folder.findFile(desired) == null) return desired
        var i = 1
        while (folder.findFile("${desired}~$i") != null) i++
        return "$desired~$i"
    }

    private fun idFromFileName(fileName: String): String =
        fileName.substringAfterLast("__").removeSuffix(".md")

    override suspend fun deleteEvent(event: CalendarEvent): Unit = withContext(io) {
        for (file in mdFiles()) {
            if (file.name?.endsWith("__${event.id}.md") == true) {
                runCatching { file.delete() }
            }
        }
    }

    override suspend fun importIcs(text: String): Int = withContext(io) {
        val result = IcsParser.parse(text)
        val existing = listEvents().map { it.title to it.start }.toSet()
        var imported = 0
        var skipped = 0
        for (raw in result.events) {
            val key = raw.title to raw.start
            if (key in existing) { skipped++; continue }
            val ev = CalendarEvent(
                id = "",
                title = raw.title,
                start = raw.start,
                end = raw.end,
                location = raw.location,
                description = raw.description,
                allDay = raw.allDay,
            )
            if (!ev.isValid()) { skipped++; continue }
            runCatching { saveEvent(ev) }.onSuccess { imported++ }
                .onFailure { skipped++ }
            delay(1) // evita colisões de id gerado no mesmo milissegundo
        }
        imported
    }
}

/** Helpers de Uri/permissão usados pelo app. */
object SafHelpers {
    fun takePersistablePermission(context: Context, uri: android.net.Uri): Boolean {
        return runCatching {
            val flags = android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION or
                android.content.Intent.FLAG_GRANT_WRITE_URI_PERMISSION or
                android.content.Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION
            context.contentResolver.takePersistableUriPermission(uri, flags)
            true
        }.getOrDefault(false)
    }

    fun treeLabel(context: Context, uri: android.net.Uri): String =
        runCatching {
            val doc = DocumentFile.fromTreeUri(context, uri)
            doc?.name ?: "pasta selecionada"
        }.getOrDefault("pasta selecionada")
}