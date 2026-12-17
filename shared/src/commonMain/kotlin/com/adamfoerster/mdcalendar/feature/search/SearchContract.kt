package com.adamfoerster.mdcalendar.feature.search

import com.adamfoerster.mdcalendar.core.domain.CalendarEvent
import com.adamfoerster.mdcalendar.core.domain.EventCategory

/** What the search shows: the hint, "nothing found" or the results. */
enum class SearchPhase { Idle, NoResults, Results }

data class SearchState(
    /** The text in the field, as typed (the results follow it after a short pause). */
    val query: String = "",
    /** The calendar the results are narrowed to, or null for all of them. */
    val filter: EventCategory? = null,
    val phase: SearchPhase = SearchPhase.Idle,
    val results: SearchResults = SearchResults(),
    /** The highlighted row of [visible] (desktop keyboard). */
    val activeIndex: Int = 0,
) {
    /** The rows on screen, in order: the upcoming ones, then the past ones, narrowed by [filter]. */
    val visible: List<SearchHit>
        get() = (results.upcoming + results.past).filter { filter == null || it.event.category == filter }
}

sealed interface SearchAction {
    /** The events to search; the shell feeds the ones the calendar already loaded. */
    data class SetEvents(val events: List<CalendarEvent>) : SearchAction

    /** The calendar names in the current language (they are searched too). */
    data class SetCategoryNames(val names: Map<EventCategory, String>) : SearchAction
    data class SetQuery(val text: String) : SearchAction
    data object Clear : SearchAction
    data class SetFilter(val category: EventCategory?) : SearchAction
    data class MoveActive(val delta: Int) : SearchAction
    data object OpenActive : SearchAction
    data class Open(val eventId: String) : SearchAction

    /** The clock moved on: search again for the same words, so the Upcoming/Past split and "Today" follow it. */
    data object Tick : SearchAction
}

/** One-off events; the shell decides how the event is shown on each form factor. */
sealed interface SearchUiEvent {
    data class Open(val event: CalendarEvent) : SearchUiEvent
}
