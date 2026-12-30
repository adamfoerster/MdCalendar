package com.adamfoerster.mdcalendar.core.data.storage

import com.adamfoerster.mdcalendar.core.data.markdown.VaultLayout
import java.io.File

/** A vault root made of plain files. [root] must exist for anything but [list] to work. */
internal class FileTree(private val root: File) {

    private fun checkRoot() = check(root.isDirectory) { "The folder is not there: ${root.path}" }

    private fun stampOf(file: File) = FileStamp(file.length(), file.lastModified())

    private fun resolve(ref: String) = File(root, ref)

    /** The files of the month folders and `recurring`, one level deep; the root and other folders are not read. */
    fun list(): VaultListing? {
        val children = root.listFiles() ?: return null
        val failed = mutableSetOf<String>()
        val files = children.filter { VaultLayout.isEventFolder(it.name) && it.isDirectory }.flatMap { dir ->
            val inside = dir.listFiles()
            if (inside == null) failed += dir.name
            inside.orEmpty().filter { it.name.endsWith(".md") && it.isFile }
                .map { VaultFile(dir.name, it.name, "${dir.name}/${it.name}", stampOf(it)) }
        }
        return VaultListing(files, failed)
    }

    fun read(ref: String): String {
        checkRoot()
        return resolve(ref).readText(Charsets.UTF_8)
    }

    fun stat(ref: String): FileStamp? {
        checkRoot()
        return resolve(ref).takeIf { it.isFile }?.let(::stampOf)
    }

    /** The existing folder of that name, ignoring case (on macOS `Recurring` and `recurring` are one), or a new one. */
    private fun eventFolder(name: String): File {
        val dir = root.listFiles().orEmpty().firstOrNull { it.name.equals(name, ignoreCase = true) && it.isDirectory }
            ?: File(root, name).also { it.mkdir() }
        check(dir.isDirectory) { "Could not create the folder $name" }
        return dir
    }

    fun write(folder: String, name: String, text: String, inPlaceOf: String?): VaultFile {
        checkRoot()
        val dir = eventFolder(folder)
        var target = File(dir, name)
        if ("${dir.name}/$name" != inPlaceOf) {
            var i = 1
            while (target.exists()) target = File(dir, numberedName(name, i++))
        }
        writeReplacing(target, text)
        return VaultFile(dir.name, target.name, "${dir.name}/${target.name}", stampOf(target))
    }

    fun siblings(folder: String, name: String): List<String> {
        checkRoot()
        val dir = root.listFiles().orEmpty().firstOrNull { it.name.equals(folder, ignoreCase = true) && it.isDirectory }
            ?: return emptyList()
        val inside = checkNotNull(dir.list()) { "Cannot list $folder" }
        return inside.filter { isNumberedCopy(it, name) }.map { "${dir.name}/$it" }
    }

    fun delete(ref: String) {
        checkRoot()
        val file = resolve(ref)
        check(!file.exists() || file.delete()) { "Could not delete $ref" }
    }
}
