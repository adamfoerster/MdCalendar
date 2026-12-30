package com.adamfoerster.mdcalendar.core.data.storage

/** Size and modification time of a file. A note is read again when either differs; a time of 0 or less is unknown. */
data class FileStamp(val size: Long, val modified: Long)

/** A file in one of the event folders. [ref] is `folder/name`, relative to the open root. */
data class VaultFile(val folder: String, val name: String, val ref: String, val stamp: FileStamp)

/** What a listing found. The folders in [failedFolders] could not be listed, so what is known of them stays. */
data class VaultListing(val files: List<VaultFile>, val failedFolders: Set<String>)

/**
 * The files of the vault. The key of a root is the uri (or path) of the chosen folder, or [DEFAULT_ROOT] for the app's own.
 * Every call but [list] and [countMarkdownNotes] throws when the root cannot be reached: a missing folder is never
 * mistaken for a missing file.
 */
interface VaultFiles {
    /** The key of the active root. Only with [allowFallback] may a chosen folder that is gone be replaced by the app's own. */
    suspend fun openRoot(allowFallback: Boolean): String
    suspend fun setFolder(treeUri: String?, label: String?)
    suspend fun label(): String?

    /** The files of the event folders, or null when the root cannot be listed. Never changes the folder. */
    suspend fun list(): VaultListing?
    suspend fun read(ref: String): String

    /** Null when there is no such file. */
    suspend fun stat(ref: String): FileStamp?

    /**
     * Writes [name] in [folder]. Only the file [inPlaceOf] is ever replaced, and its new content is on disk before the old
     * one goes; otherwise a free `name~n.md` is used. Returns what the file is really called.
     */
    suspend fun write(folder: String, name: String, text: String, inPlaceOf: String?): VaultFile
    suspend fun delete(ref: String)

    /** The refs of the `name~n.md` files beside [name] in [folder]. */
    suspend fun siblings(folder: String, name: String): List<String>

    /** See `CalendarRepository.countMarkdownNotes`. */
    suspend fun countMarkdownNotes(treeUri: String): Int?

    companion object {
        const val DEFAULT_ROOT = "default"
    }
}
