package com.adamfoerster.mdcalendar.shell

import com.adamfoerster.mdcalendar.feature.calendar.ViewMode

enum class FormFactor { PHONE, DESKTOP }

/** The layout comes from the window size, not the platform: a wide, tall window gets the sidebar shell. */
fun formFactorFor(widthDp: Int, heightDp: Int): FormFactor =
    if (widthDp >= 840 && heightDp >= 480) FormFactor.DESKTOP else FormFactor.PHONE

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
