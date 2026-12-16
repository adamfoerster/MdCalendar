package com.adamfoerster.mdcalendar.feature.calendar

import com.adamfoerster.mdcalendar.core.domain.CalendarEvent
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

enum class ViewMode { MONTH, WEEK, DAY }

data class CalendarState(
    val today: LocalDate,
    val cursor: LocalDate,
    val selectedDay: LocalDate? = null,
    val viewMode: ViewMode = ViewMode.MONTH,
    val events: List<CalendarEvent> = emptyList(),
    /** O evento aberto no editor (id vazio = novo), ou null com o editor fechado. */
    val editing: CalendarEvent? = null,
    /** Nome da pasta ativa; null = pasta padrão do app. */
    val folderLabel: String? = null,
    /** First weekday of the month grid; Sunday until it becomes a setting. */
    val firstDayOfWeek: DayOfWeek = DayOfWeek.SUNDAY,
    /** Hora do dia atual (linha "agora" da semana); atualizada por [CalendarAction.Tick]. Null = desconhecida. */
    val now: LocalTime? = null,
) {
    /** O dia mostrado na visão "Dia". */
    val dayInView: LocalDate get() = selectedDay ?: cursor
}

sealed interface CalendarAction {
    data object Refresh : CalendarAction
    data object PreviousMonth : CalendarAction
    data object NextMonth : CalendarAction
    data object PreviousWeek : CalendarAction
    data object NextWeek : CalendarAction

    /** O relógio andou (a cada minuto, pelo shell): atualiza `today` e `now`. */
    data object Tick : CalendarAction
    data object GoToToday : CalendarAction
    data class SetViewMode(val mode: ViewMode) : CalendarAction

    /** Toque num dia da visão mensal: seleciona, centraliza o cursor e abre a visão "Dia". */
    data class OpenDay(val date: LocalDate) : CalendarAction

    /** Toque num dia da grade mensal: seleciona o dia (e leva o mês dele para a tela) sem trocar de visão. */
    data class SelectDay(val date: LocalDate) : CalendarAction
    data object NewEvent : CalendarAction
    data class EditEvent(val event: CalendarEvent) : CalendarAction
    data object DismissEditor : CalendarAction
    data class SaveEvent(val event: CalendarEvent) : CalendarAction
    data class DeleteEvent(val event: CalendarEvent) : CalendarAction

    /** Texto do .ics escolhido, ou null se o arquivo não pôde ser lido. */
    data class ImportIcs(val text: String?) : CalendarAction
    data class SetFolder(val treeUri: String, val label: String) : CalendarAction
    data object UseDefaultFolder : CalendarAction
}

/** Eventos pontuais; o texto vem do `Root`, que conhece o idioma (o ViewModel nunca lê `Strings`). */
sealed interface CalendarUiEvent {
    data class Imported(val count: Int) : CalendarUiEvent
    data object AllAlreadyExist : CalendarUiEvent
    data object NoEventsInFile : CalendarUiEvent
    data object ReadFailed : CalendarUiEvent
    data object FolderChanged : CalendarUiEvent
    data object UsingDefaultFolder : CalendarUiEvent
    data object SaveFailed : CalendarUiEvent
}
