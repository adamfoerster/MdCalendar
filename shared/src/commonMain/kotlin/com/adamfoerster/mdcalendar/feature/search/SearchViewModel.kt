package com.adamfoerster.mdcalendar.feature.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.adamfoerster.mdcalendar.core.domain.CalendarEvent
import com.adamfoerster.mdcalendar.core.domain.CurrentTime
import com.adamfoerster.mdcalendar.core.domain.EventCategory
import com.adamfoerster.mdcalendar.core.domain.Today
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.datetime.LocalDateTime

private const val DEBOUNCE_MILLIS = 150L

/**
 * Filters the events it is fed (the ones the calendar already loaded): it never reads the vault itself.
 * The text in the field updates at once; the results follow after [DEBOUNCE_MILLIS] and are computed on [compute].
 */
class SearchViewModel(
    private val today: Today,
    private val currentTime: CurrentTime,
    private val compute: CoroutineDispatcher = Dispatchers.Default,
) : ViewModel() {

    private val _state = MutableStateFlow(SearchState())
    val state: StateFlow<SearchState> = _state.asStateFlow()

    private val _events = Channel<SearchUiEvent>(Channel.BUFFERED)
    val events: Flow<SearchUiEvent> = _events.receiveAsFlow()

    private var allEvents: List<CalendarEvent> = emptyList()
    private var categoryNames: Map<EventCategory, String> = emptyMap()

    /** The words of the newest search, started or landed: a change of events or names searches for them again. */
    private var appliedTerms: List<String> = emptyList()
    private var pause: Job? = null

    /** Bumped by every recompute: only the newest one may land. */
    private var generation = 0

    fun onAction(action: SearchAction) {
        when (action) {
            is SearchAction.SetEvents -> {
                allEvents = action.events
                recompute(appliedTerms, resetActive = false)
            }
            is SearchAction.SetCategoryNames -> {
                categoryNames = action.names
                recompute(appliedTerms, resetActive = false)
            }
            is SearchAction.SetQuery -> setQuery(action.text)
            SearchAction.Tick -> recompute(appliedTerms, resetActive = false)
            SearchAction.Clear -> clear()
            is SearchAction.SetFilter -> _state.update { it.copy(filter = action.category, activeIndex = 0) }
            is SearchAction.MoveActive -> _state.update {
                it.copy(activeIndex = (it.activeIndex + action.delta).coerceIn(0, maxOf(0, it.visible.lastIndex)))
            }
            SearchAction.OpenActive -> state.value.let { s -> s.visible.getOrNull(s.activeIndex)?.let(::open) }
            is SearchAction.Open -> state.value.visible.firstOrNull { it.event.id == action.eventId }?.let(::open)
        }
    }

    private fun open(hit: SearchHit) {
        _events.trySend(SearchUiEvent.Open(hit.event))
    }

    private fun setQuery(text: String) {
        _state.update { it.copy(query = text) }
        pause?.cancel()
        pause = viewModelScope.launch {
            delay(DEBOUNCE_MILLIS)
            recompute(parseQuery(text), resetActive = true)
        }
    }

    private fun clear() {
        pause?.cancel()
        generation++
        appliedTerms = emptyList()
        _state.value = SearchState()
    }

    /** Searches again, off the main thread; [resetActive] goes back to the first row, otherwise the row is kept inside the list. */
    private fun recompute(terms: List<String>, resetActive: Boolean) {
        val mine = ++generation
        appliedTerms = terms
        val searched = allEvents
        val names = categoryNames
        val now = LocalDateTime(today(), currentTime())
        viewModelScope.launch {
            val results = withContext(compute) { searchEvents(searched, terms, names, now) }
            if (mine == generation) land(terms, results, resetActive)
        }
    }

    private fun land(terms: List<String>, results: SearchResults, resetActive: Boolean) {
        _state.update { s ->
            val filter = s.filter?.takeIf { it in results.counts }
            val phase = when {
                terms.isEmpty() -> SearchPhase.Idle
                results.total == 0 -> SearchPhase.NoResults
                else -> SearchPhase.Results
            }
            val next = s.copy(filter = filter, phase = phase, results = results)
            val keep = if (resetActive || filter != s.filter) 0 else s.activeIndex
            next.copy(activeIndex = keep.coerceIn(0, maxOf(0, next.visible.lastIndex)))
        }
    }
}
