package com.adamfoerster.mdcalendar.feature.calendar

import com.adamfoerster.mdcalendar.core.domain.CalendarEvent
import com.adamfoerster.mdcalendar.core.domain.EditScope
import com.adamfoerster.mdcalendar.core.domain.LoadProgress
import com.adamfoerster.mdcalendar.core.domain.PendingWrites
import com.adamfoerster.mdcalendar.core.domain.SeriesEdits
import com.adamfoerster.mdcalendar.core.domain.firstDate
import com.adamfoerster.mdcalendar.core.domain.occurrenceOn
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
    /** The open editor (an empty `original.id` = a new event), or null with the editor closed. */
    val editor: EditorState? = null,
    /** The id of the event shown on the Event screen (phone page / desktop panel), or null. */
    val openEventId: String? = null,
    /** The event waiting for the user to confirm its deletion, or null. */
    val pendingDelete: CalendarEvent? = null,
    /** Nome da pasta ativa; null = pasta padrão do app. */
    val folderLabel: String? = null,
    /** First weekday of the month grid; Sunday until it becomes a setting. */
    val firstDayOfWeek: DayOfWeek = DayOfWeek.SUNDAY,
    /** Hora do dia atual (linha "agora" da semana); atualizada por [CalendarAction.Tick]. Null = desconhecida. */
    val now: LocalTime? = null,
    /** The rule date of the open occurrence, when the open note is a series. */
    val openOccurrence: LocalDate? = null,
    /** The occurrence waiting for the user to say what an edit applies to, or null. */
    val pendingEdit: CalendarEvent? = null,
    /** The long job of the repository, or null. */
    val progress: LoadProgress? = null,
    val pendingWrites: PendingWrites = PendingWrites(0, failing = false),
) {
    /** O dia mostrado na visão "Dia". */
    val dayInView: LocalDate get() = selectedDay ?: cursor

    /** The note of the event shown on the Event screen: the one in [events] with [openEventId]. */
    val openNote: CalendarEvent? get() = openEventId?.let { id -> events.firstOrNull { it.id == id } }

    /**
     * What the Event screen shows: the open occurrence of a series (its first visible one when that date is not there),
     * or the note itself. Never an excluded date.
     */
    val openEvent: CalendarEvent?
        get() {
            val note = openNote ?: return null
            if (note.recurrence == null) return note
            return openOccurrence?.let { occurrenceOn(note, it) } ?: firstDate(note)?.let { occurrenceOn(note, it) }
        }

    /** "This and following" is offered for [event] only when a date of its series comes before it. */
    fun offersFollowing(event: CalendarEvent): Boolean {
        val note = events.firstOrNull { it.id == event.id } ?: event
        val date = event.occurrence ?: firstDate(note) ?: return false
        return SeriesEdits.hasEarlierOccurrence(note, date)
    }
}

/** The event editor: the form, what is wrong with it and which of its overlays are open. */
data class EditorState(
    val original: CalendarEvent,
    val form: EventForm,
    val errors: Set<EditorError> = emptySet(),
    /** The date field whose picker is open, or null. */
    val picker: DateField? = null,
    /** The "discard changes?" question is showing. */
    val confirmDiscard: Boolean = false,
    /** A save is running: further saves are ignored until it ends. */
    val saving: Boolean = false,
    /** What saving changes in a series; null for any other event. */
    val scope: EditScope? = null,
    /** The series note being edited, or null. */
    val series: CalendarEvent? = null,
    /** The occurrence Edit was pressed on, or null. */
    val occurrence: CalendarEvent? = null,
) {
    val isNew: Boolean get() = original.id.isEmpty()

    /** What the editor's Delete button deletes. */
    val deleteTarget: CalendarEvent get() = occurrence ?: original

    /** The form differs from the one the event produces. */
    val dirty: Boolean get() = form != EventForm.from(original)
}

sealed interface CalendarAction {
    data object Refresh : CalendarAction

    /** The periodic look at the folder: silent, and skipped with the editor open or a read running. */
    data object Sync : CalendarAction

    /** The app came to the front or is leaving it: write what is waiting. */
    data object Flush : CalendarAction
    data object PreviousMonth : CalendarAction
    data object NextMonth : CalendarAction
    data object PreviousWeek : CalendarAction
    data object NextWeek : CalendarAction
    data object PreviousDay : CalendarAction
    data object NextDay : CalendarAction

    /** O relógio andou (a cada minuto, pelo shell): atualiza `today` e `now`. */
    data object Tick : CalendarAction
    data object GoToToday : CalendarAction
    data class SetViewMode(val mode: ViewMode) : CalendarAction

    /** Toque num dia da visão mensal: seleciona, centraliza o cursor e abre a visão "Dia". */
    data class OpenDay(val date: LocalDate) : CalendarAction

    /** Toque num dia da grade mensal: seleciona o dia (e leva o mês dele para a tela) sem trocar de visão. */
    data class SelectDay(val date: LocalDate) : CalendarAction
    data object NewEvent : CalendarAction
    data class EditEvent(val event: CalendarEvent, val scope: EditScope? = null) : CalendarAction

    /** Closes the "what to edit?" question. */
    data object DismissEdit : CalendarAction

    /** Opens the Event screen; with [day] (desktop Month/Week taps) it also switches to Day on that date. */
    data class OpenEvent(val event: CalendarEvent, val day: LocalDate? = null) : CalendarAction
    data object CloseEvent : CalendarAction

    /** Asks for confirmation before deleting; [DeleteEvent] is the confirmed delete. */
    data class AskDelete(val event: CalendarEvent) : CalendarAction
    data object DismissDelete : CalendarAction

    /** The user changed a field of the open editor. */
    data class EditorEdit(val edit: FormEdit) : CalendarAction
    data class OpenDatePicker(val field: DateField) : CalendarAction
    data class PickDate(val date: LocalDate) : CalendarAction
    data object DismissDatePicker : CalendarAction
    data object SaveEditor : CalendarAction

    /** The X, Cancel or scrim: closes at once when nothing changed, otherwise asks first. */
    data object RequestCloseEditor : CalendarAction

    /** System Back or Esc: closes the picker, then the question, then the editor. */
    data object EditorBack : CalendarAction
    data object KeepEditing : CalendarAction
    data object DiscardChanges : CalendarAction
    data class DeleteEvent(val event: CalendarEvent, val scope: EditScope? = null) : CalendarAction

    data class SetFolder(val treeUri: String, val label: String) : CalendarAction
    data object UseDefaultFolder : CalendarAction
}

/** Eventos pontuais; o texto vem do `Root`, que conhece o idioma (o ViewModel nunca lê `Strings`). */
sealed interface CalendarUiEvent {
    data object FolderChanged : CalendarUiEvent
    data object UsingDefaultFolder : CalendarUiEvent
    data object SaveFailed : CalendarUiEvent
    data object Deleted : CalendarUiEvent
    data object DeleteFailed : CalendarUiEvent
    data object Created : CalendarUiEvent
    data object LoadFailed : CalendarUiEvent
    data class FolderChangeBlocked(val waiting: Int) : CalendarUiEvent
}
