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
            CalendarAction.PreviousMonth -> _state.update { val c = it.cursor.minusMonths(1); it.copy(cursor = c, selectedDay = c) }
            CalendarAction.NextMonth -> _state.update { val c = it.cursor.plusMonths(1); it.copy(cursor = c, selectedDay = c) }
            CalendarAction.PreviousWeek -> _state.update { val c = it.cursor.plusDays(-7); it.copy(cursor = c, selectedDay = c) }
            CalendarAction.NextWeek -> _state.update { val c = it.cursor.plusDays(7); it.copy(cursor = c, selectedDay = c) }
            CalendarAction.Tick -> _state.update { it.copy(today = today(), now = currentTime()) }
            is CalendarAction.SelectDay -> _state.update { it.copy(selectedDay = action.date, cursor = action.date) }
            CalendarAction.GoToToday -> _state.update {
                val now = today()
                it.copy(today = now, cursor = now, selectedDay = now)
            }
            is CalendarAction.SetViewMode -> _state.update { it.copy(viewMode = action.mode) }
            is CalendarAction.OpenDay -> _state.update {
                it.copy(selectedDay = action.date, cursor = action.date, viewMode = ViewMode.DAY)
            }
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

    private fun refresh() {
        viewModelScope.launch {
            val events = repository.listEvents()
            val label = repository.activeFolderLabel()
            _state.update { it.copy(events = events, folderLabel = label) }
        }
    }

    private fun save(event: CalendarEvent) {
        viewModelScope.launch {
            try {
                repository.saveEvent(event)
                _state.update { it.copy(editing = null) }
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
            repository.deleteEvent(event)
            _state.update { it.copy(editing = null) }
            refresh()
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
