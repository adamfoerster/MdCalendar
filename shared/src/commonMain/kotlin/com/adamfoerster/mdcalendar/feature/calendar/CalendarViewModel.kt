package com.adamfoerster.mdcalendar.feature.calendar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.adamfoerster.mdcalendar.core.domain.CalendarEvent
import com.adamfoerster.mdcalendar.core.domain.CalendarRepository
import com.adamfoerster.mdcalendar.core.domain.CurrentTime
import com.adamfoerster.mdcalendar.core.domain.EditScope
import com.adamfoerster.mdcalendar.core.domain.FolderChange
import com.adamfoerster.mdcalendar.core.domain.SeriesEdits
import com.adamfoerster.mdcalendar.core.domain.firstDate
import com.adamfoerster.mdcalendar.core.domain.occurrenceOn
import com.adamfoerster.mdcalendar.core.domain.Today
import com.adamfoerster.mdcalendar.core.domain.datetime.minusMonths
import com.adamfoerster.mdcalendar.core.domain.datetime.plusDays
import com.adamfoerster.mdcalendar.core.domain.datetime.plusMonths
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime

class CalendarViewModel(
    private val repository: CalendarRepository,
    private val today: Today,
    private val currentTime: CurrentTime,
) : ViewModel() {

    private val _state = MutableStateFlow(CalendarState(today = today(), cursor = today(), now = currentTime()))
    val state: StateFlow<CalendarState> = _state.asStateFlow()

    private val _events = Channel<CalendarUiEvent>(Channel.BUFFERED)
    val events: Flow<CalendarUiEvent> = _events.receiveAsFlow()

    private var reading: Job? = null

    init {
        viewModelScope.launch { repository.progress.collect { p -> _state.update { it.copy(progress = p) } } }
        viewModelScope.launch {
            var waiting = 0
            repository.pendingWrites.collect { pending ->
                _state.update { it.copy(pendingWrites = pending) }
                // Written: the folder now says what the files are called.
                val emptied = waiting > 0 && pending.count == 0
                waiting = pending.count
                if (emptied) refresh(silent = true)
            }
        }
        refresh()
    }

    fun onAction(action: CalendarAction) {
        when (action) {
            CalendarAction.Refresh -> refresh()
            CalendarAction.Sync -> if (_state.value.editor == null && reading?.isActive != true) refresh(silent = true)
            CalendarAction.Flush -> viewModelScope.launch { repository.flush() }
            CalendarAction.PreviousMonth -> moveCursor { it.minusMonths(1) }
            CalendarAction.NextMonth -> moveCursor { it.plusMonths(1) }
            CalendarAction.PreviousWeek -> moveCursor { it.plusDays(-7) }
            CalendarAction.NextWeek -> moveCursor { it.plusDays(7) }
            CalendarAction.PreviousDay -> _state.update { val c = it.dayInView.plusDays(-1); it.copy(cursor = c, selectedDay = c, openEventId = null) }
            CalendarAction.NextDay -> _state.update { val c = it.dayInView.plusDays(1); it.copy(cursor = c, selectedDay = c, openEventId = null) }
            CalendarAction.Tick -> _state.update { it.copy(today = today(), now = currentTime()) }
            is CalendarAction.SelectDay -> _state.update { it.copy(selectedDay = action.date, cursor = action.date, openEventId = null) }
            CalendarAction.GoToToday -> _state.update {
                val now = today()
                it.copy(today = now, cursor = now, selectedDay = now, openEventId = null)
            }
            is CalendarAction.SetViewMode -> _state.update { it.copy(viewMode = action.mode, openEventId = null) }
            is CalendarAction.OpenDay -> _state.update {
                it.copy(selectedDay = action.date, cursor = action.date, viewMode = ViewMode.DAY, openEventId = null)
            }
            is CalendarAction.OpenEvent -> _state.update {
                val day = action.day
                if (day == null) {
                    it.copy(openEventId = action.event.id, openOccurrence = action.event.occurrence)
                } else {
                    it.copy(openEventId = action.event.id, openOccurrence = action.event.occurrence, selectedDay = day, cursor = day, viewMode = ViewMode.DAY)
                }
            }
            CalendarAction.CloseEvent -> _state.update { it.copy(openEventId = null) }
            is CalendarAction.AskDelete -> _state.update { it.copy(pendingDelete = action.event) }
            CalendarAction.DismissDelete -> _state.update { it.copy(pendingDelete = null) }
            CalendarAction.NewEvent -> _state.update {
                val day = it.dayInView
                it.copy(
                    editor = editorFor(
                        CalendarEvent(
                            id = "",
                            title = "",
                            start = LocalDateTime(day, LocalTime(9, 0)),
                            end = LocalDateTime(day, LocalTime(10, 0)),
                        ),
                    ),
                )
            }
            is CalendarAction.EditEvent -> edit(action.event, action.scope)
            CalendarAction.DismissEdit -> _state.update { it.copy(pendingEdit = null) }
            is CalendarAction.EditorEdit -> editForm(action.edit)
            is CalendarAction.OpenDatePicker -> updateEditor { it.copy(picker = action.field) }
            is CalendarAction.PickDate -> pickDate(action.date)
            CalendarAction.DismissDatePicker -> updateEditor { it.copy(picker = null) }
            CalendarAction.SaveEditor -> saveEditor()
            CalendarAction.RequestCloseEditor -> requestClose()
            CalendarAction.EditorBack -> editorBack()
            CalendarAction.KeepEditing -> updateEditor { it.copy(confirmDiscard = false) }
            CalendarAction.DiscardChanges -> _state.update { it.copy(editor = null) }
            is CalendarAction.DeleteEvent -> delete(action.event, action.scope)
            is CalendarAction.SetFolder -> changeFolder(action.treeUri, action.label, CalendarUiEvent.FolderChanged)
            CalendarAction.UseDefaultFolder -> changeFolder(null, null, CalendarUiEvent.UsingDefaultFolder)
        }
    }

    /** Moves the cursor and the selected day together; the open event belongs to the old day, so it closes. */
    private fun moveCursor(move: (LocalDate) -> LocalDate) {
        _state.update { val c = move(it.cursor); it.copy(cursor = c, selectedDay = c, openEventId = null) }
    }

    /**
     * Shows what is already known, then reads the folder. A failure keeps the events shown and, unless [silent], says so
     * instead of crashing.
     */
    private fun refresh(silent: Boolean = false) {
        reading = viewModelScope.launch {
            try {
                if (!silent) repository.cachedEvents()?.let { show(it, repository.activeFolderLabel()) }
                val events = repository.listEvents()
                show(events, repository.activeFolderLabel())
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                if (!silent) _events.send(CalendarUiEvent.LoadFailed)
            }
        }
    }

    private fun show(events: List<CalendarEvent>, label: String?) {
        _state.update { s ->
            // An open event that was deleted or renamed outside the app is gone.
            // So is an open date its series no longer has.
            val date = s.openOccurrence
            val open = s.openEventId?.takeIf { id ->
                val note = events.firstOrNull { it.id == id }
                note != null && (date == null || note.recurrence == null || occurrenceOn(note, date) != null)
            }
            s.copy(events = events, folderLabel = label, openEventId = open)
        }
    }

    private fun editorFor(event: CalendarEvent) = EditorState(original = event, form = EventForm.from(event))

    /** A series asks what to change first; [scope] is the answer. */
    private fun edit(event: CalendarEvent, scope: EditScope?) {
        _state.update { s ->
            val note = s.events.firstOrNull { it.id == event.id } ?: event.copy(occurrence = null)
            if (note.recurrence == null) return@update s.copy(editor = editorFor(event), pendingEdit = null)
            if (scope == null) return@update s.copy(pendingEdit = event)
            val date = event.occurrence ?: firstDate(note)
            val applied = if (scope == EditScope.FOLLOWING && date != null && !SeriesEdits.hasEarlierOccurrence(note, date)) {
                EditScope.ALL
            } else {
                scope
            }
            val picked = date?.let { occurrenceOn(note, it) }
            val original = when (applied) {
                // One date, or from one date on, needs a date the series really has.
                EditScope.THIS -> picked?.copy(recurrence = null, exDates = emptySet())
                EditScope.FOLLOWING -> picked
                EditScope.ALL -> note
            } ?: return@update s.copy(pendingEdit = null)
            s.copy(
                pendingEdit = null,
                editor = editorFor(original).copy(scope = applied, series = note, occurrence = picked),
            )
        }
    }

    private fun updateEditor(change: (EditorState) -> EditorState) {
        _state.update { s -> s.editor?.let { s.copy(editor = change(it)) } ?: s }
    }

    /** Applies [edit] and forgets the errors the new form no longer has. */
    private fun applyEdit(editor: EditorState, edit: FormEdit): EditorState {
        val form = editor.form.apply(edit)
        return editor.copy(form = form, errors = editor.errors.intersect(validate(form)))
    }

    private fun editForm(edit: FormEdit) = updateEditor { applyEdit(it, edit) }

    private fun pickDate(date: LocalDate) = updateEditor { editor ->
        val edit = when (editor.picker) {
            DateField.START -> FormEdit.StartDate(date)
            DateField.END -> FormEdit.EndDate(date)
            DateField.UNTIL -> FormEdit.Until(date)
            null -> return@updateEditor editor
        }
        applyEdit(editor, edit).copy(picker = null)
    }

    private fun requestClose() = _state.update { s ->
        val editor = s.editor ?: return@update s
        if (editor.dirty) s.copy(editor = editor.copy(confirmDiscard = true)) else s.copy(editor = null)
    }

    /** Back closes the picker, then the discard question, then the editor itself (asking first when it is dirty). */
    private fun editorBack() {
        val editor = _state.value.editor ?: return
        when {
            editor.picker != null -> updateEditor { it.copy(picker = null) }
            editor.confirmDiscard -> updateEditor { it.copy(confirmDiscard = false) }
            else -> requestClose()
        }
    }

    private fun saveEditor() {
        if (_state.value.editor?.saving != false) return
        // A start time still being typed counts: commit it first.
        updateEditor { applyEdit(it, FormEdit.CommitStartTime) }
        val editor = _state.value.editor ?: return
        val errors = validate(editor.form)
        if (errors.isNotEmpty()) {
            updateEditor { it.copy(errors = errors) }
            return
        }
        updateEditor { it.copy(errors = emptySet(), saving = true) }
        save(toEvent(editor.original, editor.form), editor)
    }

    private fun save(event: CalendarEvent, editor: EditorState) {
        val isNew = editor.isNew
        viewModelScope.launch {
            try {
                val series = editor.series
                val date = editor.occurrence?.occurrence
                // Without its rule date, "this" or "following" must fail: saving [event] would overwrite the series.
                val saved = when (editor.scope) {
                    EditScope.THIS -> SeriesEdits.detach(repository, checkNotNull(series), checkNotNull(date), event)
                    EditScope.FOLLOWING -> SeriesEdits.split(repository, checkNotNull(series), checkNotNull(date), event)
                    EditScope.ALL, null -> repository.saveEvent(event)
                }
                _state.update { s ->
                    // The open event follows the id the repository gave it (the file may have been renamed).
                    val wasOpen = s.openEventId == event.id
                    val open = if (wasOpen) saved.id else s.openEventId
                    val day = s.openOccurrence?.takeIf { day ->
                        if (editor.scope == EditScope.ALL) occurrenceOn(saved, day) != null else editor.scope == null
                    }
                    val closed = s.copy(editor = null, openEventId = open, openOccurrence = if (wasOpen) day else s.openOccurrence)
                    // A new event shows its own day, in the view the user is in.
                    if (isNew) closed.copy(cursor = saved.start.date, selectedDay = saved.start.date) else closed
                }
                refresh()
                if (isNew) _events.send(CalendarUiEvent.Created)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                updateEditor { it.copy(saving = false) }
                _events.send(CalendarUiEvent.SaveFailed)
            }
        }
    }

    private fun delete(event: CalendarEvent, scope: EditScope?) {
        viewModelScope.launch {
            try {
                val note = _state.value.events.firstOrNull { it.id == event.id } ?: event.copy(occurrence = null)
                val date = event.occurrence ?: firstDate(note) ?: event.start.date
                when {
                    note.recurrence == null -> repository.deleteEvent(event)
                    scope == EditScope.THIS -> SeriesEdits.skip(repository, note, date)
                    scope == EditScope.FOLLOWING -> SeriesEdits.endBefore(repository, note, date)
                    else -> repository.deleteEvent(note)
                }
                _state.update {
                    it.copy(
                        editor = null,
                        pendingDelete = null,
                        openEventId = it.openEventId?.takeIf { id -> id != event.id },
                    )
                }
                refresh()
                _events.send(CalendarUiEvent.Deleted)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _state.update { it.copy(pendingDelete = null) }
                _events.send(CalendarUiEvent.DeleteFailed)
            }
        }
    }

    private fun changeFolder(treeUri: String?, label: String?, done: CalendarUiEvent) {
        viewModelScope.launch {
            when (val change = repository.setFolder(treeUri, label)) {
                is FolderChange.Blocked -> _events.send(CalendarUiEvent.FolderChangeBlocked(change.waiting))
                FolderChange.Changed -> {
                    // The old folder's events go at once, and a read of it still running is dropped.
                    reading?.cancel()
                    _state.update { it.copy(events = emptyList(), openEventId = null, folderLabel = label) }
                    refresh()
                    _events.send(done)
                }
            }
        }
    }
}
