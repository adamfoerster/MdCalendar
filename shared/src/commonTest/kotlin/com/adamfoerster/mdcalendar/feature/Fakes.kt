package com.adamfoerster.mdcalendar.feature

import com.adamfoerster.mdcalendar.core.domain.AppSettings
import com.adamfoerster.mdcalendar.core.domain.CalendarEvent
import com.adamfoerster.mdcalendar.core.domain.CalendarRepository

class FakeCalendarRepository(initial: List<CalendarEvent> = emptyList()) : CalendarRepository {
    val stored = initial.toMutableList()
    var folder: Pair<String?, String?> = null to null
    var importResult = 0
    var failSave = false
    var imports = mutableListOf<String>()

    override suspend fun activeFolderLabel(): String? = folder.second
    override suspend fun setFolder(treeUri: String?, label: String?) { folder = treeUri to label }
    override suspend fun listEvents(): List<CalendarEvent> = stored.sortedBy { it.start }
    override suspend fun saveEvent(event: CalendarEvent): CalendarEvent {
        if (failSave) error("disk full")
        val saved = event.copy(id = event.id.ifBlank { "ev-${stored.size + 1}" })
        stored.removeAll { it.id == saved.id }
        stored += saved
        return saved
    }
    override suspend fun deleteEvent(event: CalendarEvent) { stored.removeAll { it.id == event.id } }
    override suspend fun importIcs(text: String): Int { imports += text; return importResult }
}

class FakeSettings(
    override var onboardingDone: Boolean = false,
    override var languageTag: String? = null,
    override var lastSeenVersion: String? = null,
) : AppSettings
