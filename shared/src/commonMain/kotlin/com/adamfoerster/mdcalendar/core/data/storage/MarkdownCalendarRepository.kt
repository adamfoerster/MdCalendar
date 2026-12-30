package com.adamfoerster.mdcalendar.core.data.storage

import com.adamfoerster.mdcalendar.core.data.markdown.IcsImporter
import com.adamfoerster.mdcalendar.core.data.markdown.MarkdownCodec
import com.adamfoerster.mdcalendar.core.data.markdown.VaultLayout
import com.adamfoerster.mdcalendar.core.domain.CalendarEvent
import com.adamfoerster.mdcalendar.core.domain.CalendarRepository
import com.adamfoerster.mdcalendar.core.domain.FolderChange
import com.adamfoerster.mdcalendar.core.domain.LoadPhase
import com.adamfoerster.mdcalendar.core.domain.LoadProgress
import com.adamfoerster.mdcalendar.core.domain.PendingWrites
import com.adamfoerster.mdcalendar.core.domain.Today
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlin.coroutines.ContinuationInterceptor
import kotlin.coroutines.CoroutineContext
import kotlin.coroutines.EmptyCoroutineContext
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/**
 * The repository over the Markdown folder, in three layers: the **files** are the truth, the **cache** holds only what was
 * read from or confirmed written to them, and the **outbox** holds the edits not yet on disk. What is shown is the cache
 * with the outbox on top. Saving returns once the edit is in the outbox; [scope] writes it after [pause].
 *
 * [mutex] guards all the state and is never held during vault I/O. [drainMutex] allows one writer and [loadMutex] one
 * load; the two may overlap.
 */
class MarkdownCalendarRepository(
    private val files: VaultFiles,
    private val cache: CacheStore,
    private val outbox: VaultOutbox,
    private val today: Today,
    private val scope: CoroutineScope,
    private val pause: Duration,
) : CalendarRepository {

    @Serializable
    private data class CachedNote(val size: Long, val modified: Long, val text: String)

    @Serializable
    private data class CacheFile(val format: Int, val root: String, val notes: Map<String, CachedNote>)

    private val json = Json { ignoreUnknownKeys = true }
    private val background: CoroutineContext = scope.coroutineContext[ContinuationInterceptor] ?: EmptyCoroutineContext
    private val writer = VaultWriter(files)

    private val mutex = Mutex()
    private val drainMutex = Mutex()
    private val loadMutex = Mutex()
    private val cacheMutex = Mutex()

    private var root: String? = null
    /** Grows with every change of folder: a load of the old one is discarded. */
    private var generation = 0
    private val index = HashMap<String, CachedNote>()
    private var hasCache = false
    private var cacheDirty = false
    /** When each path was last written or removed here, so that an older load does not undo it. */
    private val touched = HashMap<String, Long>()
    private var touches = 0L
    private val decoded = HashMap<String, Pair<String, CalendarEvent?>>()
    /** Ids the folder forced to change, so an open event is still found. */
    private val aliases = HashMap<String, String>()
    private var inFlight: Long? = null
    /** Null once the index has changed. */
    private var ids: Ids? = null

    private var pauseJob: Job? = null
    private var retryJob: Job? = null
    private var retryDelay = FIRST_RETRY

    private var reading: LoadProgress? = null
    private var importing: LoadProgress? = null
    private var writing: LoadProgress? = null

    private val _progress = MutableStateFlow<LoadProgress?>(null)
    override val progress: StateFlow<LoadProgress?> = _progress.asStateFlow()

    private val _pendingWrites = MutableStateFlow(PendingWrites(0, failing = false))
    override val pendingWrites: StateFlow<PendingWrites> = _pendingWrites.asStateFlow()

    init {
        publishPending()
        if (outbox.rows.isNotEmpty()) scheduleDrain()
    }

    override suspend fun activeFolderLabel(): String? = withContext(background) {
        mutex.withLock { open(); files.label() }
    }

    override suspend fun countMarkdownNotes(treeUri: String): Int? = files.countMarkdownNotes(treeUri)

    override suspend fun cachedEvents(): List<CalendarEvent>? = withContext(background) {
        mutex.withLock {
            open()
            if (!hasCache && outbox.rows.isEmpty()) null else view()
        }
    }

    // ---- reading ----

    override suspend fun listEvents(): List<CalendarEvent> = withContext(background) {
        loadMutex.withLock {
            try {
                var events: List<CalendarEvent>? = null
                while (events == null) events = load()
                events
            } finally {
                reading = null
                publishProgress()
            }
        }
    }

    /** One pass over the folder; null when the folder changed meanwhile. */
    private suspend fun load(): List<CalendarEvent>? {
        var began = 0L
        var startedIn = 0
        var cached = false
        mutex.withLock {
            open()
            began = touches
            startedIn = generation
            cached = hasCache
        }
        if (!cached) {
            reading = LoadProgress(LoadPhase.READING, 0, 0)
            publishProgress()
        }
        val listing = files.list()
        if (listing == null) {
            if (mutex.withLock { startedIn != generation }) return null
            throw IllegalStateException("The events folder cannot be listed")
        }
        val notes = listing.files.filter { VaultLayout.isEventFolder(it.folder) && VaultLayout.isNote(it.name) }
        val toRead = mutex.withLock {
            val pending = pendingPaths()
            notes.filter { file ->
                val known = index[file.ref]
                file.ref !in pending &&
                    (known == null || file.stamp.modified <= 0 || FileStamp(known.size, known.modified) != file.stamp)
            }
        }
        var done = 0
        val shows = !cached || toRead.size >= SHOW_FROM
        if (shows) {
            reading = LoadProgress(LoadPhase.READING, 0, toRead.size)
            publishProgress()
        }
        val permits = Semaphore(PARALLEL_READS)
        coroutineScope {
            for (file in toRead) launch {
                permits.withPermit {
                    val text = try {
                        files.read(file.ref)
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Exception) {
                        null // what was known stays, and the next pass tries again
                    }
                    val save = mutex.withLock {
                        if (startedIn != generation) return@withLock false
                        if (text != null && (touched[file.ref] ?: 0L) <= began) {
                            if (file.ref !in index) ids = null
                            index[file.ref] = CachedNote(file.stamp.size, file.stamp.modified, text)
                            cacheDirty = true
                        }
                        done++
                        if (shows) {
                            reading = LoadProgress(LoadPhase.READING, done, toRead.size)
                            publishProgress()
                        }
                        done % SAVE_EVERY == 0
                    }
                    if (save) saveCache()
                }
            }
        }
        val events = mutex.withLock {
            if (startedIn != generation) return@withLock null
            val listed = notes.mapTo(HashSet()) { it.ref }
            val pending = pendingPaths()
            val gone = index.keys.filter {
                it !in listed && it !in pending && it.substringBefore('/') !in listing.failedFolders &&
                    (touched[it] ?: 0L) <= began
            }
            gone.forEach { index.remove(it); decoded.remove(it) }
            if (gone.isNotEmpty()) ids = null
            if (gone.isNotEmpty() || !hasCache) cacheDirty = true
            hasCache = true
            view()
        } ?: return null
        saveCache()
        return events
    }

    // ---- the view: cache with the outbox on top ----

    /** The paths of the index in order, the event id of each, and what saving one of them has to look up. */
    private class Ids(val paths: List<String>, val ids: List<String>) {
        val pathsOf: Map<String, List<String>> = paths.indices.groupBy({ ids[it] }, { paths[it] })
        /** The folders each file-name id is found in. */
        val foldersOf: Map<String, Set<String>> = paths.groupBy(
            { MarkdownCodec.idFromFile(it.substringAfter('/')) },
            { it.substringBefore('/') },
        ).mapValues { it.value.toSet() }
    }

    private fun ids(): Ids = ids ?: run {
        val paths = index.keys.sortedWith(compareBy({ it.substringBefore('/') }, { it.substringAfter('/') }))
        Ids(paths, VaultLayout.resolveIds(paths.map { it.substringBefore('/') to it.substringAfter('/') })).also { ids = it }
    }

    private fun currentRows() = outbox.rows.filter { it.root == root }

    private fun pendingPaths(): Set<String> = currentRows().flatMapTo(HashSet()) { row ->
        row.bases.map { it.path } + row.sent.map { it.path } + row.target
    }

    private fun view(): List<CalendarEvent> {
        val rows = currentRows()
        val hidden = pendingPaths()
        val waiting = rows.mapTo(HashSet()) { it.id }
        val paths = ids().paths
        val ids = ids().ids
        val fromFiles = paths.indices.mapNotNull { i ->
            val path = paths[i]
            if (path in hidden || ids[i] in waiting) return@mapNotNull null
            val text = index.getValue(path).text
            val known = decoded[path]?.takeIf { it.first == text }
                ?: (text to decode(path.substringAfter('/'), text)).also { decoded[path] = it }
            known.second?.copy(id = ids[i])
        }
        val fromQueue = rows.mapNotNull { row -> row.text?.let { decode(row.name, it)?.copy(id = row.id) } }
        return (fromFiles + fromQueue).sortedBy { it.start }
    }

    private fun decode(name: String, text: String) = runCatching { MarkdownCodec.decode(name, text) }.getOrNull()

    // ---- accepting edits ----

    override suspend fun saveEvent(event: CalendarEvent): CalendarEvent = withContext(background) {
        require(event.occurrence == null) { "An occurrence of a series is not a note" }
        val saved = mutex.withLock {
            open()
            var ev = event.copy(id = aliases[event.id] ?: event.id.ifBlank { CalendarEvent.newId() })
            if (!ev.isValid()) return@withContext ev
            val row = currentRows().firstOrNull { it.id == ev.id }
            val known = ids()
            val mine = known.pathsOf[ev.id].orEmpty()
            // A file name shared with another folder cannot stay this note's identity.
            val shared = mine.any { own ->
                val folders = known.foldersOf[MarkdownCodec.idFromFile(own.substringAfter('/'))].orEmpty()
                folders.any { it != own.substringBefore('/') }
            }
            val bases = row?.bases?.takeIf { it.isNotEmpty() } ?: mine.map(::baseOf)
            if (shared) ev = ev.copy(id = CalendarEvent.newId())
            enqueue(row, ev.id, VaultLayout.folderFor(ev), MarkdownCodec.fileNameFor(ev), MarkdownCodec.encode(ev), bases)
            ev
        }
        written()
        saved
    }

    override suspend fun deleteEvent(event: CalendarEvent): Unit = withContext(background) {
        mutex.withLock {
            open()
            val id = aliases[event.id] ?: event.id
            val row = currentRows().firstOrNull { it.id == id }
            val bases = row?.bases?.takeIf { it.isNotEmpty() } ?: ids().pathsOf[id].orEmpty().map(::baseOf)
            when {
                // Never written: there is nothing to delete.
                row != null && bases.isEmpty() && !mayBeOnDisk(row) -> {
                    outbox.remove(row.seq)
                    publishPending()
                }
                row == null && bases.isEmpty() -> return@withContext
                else -> {
                    val path = bases.firstOrNull()?.path
                    enqueue(row, id, row?.folder ?: path!!.substringBefore('/'), row?.name ?: path!!.substringAfter('/'), null, bases)
                }
            }
        }
        written()
    }

    private fun baseOf(path: String) = index.getValue(path).let { BaseFile(path, it.size, it.modified, it.text) }

    /** Merges the edit into the row of the note, or adds one. Throws, changing nothing, when it cannot be stored. */
    private fun enqueue(row: OutboxRow?, id: String, folder: String, name: String, text: String?, bases: List<BaseFile>) {
        if (row == null) {
            outbox.put(OutboxRow(outbox.nextSeq(), 0, checkNotNull(root), id, folder, name, text, bases))
        } else {
            // What was, or is being, handed to the writer may already be on disk.
            val old = row.text?.takeIf { mayBeOnDisk(row) }
            outbox.put(
                row.copy(
                    rev = row.rev + 1, id = id, folder = folder, name = name, text = text, bases = bases,
                    sent = if (old == null) row.sent else (row.sent + SentText(row.target, old)).distinct(),
                ),
            )
        }
        publishPending()
    }

    private fun mayBeOnDisk(row: OutboxRow) = row.seq == inFlight || row.attempts > 0 || row.seq in outbox.restored

    /** A zero pause writes before returning. */
    private suspend fun written() {
        if (pause == Duration.ZERO) flush() else scheduleDrain()
    }

    private fun scheduleDrain() {
        pauseJob?.cancel()
        pauseJob = scope.launch {
            delay(pause)
            scope.launch { drain() } // not a child: a later edit must not cancel a write
        }
    }

    // ---- writing ----

    override suspend fun flush() {
        scope.launch { drain() }.join()
    }

    /** Writes the rows of the current folder, oldest first. True when one of them was refused. */
    private suspend fun drain(): Boolean = drainMutex.withLock {
        retryJob?.cancel()
        mutex.withLock { open() }
        val failed = HashSet<Long>()
        var done = 0
        try {
            while (true) {
                val row = mutex.withLock {
                    val waiting = currentRows().filter { it.seq !in failed }
                    if (writing == null && done == 0 && waiting.size >= SHOW_FROM) {
                        writing = LoadProgress(LoadPhase.WRITING, 0, waiting.size)
                        publishProgress()
                    }
                    waiting.firstOrNull()?.also { inFlight = it.seq }
                } ?: break
                try {
                    val outcome = writer.write(row, today().toString())
                    val saveFirst = mutex.withLock {
                        apply(row, outcome)
                        // A few edits of notes already shown: cache them before their rows go, so a kill in between
                        // never shows the old text. A long queue is saved every few writes instead.
                        row.bases.isNotEmpty() && currentRows().size < SHOW_FROM
                    }
                    if (saveFirst) saveCache()
                    mutex.withLock {
                        settle(row, outcome)
                        done++
                        if (writing != null) {
                            writing = LoadProgress(LoadPhase.WRITING, done, done + currentRows().count { it.seq !in failed })
                            publishProgress()
                        }
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    failed += row.seq
                    mutex.withLock { fail(row, e) }
                }
                if (done > 0 && done % SAVE_EVERY_WRITES == 0) saveCache()
            }
        } finally {
            inFlight = null
            writing = null
            publishProgress()
        }
        saveCache()
        if (failed.isEmpty()) {
            retryDelay = FIRST_RETRY
        } else {
            val wait = retryDelay
            retryDelay = minOf(retryDelay * 2, LAST_RETRY)
            retryJob = scope.launch {
                delay(wait)
                scope.launch { drain() }
            }
        }
        failed.isNotEmpty()
    }

    /** What the write did to the folder. */
    private fun apply(row: OutboxRow, outcome: WriteOutcome) {
        outcome.removed.forEach { path ->
            index.remove(path)
            decoded.remove(path)
            touched[path] = ++touches
        }
        (outcome.seen + listOfNotNull(outcome.written)).forEach { file ->
            index[file.path] = CachedNote(file.stamp.size, file.stamp.modified, file.text)
            touched[file.path] = ++touches
        }
        cacheDirty = true
        ids = null
        val name = outcome.written?.path?.substringAfter('/')
        if (name != null && name != row.name) MarkdownCodec.idFromFile(name).let { if (it != row.id) aliases[row.id] = it }
    }

    /** The row is done, unless it was edited while being written. */
    private fun settle(row: OutboxRow, outcome: WriteOutcome) {
        inFlight = null
        val written = outcome.written
        val name = written?.path?.substringAfter('/')
        val newId = if (name != null && name != row.name) MarkdownCodec.idFromFile(name) else null
        val now = outbox.get(row.seq) ?: return publishPending()
        if (now.rev == row.rev || (now.text == null && written == null)) {
            outbox.remove(row.seq)
        } else {
            // Edited while being written: the newer edit now stands on what was just written.
            val bases = listOfNotNull(written?.let { BaseFile(it.path, it.stamp.size, it.stamp.modified, it.text) })
            outbox.update(now.copy(id = newId ?: now.id, bases = bases, sent = emptyList(), attempts = 0, lastError = null))
        }
        publishPending()
    }

    private fun fail(row: OutboxRow, error: Exception) {
        inFlight = null
        val now = outbox.get(row.seq) ?: return
        if (now.text == null && now.bases.isEmpty() && now.sent.isEmpty()) {
            outbox.remove(row.seq)
        } else {
            outbox.update(now.copy(attempts = now.attempts + 1, lastError = error.message))
        }
        publishPending()
    }

    // ---- folder ----

    override suspend fun setFolder(treeUri: String?, label: String?): FolderChange = withContext(background) {
        val wanted = treeUri ?: VaultFiles.DEFAULT_ROOT
        val same = mutex.withLock {
            open()
            (wanted == root).also { if (it) files.setFolder(treeUri, label) }
        }
        if (same) {
            scope.launch { drain() }
            return@withContext FolderChange.Changed
        }
        var result: FolderChange? = null
        while (result == null) {
            val refused = scope.async { drain() }.await()
            result = mutex.withLock {
                val waiting = currentRows().size
                when {
                    waiting == 0 -> {
                        switch(treeUri, label)
                        FolderChange.Changed
                    }
                    refused -> FolderChange.Blocked(waiting)
                    else -> null // another edit arrived meanwhile
                }
            }
        }
        result
    }

    private suspend fun switch(treeUri: String?, label: String?) {
        files.setFolder(treeUri, label)
        val key = files.openRoot(allowFallback = false)
        root = if (outbox.rows.any { it.root == key }) key else files.openRoot(allowFallback = true)
        generation++
        index.clear()
        ids = null
        decoded.clear()
        touched.clear()
        aliases.clear()
        hasCache = false
        cacheDirty = false
        if (currentRows().isNotEmpty()) scheduleDrain()
    }

    /** Opens the root once, with the cache of it. A folder with changes waiting is never swapped for the app's own. */
    private suspend fun open() {
        if (root != null) return
        var key = files.openRoot(allowFallback = false)
        if (outbox.rows.none { it.root == key }) key = files.openRoot(allowFallback = true)
        root = key
        val saved = runCatching { cache.read()?.let { json.decodeFromString<CacheFile>(it) } }.getOrNull()
        if (saved != null && saved.format == CACHE_FORMAT && saved.root == key) {
            index.putAll(saved.notes)
            ids = null
            hasCache = true
        }
    }

    private suspend fun saveCache() = cacheMutex.withLock {
        val snapshot = mutex.withLock {
            val key = root
            if (!cacheDirty || key == null) return@withLock null
            cacheDirty = false
            CacheFile(CACHE_FORMAT, key, HashMap(index))
        } ?: return@withLock
        // Losing the cache loses nothing.
        runCatching { cache.write(json.encodeToString(CacheFile.serializer(), snapshot)) }
        Unit
    }

    // ---- import ----

    override suspend fun importIcs(text: String): Int = withContext(background) {
        try {
            IcsImporter.import(text, listEvents(), { done, total ->
                importing = LoadProgress(LoadPhase.IMPORTING, done, total)
                publishProgress()
            }) { saveEvent(it) }
        } finally {
            importing = null
            publishProgress()
        }
    }

    private fun publishProgress() {
        _progress.value = importing ?: reading ?: writing
    }

    private fun publishPending() {
        val rows = outbox.rows
        _pendingWrites.value = PendingWrites(rows.size + outbox.unreadable, rows.any { it.attempts > 0 })
    }

    private companion object {
        const val CACHE_FORMAT = 1
        const val PARALLEL_READS = 8
        const val SHOW_FROM = 10
        const val SAVE_EVERY = 200
        const val SAVE_EVERY_WRITES = 50
        val FIRST_RETRY = 2.seconds
        val LAST_RETRY = 30.seconds
    }
}
