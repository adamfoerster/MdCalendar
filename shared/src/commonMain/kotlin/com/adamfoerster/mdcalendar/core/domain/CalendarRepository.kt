package com.adamfoerster.mdcalendar.core.domain

import kotlinx.coroutines.flow.StateFlow

/**
 * Contrato de persistência do calendário. Os eventos são armazenados como arquivos Markdown legíveis,
 * numa pasta escolhida pelo usuário (SAF no Android) ou numa pasta padrão dentro do app.
 */
interface CalendarRepository {
    /** The long job under way, or null. */
    val progress: StateFlow<LoadProgress?>

    /** The edits accepted and not yet on disk. */
    val pendingWrites: StateFlow<PendingWrites>

    /** What is known without looking at the folder (the cache and the pending edits), or null when there is nothing yet. */
    suspend fun cachedEvents(): List<CalendarEvent>?

    /** Writes the pending edits now; returns when each was tried. */
    suspend fun flush()

    /** Nome exibido da pasta ativa, ou null se usa a pasta padrão do app. */
    suspend fun activeFolderLabel(): String?

    /**
     * Define a pasta de trabalho.
     * Pending edits are written to the current folder first; while it refuses one, the folder does not change.
     *
     * @param treeUri URI da pasta escolhida; null volta para a pasta padrão.
     */
    suspend fun setFolder(treeUri: String?, label: String?): FolderChange

    /** Lista todos os eventos, ordenados por início. */
    suspend fun listEvents(): List<CalendarEvent>

    /**
     * Saves (creates or updates) an event and returns it with its final id. Returning means the edit was **accepted**:
     * it is kept and will be written, but may not be on disk yet.
     */
    suspend fun saveEvent(event: CalendarEvent): CalendarEvent

    /** Deletes the event by id. Like [saveEvent], returning means accepted. */
    suspend fun deleteEvent(event: CalendarEvent)

    /** Importa eventos de um conteúdo iCalendar (.ics); retorna quantos foram importados. */
    suspend fun importIcs(text: String): Int

    /**
     * Counts the `*.md` files under [treeUri], recursively, skipping folders whose name starts with `.`.
     * Returns null when the folder is missing or cannot be listed. Never throws, never writes and never
     * changes the active folder.
     */
    suspend fun countMarkdownNotes(treeUri: String): Int?
}
