package com.adamfoerster.mdcalendar.core.data.storage

import android.content.Context
import android.content.SharedPreferences
import android.net.Uri
import android.os.SystemClock
import android.provider.DocumentsContract
import android.provider.DocumentsContract.Document
import com.adamfoerster.mdcalendar.core.data.markdown.VaultLayout
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.ConcurrentHashMap

/**
 * The Android vault: the SAF tree the user chose, read with one [DocumentsContract] query per folder, or a folder inside
 * [Context.getFilesDir] made of plain files.
 */
class SafVaultFiles(
    private val context: Context,
    private val io: CoroutineDispatcher = Dispatchers.IO,
) : VaultFiles {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences("mdcalendar", Context.MODE_PRIVATE)

    private var treeUri: String?
        get() = prefs.getString("treeUri", null)
        set(value) = prefs.edit().putString("treeUri", value).apply()

    private var folderLabel: String?
        get() = prefs.getString("folderLabel", null)
        set(value) = prefs.edit().putString("folderLabel", value).apply()

    private class Doc(val id: String, val name: String, val isDir: Boolean, val stamp: FileStamp)

    /** The children of one event folder, as of [at]. */
    private class Folder(val name: String, val id: String, val docs: MutableMap<String, Doc>, val at: Long)

    /** Keyed by tree and name: a listing of the old folder still running after a change is never used for the new one. */
    private val folders = ConcurrentHashMap<String, Folder>()
    private val writes = Mutex()

    private fun defaultTree(): FileTree =
        FileTree(File(context.filesDir, "mdcalendar-events").also { it.mkdirs() })

    private val columns = arrayOf(
        Document.COLUMN_DOCUMENT_ID,
        Document.COLUMN_DISPLAY_NAME,
        Document.COLUMN_MIME_TYPE,
        Document.COLUMN_SIZE,
        Document.COLUMN_LAST_MODIFIED,
    )

    /** Throws when the provider does not answer. */
    private fun query(uri: Uri): List<Doc> {
        val cursor = context.contentResolver.query(uri, columns, null, null, null)
            ?: throw IllegalStateException("No answer from the folder")
        return cursor.use {
            buildList {
                while (it.moveToNext()) {
                    add(
                        Doc(
                            id = it.getString(0),
                            name = it.getString(1).orEmpty(),
                            isDir = it.getString(2) == Document.MIME_TYPE_DIR,
                            stamp = FileStamp(it.getLong(3), it.getLong(4)),
                        ),
                    )
                }
            }
        }
    }

    private fun children(tree: Uri, parentId: String) = query(DocumentsContract.buildChildDocumentsUriUsingTree(tree, parentId))

    private fun documentUri(tree: Uri, id: String) = DocumentsContract.buildDocumentUriUsingTree(tree, id)

    private fun rootId(tree: Uri) = DocumentsContract.getTreeDocumentId(tree)

    private fun checkRoot(tree: Uri) {
        check(query(documentUri(tree, rootId(tree))).isNotEmpty()) { "The folder is not there" }
    }

    private fun load(tree: Uri, name: String, id: String): Folder =
        Folder(name, id, ConcurrentHashMap(children(tree, id).associateBy { it.name }), SystemClock.elapsedRealtime())
            .also { folders[key(tree, name)] = it }

    private fun key(tree: Uri, name: String) = "$tree\n${name.lowercase()}"

    private fun forget(tree: Uri, name: String) {
        folders.remove(key(tree, name))
    }

    /** The folder of that name, ignoring case; asked again once what is known is old. Null when there is none. */
    private fun folder(tree: Uri, name: String): Folder? {
        folders[key(tree, name)]?.takeIf { SystemClock.elapsedRealtime() - it.at < FRESH_MILLIS }?.let { return it }
        val dir = children(tree, rootId(tree)).firstOrNull { it.isDir && it.name.equals(name, ignoreCase = true) }
        return if (dir == null) {
            forget(tree, name)
            null
        } else {
            load(tree, dir.name, dir.id)
        }
    }

    private fun find(tree: Uri, ref: String): Doc? =
        folder(tree, ref.substringBefore('/'))?.docs?.get(ref.substringAfter('/'))?.takeIf { !it.isDir }

    override suspend fun openRoot(allowFallback: Boolean): String = withContext(io) {
        val uri = treeUri
        if (allowFallback && uri != null && runCatching { checkRoot(Uri.parse(uri)) }.isFailure) {
            treeUri = null
            folderLabel = null
        }
        treeUri ?: VaultFiles.DEFAULT_ROOT
    }

    override suspend fun setFolder(treeUri: String?, label: String?): Unit = withContext(io) {
        folders.clear()
        this@SafVaultFiles.treeUri = treeUri
        folderLabel = label
    }

    override suspend fun label(): String? = withContext(io) { folderLabel }

    override suspend fun list(): VaultListing? = withContext(io) {
        val uri = treeUri ?: return@withContext defaultTree().list()
        val tree = Uri.parse(uri)
        val top = runCatching { children(tree, rootId(tree)) }.getOrNull() ?: return@withContext null
        val failed = mutableSetOf<String>()
        val files = top.filter { it.isDir && VaultLayout.isEventFolder(it.name) }.flatMap { dir ->
            val folder = runCatching { load(tree, dir.name, dir.id) }.getOrNull()
            if (folder == null) failed += dir.name
            folder?.docs?.values.orEmpty().filter { !it.isDir && it.name.endsWith(".md") }
                .map { VaultFile(dir.name, it.name, "${dir.name}/${it.name}", it.stamp) }
        }
        VaultListing(files, failed)
    }

    override suspend fun read(ref: String): String = withContext(io) {
        val uri = treeUri ?: return@withContext defaultTree().read(ref)
        val tree = Uri.parse(uri)
        val doc = checkNotNull(find(tree, ref)) { "No such file: $ref" }
        val stream = checkNotNull(context.contentResolver.openInputStream(documentUri(tree, doc.id))) { "Cannot read $ref" }
        stream.use { it.readBytes().toString(Charsets.UTF_8) }
    }

    override suspend fun stat(ref: String): FileStamp? = withContext(io) {
        val uri = treeUri ?: return@withContext defaultTree().stat(ref)
        val tree = Uri.parse(uri)
        val doc = find(tree, ref) ?: return@withContext null.also { checkRoot(tree) }
        val fresh = runCatching { query(documentUri(tree, doc.id)).firstOrNull() }.getOrNull()
        if (fresh == null) {
            checkRoot(tree) // throws when it is the folder that is gone
            forget(tree, ref.substringBefore('/'))
            find(tree, ref)?.stamp
        } else {
            fresh.stamp
        }
    }

    private fun eventFolder(tree: Uri, name: String): Folder {
        folder(tree, name)?.let { return it }
        val parent = documentUri(tree, rootId(tree))
        val created = checkNotNull(DocumentsContract.createDocument(context.contentResolver, parent, Document.MIME_TYPE_DIR, name)) {
            "Could not create the folder $name"
        }
        val doc = query(created).first()
        if (doc.name != name) {
            runCatching { DocumentsContract.deleteDocument(context.contentResolver, created) } // made under another name
            throw IllegalStateException("Could not name the folder $name")
        }
        return load(tree, name, doc.id)
    }

    /** The steps [put] takes, over one folder. */
    private inner class SafFolder(private val tree: Uri, private val dir: Folder) : StepFolder<Uri> {
        private val resolver = context.contentResolver

        override fun find(name: String): Uri? = dir.docs[name]?.let { documentUri(tree, it.id) }

        override fun create(name: String): Uri {
            // A generic MIME type: with text/markdown some providers append a second ".md".
            val created = checkNotNull(
                DocumentsContract.createDocument(resolver, documentUri(tree, dir.id), "application/octet-stream", name),
            ) { "Could not create the file $name" }
            return try {
                if (query(created).first().name == name) {
                    created
                } else {
                    checkNotNull(DocumentsContract.renameDocument(resolver, created, name)) { "Could not name the file $name" }
                }
            } catch (e: Exception) {
                runCatching { DocumentsContract.deleteDocument(resolver, created) }
                throw e
            }
        }

        override fun writeText(file: Uri, text: String) {
            val stream = checkNotNull(resolver.openOutputStream(file, "wt")) { "Cannot write the file" }
            stream.use { it.write(text.toByteArray(Charsets.UTF_8)) }
        }

        override fun delete(file: Uri): Boolean = DocumentsContract.deleteDocument(resolver, file).also { gone ->
            if (gone) dir.docs.values.removeAll { documentUri(tree, it.id) == file }
        }

        override fun rename(file: Uri, name: String): Uri? = DocumentsContract.renameDocument(resolver, file, name)
    }

    /** SAF cannot rename over an existing name: see [put]. */
    override suspend fun write(folder: String, name: String, text: String, inPlaceOf: String?): VaultFile = withContext(io) {
        val uri = treeUri ?: return@withContext defaultTree().write(folder, name, text, inPlaceOf)
        writes.withLock {
            val tree = Uri.parse(uri)
            val dir = eventFolder(tree, folder)
            try {
                val written = SafFolder(tree, dir).put(name, text, replace = inPlaceOf == "${dir.name}/$name")
                val doc = query(written).first()
                dir.docs[doc.name] = doc
                VaultFile(dir.name, doc.name, "${dir.name}/${doc.name}", doc.stamp)
            } catch (e: Exception) {
                forget(tree, dir.name) // what is in there is no longer known
                throw e
            }
        }
    }

    override suspend fun siblings(folder: String, name: String): List<String> = withContext(io) {
        val uri = treeUri ?: return@withContext defaultTree().siblings(folder, name)
        val tree = Uri.parse(uri)
        val dir = folder(tree, folder) ?: return@withContext emptyList<String>().also { checkRoot(tree) }
        dir.docs.values.filter { !it.isDir && isNumberedCopy(it.name, name) }.map { "${dir.name}/${it.name}" }
    }

    override suspend fun delete(ref: String): Unit = withContext(io) {
        val uri = treeUri ?: return@withContext defaultTree().delete(ref)
        val tree = Uri.parse(uri)
        checkRoot(tree)
        val doc = find(tree, ref) ?: return@withContext
        check(DocumentsContract.deleteDocument(context.contentResolver, documentUri(tree, doc.id))) { "Could not delete $ref" }
        folders[key(tree, ref.substringBefore('/'))]?.docs?.remove(ref.substringAfter('/'))
    }

    /** Recursive count through the SAF tree. */
    override suspend fun countMarkdownNotes(treeUri: String): Int? = withContext(io) {
        runCatching {
            val tree = Uri.parse(treeUri)
            val rootId = rootId(tree)
            var count = 0
            var rootListed = false
            val pending = ArrayDeque<String>().apply { add(rootId) }
            while (pending.isNotEmpty()) {
                val parentId = pending.removeFirst()
                val listed = runCatching { children(tree, parentId) }.getOrNull() ?: continue
                if (parentId == rootId) rootListed = true
                for (doc in listed) {
                    if (doc.isDir) {
                        if (!doc.name.startsWith(".")) pending.add(doc.id)
                    } else if (doc.name.endsWith(".md")) {
                        count++
                    }
                }
            }
            if (rootListed) count else null
        }.getOrNull()
    }

    private companion object {
        const val FRESH_MILLIS = 5_000L
    }
}
