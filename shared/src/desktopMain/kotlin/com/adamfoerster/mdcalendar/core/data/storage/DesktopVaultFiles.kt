package com.adamfoerster.mdcalendar.core.data.storage

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.file.Files

/** The desktop vault: the folder the user chose (its absolute path is the "uri"), or [defaultDir]. */
class DesktopVaultFiles(
    private val settings: DesktopSettingsStore,
    private val defaultDir: File,
    private val io: CoroutineDispatcher = Dispatchers.IO,
) : VaultFiles {

    private fun tree(): FileTree =
        FileTree(settings.folderPath?.let(::File) ?: defaultDir.also { it.mkdirs() })

    override suspend fun openRoot(allowFallback: Boolean): String = withContext(io) {
        val chosen = settings.folderPath
        if (allowFallback && chosen != null && !File(chosen).isDirectory) {
            settings.folderPath = null
            settings.folderLabel = null
        }
        settings.folderPath ?: VaultFiles.DEFAULT_ROOT
    }

    override suspend fun setFolder(treeUri: String?, label: String?): Unit = withContext(io) {
        settings.folderPath = treeUri
        settings.folderLabel = label
    }

    override suspend fun label(): String? = withContext(io) { settings.folderLabel }

    override suspend fun list(): VaultListing? = withContext(io) { tree().list() }
    override suspend fun read(ref: String): String = withContext(io) { tree().read(ref) }
    override suspend fun stat(ref: String): FileStamp? = withContext(io) { tree().stat(ref) }

    override suspend fun write(folder: String, name: String, text: String, inPlaceOf: String?): VaultFile =
        withContext(io) { tree().write(folder, name, text, inPlaceOf) }

    override suspend fun delete(ref: String): Unit = withContext(io) { tree().delete(ref) }

    override suspend fun siblings(folder: String, name: String): List<String> =
        withContext(io) { tree().siblings(folder, name) }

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
