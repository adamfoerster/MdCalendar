package com.adamfoerster.mdcalendar.feature.calendar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.adamfoerster.mdcalendar.core.data.markdown.IcsParser
import com.adamfoerster.mdcalendar.core.domain.CalendarEvent
import com.adamfoerster.mdcalendar.core.domain.CalendarRepository
import com.adamfoerster.mdcalendar.core.domain.CurrentTime
import com.adamfoerster.mdcalendar.core.domain.Today
import com.adamfoerster.mdcalendar.core.domain.datetime.minusMonths
import com.adamfoerster.mdcalendar.core.domain.datetime.plusDays
import com.adamfoerster.mdcalendar.core.domain.datetime.plusMonths
import kotlinx.coroutines.CancellationException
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

    init {
        refresh()
    }

    fun onAction(action: CalendarAction) {
        when (action) {
            CalendarAction.Refresh -> refresh()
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
                    it.copy(openEventId = action.event.id)
                } else {
                    it.copy(openEventId = action.event.id, selectedDay = day, cursor = day, viewMode = ViewMode.DAY)
                }
            }
            CalendarAction.CloseEvent -> _state.update { it.copy(openEventId = null) }
            is CalendarAction.AskDelete -> _state.update { it.copy(pendingDelete = action.event) }
            CalendarAction.DismissDelete -> _state.update { it.copy(pendingDelete = null) }
            CalendarAction.NewEvent -> _state.update {
                val day = it.dayInView
                it.copy(
                    editing = CalendarEvent(
                        id = "",
                        title = "",
                        start = LocalDateTime(day, LocalTime(9, 0)),
                        end = LocalDateTime(day, LocalTime(10, 0)),
                    ),
                )
            }
            is CalendarAction.EditEvent -> _state.update { it.copy(editing = action.event) }
            CalendarAction.DismissEditor -> _state.update { it.copy(editing = null) }
            is CalendarAction.SaveEvent -> save(action.event)
            is CalendarAction.DeleteEvent -> delete(action.event)
            is CalendarAction.ImportIcs -> import(action.text)
            is CalendarAction.SetFolder -> changeFolder(action.treeUri, action.label, CalendarUiEvent.FolderChanged)
            CalendarAction.UseDefaultFolder -> changeFolder(null, null, CalendarUiEvent.UsingDefaultFolder)
        }
    }

    /** Moves the cursor and the selected day together; the open event belongs to the old day, so it closes. */
    private fun moveCursor(move: (LocalDate) -> LocalDate) {
        _state.update { val c = move(it.cursor); it.copy(cursor = c, selectedDay = c, openEventId = null) }
    }

    private fun refresh() {
        viewModelScope.launch {
            val events = repository.listEvents()
            val label = repository.activeFolderLabel()
            _state.update { s ->
                // An open event that was deleted or renamed outside the app is gone.
                val open = s.openEventId?.takeIf { id -> events.any { it.id == id } }
                s.copy(events = events, folderLabel = label, openEventId = open)
            }
        }
    }

    private fun save(event: CalendarEvent) {
        viewModelScope.launch {
            try {
                val saved = repository.saveEvent(event)
                _state.update {
                    // The open event follows the id the repository gave it (the file may have been renamed).
                    val open = if (it.openEventId == event.id) saved.id else it.openEventId
                    it.copy(editing = null, openEventId = open)
                }
                refresh()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _events.send(CalendarUiEvent.SaveFailed)
            }
        }
    }

    private fun delete(event: CalendarEvent) {
        viewModelScope.launch {
            try {
                repository.deleteEvent(event)
                _state.update {
                    it.copy(
                        editing = null,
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

    private fun import(text: String?) {
        viewModelScope.launch {
            if (text == null) {
                _events.send(CalendarUiEvent.ReadFailed)
                return@launch
            }
            if (IcsParser.parse(text).events.isEmpty()) {
                _events.send(CalendarUiEvent.NoEventsInFile)
                return@launch
            }
            val imported = repository.importIcs(text)
            refresh()
            _events.send(if (imported > 0) CalendarUiEvent.Imported(imported) else CalendarUiEvent.AllAlreadyExist)
        }
    }

    private fun changeFolder(treeUri: String?, label: String?, done: CalendarUiEvent) {
        viewModelScope.launch {
            repository.setFolder(treeUri, label)
            refresh()
            _events.send(done)
        }
    }
}
