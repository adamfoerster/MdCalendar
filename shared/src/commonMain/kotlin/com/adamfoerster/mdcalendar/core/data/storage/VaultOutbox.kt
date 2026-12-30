package com.adamfoerster.mdcalendar.core.data.storage

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** A file as it was when an edit was made over it. */
@Serializable
data class BaseFile(val path: String, val size: Long, val modified: Long, val text: String)

/** A text the writer may already have put in [path] for this row, so finding it there is not an outside change. */
@Serializable
data class SentText(val path: String, val text: String)

/**
 * One note waiting to be written ([text]) or deleted (null). Rows are written in [seq] order; [rev] counts the edits
 * merged into the row. The format is on disk: changing it needs a migration.
 */
@Serializable
data class OutboxRow(
    val seq: Long,
    val rev: Int = 0,
    val root: String,
    val id: String,
    val folder: String,
    val name: String,
    val text: String?,
    val bases: List<BaseFile> = emptyList(),
    val sent: List<SentText> = emptyList(),
    val attempts: Int = 0,
    val lastError: String? = null,
) {
    val target: String get() = "$folder/$name"
}

/** The rows of the queue, mirrored in [store]. Not thread safe: the repository guards it. */
class VaultOutbox(private val store: OutboxStore) {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val byName = LinkedHashMap<String, OutboxRow>()
    private val unreadableNames = mutableSetOf<String>()
    /** Rows that are done but whose file could not be removed yet. */
    private val dead = mutableSetOf<String>()
    private var lastSeq = 0L
    /** Rows found at launch: an earlier run may already have written them. */
    val restored: Set<Long>

    init {
        for (name in store.names()) {
            val row = runCatching { json.decodeFromString<OutboxRow>(store.read(name)!!) }.getOrNull()
            // A row that cannot be read is kept as it is, and counted.
            if (row == null) unreadableNames += name else byName[name] = row
            lastSeq = maxOf(lastSeq, name.substringBefore('.').toLongOrNull() ?: 0L, row?.seq ?: 0L)
        }
        restored = byName.values.mapTo(HashSet()) { it.seq }
    }

    private var ordered: List<OutboxRow>? = null
    val rows: List<OutboxRow> get() = ordered ?: byName.values.sortedBy { it.seq }.also { ordered = it }
    val unreadable: Int get() = unreadableNames.size

    fun nextSeq(): Long = ++lastSeq
    fun get(seq: Long): OutboxRow? = byName[fileName(seq)]

    /** Stores a row; throws, changing nothing, when it cannot be stored. */
    fun put(row: OutboxRow) {
        val name = fileName(row.seq)
        store.write(name, json.encodeToString(OutboxRow.serializer(), row))
        byName[name] = row
        ordered = null
        dead -= name
    }

    /** Like [put], but the row is kept in memory even when it cannot be stored. */
    fun update(row: OutboxRow) {
        if (runCatching { put(row) }.isFailure) {
            byName[fileName(row.seq)] = row
            ordered = null
        }
    }

    fun remove(seq: Long) {
        val name = fileName(seq)
        byName.remove(name)
        ordered = null
        dead += name
        dead.toList().forEach { if (runCatching { store.delete(it) }.isSuccess) dead -= it }
    }

    private fun fileName(seq: Long) = "$seq.json"
}
