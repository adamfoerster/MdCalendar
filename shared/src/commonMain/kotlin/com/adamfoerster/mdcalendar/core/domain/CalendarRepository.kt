package com.adamfoerster.mdcalendar.core.domain

/**
 * Contrato de persistência do calendário. Os eventos são armazenados como arquivos Markdown legíveis,
 * numa pasta escolhida pelo usuário (SAF no Android) ou numa pasta padrão dentro do app.
 */
interface CalendarRepository {
    /** Nome exibido da pasta ativa, ou null se usa a pasta padrão do app. */
    suspend fun activeFolderLabel(): String?

    /**
     * Define a pasta de trabalho.
     * @param treeUri URI da pasta escolhida; null volta para a pasta padrão.
     */
    suspend fun setFolder(treeUri: String?, label: String?)

    /** Lista todos os eventos, ordenados por início. */
    suspend fun listEvents(): List<CalendarEvent>

    /** Salva (cria ou atualiza) um evento; retorna o evento com id final. */
    suspend fun saveEvent(event: CalendarEvent): CalendarEvent

    /** Exclui o evento pelo id. */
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
