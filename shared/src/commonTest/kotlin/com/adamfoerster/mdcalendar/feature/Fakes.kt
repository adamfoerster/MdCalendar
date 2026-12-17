package com.adamfoerster.mdcalendar.feature

import com.adamfoerster.mdcalendar.core.domain.AppSettings
import com.adamfoerster.mdcalendar.core.domain.CalendarEvent
import com.adamfoerster.mdcalendar.core.domain.CalendarRepository
import kotlinx.coroutines.CompletableDeferred

class FakeCalendarRepository(initial: List<CalendarEvent> = emptyList()) : CalendarRepository {
    val stored = initial.toMutableList()
    var folder: Pair<String?, String?> = null to null
    var importResult = 0
    var failSave = false
    var imports = mutableListOf<String>()
    val noteCounts = mutableMapOf<String, Int?>()
    var importFails = false
    /** When set, countMarkdownNotes suspends until this is completed (a slow vault count). */
    var countGate: CompletableDeferred<Unit>? = null
    /** When set, setFolder throws it (a vanished SAF tree, a provider crash). */
    var setFolderFailure: Throwable? = null
    /** When set, countMarkdownNotes throws it. */
    var countFailure: Throwable? = null
    /** When set, deleteEvent throws it. */
    var deleteFailure: Throwable? = null
    /** When set, saveEvent returns the event under this id (the file was renamed). */
    var saveIdOverride: String? = null
    /** Every event that reached saveEvent, in order (also the ones that then failed). */
    val saveCalls = mutableListOf<CalendarEvent>()
    /** When set, saveEvent suspends on this after recording the call (a slow write: lets a test press Save twice). */
    var saveGate: CompletableDeferred<Unit>? = null
    /** When set, saveEvent throws it (use a CancellationException to check it is rethrown). */
    var saveFailure: Throwable? = null
    /** When set, listEvents throws it. */
    var listFailure: Throwable? = null
    /** When set, saveEvent throws for the events it matches (after recording the call). */
    var saveFailWhen: ((CalendarEvent) -> Boolean)? = null
    /** How many times listEvents was called. */
    var listCalls = 0

    override suspend fun activeFolderLabel(): String? = folder.second
    override suspend fun setFolder(treeUri: String?, label: String?) {
        setFolderFailure?.let { throw it }
        folder = treeUri to label
    }
    override suspend fun listEvents(): List<CalendarEvent> {
        listCalls++
        listFailure?.let { throw it }
        return stored.sortedBy { it.start }
    }
    override suspend fun saveEvent(event: CalendarEvent): CalendarEvent {
        saveCalls += event
        saveGate?.await()
        saveFailure?.let { throw it }
        if (saveFailWhen?.invoke(event) == true) error("rejected")
        if (failSave) error("disk full")
        val saved = event.copy(id = saveIdOverride ?: event.id.ifBlank { "ev-${stored.size + 1}" })
        stored.removeAll { it.id == saved.id }
        stored += saved
        return saved
    }
    override suspend fun deleteEvent(event: CalendarEvent) {
        deleteFailure?.let { throw it }
        stored.removeAll { it.id == event.id }
    }
    override suspend fun importIcs(text: String): Int {
        if (importFails) error("boom")
        imports += text
        return importResult
    }
    override suspend fun countMarkdownNotes(treeUri: String): Int? {
        countGate?.await()
        countFailure?.let { throw it }
        return noteCounts[treeUri]
    }
}

class FakeSettings(
    override var onboardingDone: Boolean = false,
    override var languageTag: String? = null,
    override var lastSeenVersion: String? = null,
) : AppSettings
