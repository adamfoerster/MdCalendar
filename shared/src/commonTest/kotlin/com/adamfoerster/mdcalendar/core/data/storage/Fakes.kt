package com.adamfoerster.mdcalendar.core.data.storage

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.awaitCancellation

/**
 * The vault in memory. Assumed port (`core.data.storage`, plan.md step 3):
 * `VaultFiles`, `FileStamp(size, modified)`, `VaultFile(folder, name, ref, stamp)`,
 * `VaultListing(files, failedFolders)` (a folder that could not be listed is named, so its notes stay).
 * A `ref` here is `folder/name`, relative to the open root.
 */
class FakeVaultFiles : VaultFiles {
    class Note(var text: String, var modified: Long)

    private val roots = mutableMapOf<String, LinkedHashMap<String, Note>>()
    private var chosen: String? = null
    private var chosenLabel: String? = null
    private var clock = 2000L

    var listings = 0
    var reads = 0
    var writeAttempts = 0
    /** The root of every write that succeeded. */
    val writtenRoots = mutableListOf<String>()
    /** The `folder/name` of every write that succeeded, in order. */
    val writtenPaths = mutableListOf<String>()
    val writes: Int get() = writtenPaths.size

    val missingRoots = mutableSetOf<String>()
    var failRoot = false
    val failFolders = mutableSetOf<String>()
    val failReads = mutableSetOf<String>()
    /** Writes and deletes in these roots are refused. */
    val refusingRoots = mutableSetOf<String>()
    var refuseWhen: ((String) -> Boolean)? = null

    var readGate: CompletableDeferred<Unit>? = null
    var gateReadsOf: (String) -> Boolean = { true }
    var writeGate: CompletableDeferred<Unit>? = null
    /** Reads beyond this many never return (the app dies while loading). */
    var hangAfterReads = Int.MAX_VALUE

    private val rootKey: String get() = chosen ?: DEFAULT
    private fun tree(root: String = rootKey) = roots.getOrPut(root) { LinkedHashMap() }

    fun put(path: String, text: String, modified: Long = 1000, root: String = DEFAULT) {
        tree(root)[path] = Note(text, modified)
    }

    fun drop(path: String, root: String = DEFAULT) {
        tree(root).remove(path)
    }

    fun paths(root: String = DEFAULT): List<String> = tree(root).keys.sorted()
    fun text(path: String, root: String = DEFAULT): String? = tree(root)[path]?.text

    private fun size(text: String) = text.encodeToByteArray().size.toLong()
    private fun file(path: String, note: Note) =
        VaultFile(path.substringBefore('/'), path.substringAfter('/'), path, FileStamp(size(note.text), note.modified))

    private fun available() {
        check(rootKey !in missingRoots && !failRoot) { "folder unreachable" }
    }

    override suspend fun openRoot(allowFallback: Boolean): String {
        if (allowFallback && chosen in missingRoots) {
            chosen = null
            chosenLabel = null
        }
        return rootKey
    }

    override suspend fun setFolder(treeUri: String?, label: String?) {
        chosen = treeUri
        chosenLabel = label
    }

    override suspend fun label(): String? = chosenLabel

    override suspend fun list(): VaultListing? {
        listings++
        if (failRoot || rootKey in missingRoots) return null
        val files = tree().filterKeys { it.substringBefore('/') !in failFolders }.map { (path, note) -> file(path, note) }
        return VaultListing(files, failFolders.toSet())
    }

    override suspend fun read(ref: String): String {
        available()
        if (reads >= hangAfterReads) awaitCancellation()
        reads++
        if (gateReadsOf(ref)) readGate?.await()
        check(ref !in failReads) { "cannot read $ref" }
        return checkNotNull(tree()[ref]) { "no such file $ref" }.text
    }

    override suspend fun stat(ref: String): FileStamp? {
        available()
        return tree()[ref]?.let { file(ref, it).stamp }
    }

    override suspend fun write(folder: String, name: String, text: String, inPlaceOf: String?): VaultFile {
        writeAttempts++
        val root = rootKey
        writeGate?.await()
        var path = "$folder/$name"
        check(root !in missingRoots && root !in refusingRoots && refuseWhen?.invoke(path) != true) { "write refused: $path" }
        var i = 1
        while (path != inPlaceOf && path in tree(root)) path = "$folder/${name.removeSuffix(".md")}~${i++}.md"
        val note = Note(text, ++clock)
        tree(root)[path] = note
        writtenRoots += root
        writtenPaths += path
        return file(path, note)
    }

    override suspend fun delete(ref: String) {
        available()
        check(rootKey !in refusingRoots && refuseWhen?.invoke(ref) != true) { "delete refused: $ref" }
        tree().remove(ref)
    }

    override suspend fun siblings(folder: String, name: String): List<String> {
        available()
        return tree().keys.filter { it.substringBefore('/') == folder && isNumberedCopy(it.substringAfter('/'), name) }
    }

    override suspend fun countMarkdownNotes(treeUri: String): Int? = roots[treeUri]?.size

    companion object {
        const val DEFAULT = "default"
    }
}

/** Assumed port: `CacheStore { read(): String?; write(text) }` (the whole `vault-cache.json`). */
class MemoryCacheStore : CacheStore {
    var text: String? = null
    override fun read(): String? = text
    override fun write(text: String) {
        this.text = text
    }
}

/** Assumed port: `OutboxStore { names(); read(name); write(name, text); delete(name) }`, one entry per row. */
class MemoryOutboxStore : OutboxStore {
    val files = LinkedHashMap<String, String>()
    var writeCalls = 0
    /** The numbers (from 1) of the `write` calls that fail. */
    val failWrites = mutableSetOf<Int>()
    var failDeletes = false

    override fun names(): List<String> = files.keys.toList()
    override fun read(name: String): String? = files[name]
    override fun write(name: String, text: String) {
        writeCalls++
        check(writeCalls !in failWrites) { "private storage full" }
        files[name] = text
    }

    override fun delete(name: String) {
        check(!failDeletes) { "killed before the row went" }
        files.remove(name)
    }
}
