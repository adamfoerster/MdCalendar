package com.adamfoerster.mdcalendar.core.data.storage

import com.adamfoerster.mdcalendar.core.data.markdown.MarkdownCodec
import com.adamfoerster.mdcalendar.core.data.markdown.VaultLayout

/** A file with its content, as last seen. */
internal data class SeenFile(val path: String, val stamp: FileStamp, val text: String)

/** What writing a row did to the folder. */
internal data class WriteOutcome(
    /** The file that now holds the row's text; null for a delete. */
    val written: SeenFile?,
    val removed: List<String>,
    /** Other files the writer saw or made: outside versions that stay. */
    val seen: List<SeenFile>,
)

/**
 * Puts one row in the folder. Running it twice does no harm, and a file changed outside is never overwritten without its
 * content being kept beside it.
 */
internal class VaultWriter(private val files: VaultFiles) {

    suspend fun write(row: OutboxRow, today: String): WriteOutcome {
        // A replace that was cut short leaves `name~n.md` files holding this row's text. They go first: the row has it.
        val leftovers = removeLeftovers(
            row.sent.map { it.path } + row.bases.map { it.path } + row.target,
            keep = row.bases.mapTo(HashSet()) { it.path } + row.target,
            texts = row.sent.map { it.text } + listOfNotNull(row.text),
        )
        val current = locate(row)
        val ours = row.sent.map { it.text }.toSet() + listOfNotNull(row.text)
        val changed = current.filter { (file, base) -> file.text != base.text && file.text !in ours }.map { it.first }
        val old = current.map { it.first }.toMutableList()
        for (sent in row.sent) {
            if (old.none { it.path == sent.path }) {
                // Exactly what was sent, or a new file cut off while it was being written.
                read(sent.path)?.takeIf { it.text == sent.text || (row.bases.isEmpty() && sent.text.startsWith(it.text)) }
                    ?.let { old += it }
            }
        }
        val text = row.text
        if (text == null) {
            val removed = old.filter { it !in changed }.map { it.path }
            removed.forEach { files.delete(it) }
            return WriteOutcome(null, leftovers + removed, changed)
        }
        val folder = old.map { it.path.substringBefore('/') }.firstOrNull { it.equals(row.folder, ignoreCase = true) } ?: row.folder
        val target = "$folder/${row.name}"
        val atTarget = old.firstOrNull { it.path == target } ?: read(target)
        val copyLeftovers = mutableListOf<String>()
        val copies = changed.map { conflictCopy(it, today, copyLeftovers) }
        val written = if (atTarget?.text == text) {
            atTarget
        } else {
            val replaces = atTarget != null && (
                current.any { it.first.path == target } ||
                    row.sent.any { it.path == target && it.text == atTarget.text } ||
                    // Cut off while being written: the name carries the id, so it is this note's.
                    (listOf(text) + row.sent.filter { it.path == target }.map { it.text }).any { it.startsWith(atTarget.text) }
                )
            val file = files.write(folder, row.name, text, target.takeIf { replaces })
            SeenFile(file.ref, file.stamp, text)
        }
        val removed = old.map { it.path }.filter { it != written.path }
        removed.forEach { files.delete(it) }
        return WriteOutcome(written, (leftovers + copyLeftovers + removed).filter { it != written.path }, copies)
    }

    /** Deletes the numbered copies of [paths] that hold one of [texts], whole or cut off; any other content stays. */
    private suspend fun removeLeftovers(paths: List<String>, keep: Set<String>, texts: List<String>): List<String> {
        val removed = mutableListOf<String>()
        for (path in paths.distinct()) {
            for (copy in files.siblings(path.substringBefore('/'), path.substringAfter('/'))) {
                if (copy in keep || copy in removed) continue
                val found = files.read(copy)
                if (texts.none { it.startsWith(found) }) continue
                files.delete(copy)
                removed += copy
            }
        }
        return removed
    }

    private suspend fun read(path: String): SeenFile? = files.stat(path)?.let { SeenFile(path, it, files.read(path)) }

    /** Where the files the edit was made over are now, with their content. Those that are gone are left out. */
    private suspend fun locate(row: OutboxRow): List<Pair<SeenFile, BaseFile>> {
        val found = mutableListOf<Pair<SeenFile, BaseFile>>()
        val gone = mutableListOf<BaseFile>()
        for (base in row.bases) {
            val stamp = files.stat(base.path)
            if (stamp == null) {
                gone += base
            } else {
                val same = stamp == FileStamp(base.size, base.modified) && stamp.modified > 0
                found += SeenFile(base.path, stamp, if (same) base.text else files.read(base.path)) to base
            }
        }
        if (gone.isEmpty()) return found
        // Renamed or moved outside: the same id elsewhere. A name without one is not an identity.
        val listing = checkNotNull(files.list()) { "The folder cannot be listed" }
        for (base in gone) {
            val name = base.path.substringAfter('/')
            if ("__" !in name) continue
            val id = MarkdownCodec.idFromFile(name).substringBefore('~')
            listing.files.filter { file ->
                VaultLayout.isEventFolder(file.folder) && VaultLayout.isNote(file.name) && "__" in file.name &&
                    MarkdownCodec.idFromFile(file.name).substringBefore('~') == id &&
                    file.ref != row.target && found.none { it.first.path == file.ref }
            }.forEach { found += SeenFile(it.ref, it.stamp, files.read(it.ref)) to base }
        }
        return found
    }

    /** Keeps an outside version byte for byte beside the note. */
    private suspend fun conflictCopy(file: SeenFile, today: String, leftovers: MutableList<String>): SeenFile {
        val folder = file.path.substringBefore('/')
        val name = file.path.substringAfter('/').removeSuffix(".md") + " (conflict $today).md"
        val path = "$folder/$name"
        leftovers += removeLeftovers(listOf(path), keep = setOf(path), texts = listOf(file.text))
        val there = read(path)
        if (there?.text == file.text) return there
        val cutOff = there != null && file.text.startsWith(there.text)
        val copy = files.write(folder, name, file.text, path.takeIf { cutOff })
        return SeenFile(copy.ref, copy.stamp, file.text)
    }
}
