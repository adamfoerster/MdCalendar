package com.mdcalendar.shared

import com.mdcalendar.shared.model.CalendarEvent
import kotlinx.coroutines.flow.Flow

/**
 * Contrato de persistência do calendário. Os eventos são armazenados como
 * arquivos Markdown legíveis. Pode ser uma pasta escolhida pelo usuário via
 * SAF (Android) ou uma pasta padrão dentro do app.
 */
interface CalendarRepository {
    /** Nome exibido da pasta ativa, ou null se usa a pasta padrão do app. */
    suspend fun activeFolderLabel(): String?

    /**
     * Define a pasta de trabalho.
     * @param treeUri URI da pasta escolhida via SAF; null volta para a pasta padrão.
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
}

/** Resultado da importação de .ics. */
data class IcsImportResult(
    val imported: Int,
    val skipped: Int,
    val errors: List<String>,
)