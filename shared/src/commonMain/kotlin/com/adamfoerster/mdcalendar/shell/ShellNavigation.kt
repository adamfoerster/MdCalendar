package com.adamfoerster.mdcalendar.shell

import com.adamfoerster.mdcalendar.core.domain.CalendarEvent
import com.adamfoerster.mdcalendar.core.presentation.FormFactor
import com.adamfoerster.mdcalendar.feature.calendar.CalendarAction
import com.adamfoerster.mdcalendar.feature.calendar.ViewMode

/** Phone tabs. [viewMode] is the calendar view a tab shows; Search is not a calendar view. */
enum class ShellTab(val viewMode: ViewMode?) {
    MONTH(ViewMode.MONTH),
    WEEK(ViewMode.WEEK),
    DAY(ViewMode.DAY),
    SEARCH(null),
}

/** Routes that sit on top of the shell. */
sealed interface ShellOverlay {
    data object Settings : ShellOverlay
}

data class ShellNav(
    val searchOpen: Boolean = false,
    val overlay: ShellOverlay? = null,
) {
    /** True while Back has something to close. */
    val canGoBack: Boolean get() = overlay != null || searchOpen
}

/** The tab/segment to highlight: Search while it is open, otherwise the one for the calendar view (also after `OpenDay`). */
fun selectedTab(nav: ShellNav, viewMode: ViewMode): ShellTab =
    if (nav.searchOpen) {
        ShellTab.SEARCH
    } else {
        when (viewMode) {
            ViewMode.MONTH -> ShellTab.MONTH
            ViewMode.WEEK -> ShellTab.WEEK
            ViewMode.DAY -> ShellTab.DAY
        }
    }

val ShellTab.showsNewEventButton: Boolean get() = this != ShellTab.SEARCH

/** What opening a search result does: an optional shell action, then the calendar action that shows the event. */
data class SearchRoute(val app: AppAction?, val calendar: CalendarAction)

/**
 * Phone: the event page covers Search, so Back returns to the results with their query and scroll.
 * Desktop: the modal closes and the Day view of the event's date shows it with the panel.
 */
fun routeSearchResult(form: FormFactor, event: CalendarEvent): SearchRoute = when (form) {
    FormFactor.PHONE -> SearchRoute(app = null, calendar = CalendarAction.OpenEvent(event))
    FormFactor.DESKTOP -> SearchRoute(app = AppAction.CloseSearch, calendar = CalendarAction.OpenEvent(event, event.start.date))
}

/** "/" opens search; with AltGr (reported as Ctrl+Alt, e.g. ABNT2) too, but not with Ctrl, Alt or Meta alone. */
fun isSearchShortcut(char: Char?, ctrl: Boolean, alt: Boolean, meta: Boolean): Boolean =
    char == '/' && !meta && ctrl == alt

/** The shortcut works only while nothing else has the keyboard: no search, settings, editor, import or delete question. */
fun acceptsSearchShortcut(
    nav: ShellNav,
    editorOpen: Boolean,
    importOpen: Boolean,
    deleteAsked: Boolean,
    editAsked: Boolean = false,
): Boolean = !nav.searchOpen && nav.overlay == null && !editorOpen && !importOpen && !deleteAsked && !editAsked
