package com.adamfoerster.mdcalendar.core.data.storage

import java.io.File
import java.io.FileOutputStream
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Files
import java.nio.file.StandardCopyOption

// Not ending in ".md" or ".json", so a leftover is never read as a note or a row.
private const val TEMP_PREFIX = ".mdcalendar-"
private const val TEMP_SUFFIX = ".tmp"

/** The text goes to a temporary file first and is then moved over [target], so [target] is never half written. */
internal fun writeReplacing(target: File, text: String) {
    val temp = File.createTempFile(TEMP_PREFIX, TEMP_SUFFIX, target.parentFile)
    try {
        FileOutputStream(temp).use {
            it.write(text.toByteArray(Charsets.UTF_8))
            it.fd.sync()
        }
        try {
            Files.move(temp.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE)
        } catch (_: AtomicMoveNotSupportedException) {
            Files.move(temp.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING)
        }
    } finally {
        runCatching { temp.delete() } // nothing left after a successful move
    }
}

class FileCacheStore(private val file: File) : CacheStore {
    override fun read(): String? = file.takeIf { it.isFile }?.readText(Charsets.UTF_8)

    override fun write(text: String) {
        file.parentFile?.mkdirs()
        writeReplacing(file, text)
    }
}

class FileOutboxStore(private val dir: File) : OutboxStore {
    override fun names(): List<String> = dir.list().orEmpty().filter { it.endsWith(".json") }

    override fun read(name: String): String? = File(dir, name).takeIf { it.isFile }?.readText(Charsets.UTF_8)

    override fun write(name: String, text: String) {
        dir.mkdirs()
        writeReplacing(File(dir, name), text)
    }

    override fun delete(name: String) {
        val file = File(dir, name)
        check(!file.exists() || file.delete()) { "Could not delete $name" }
    }
}
