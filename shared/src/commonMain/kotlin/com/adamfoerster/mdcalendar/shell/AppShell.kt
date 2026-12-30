package com.adamfoerster.mdcalendar.shell

import com.adamfoerster.mdcalendar.core.presentation.FormFactor
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.statusBars
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import com.adamfoerster.mdcalendar.feature.calendar.ViewMode

/**
 * The stateless app shell. Phone: bottom tab bar + FAB. Desktop: sidebar + toolbar + search modal.
 * Screen features fill the slots; they do not restyle the shell.
 *
 * - [calendarContent]: phone, the page including its own top bar; desktop, the area under the toolbar.
 * - [toolbarLeading] and [sidebarContent]: desktop only.
 * - [status]: the progress strip, above the page (phone) or under the toolbar (desktop).
 * - [systemInsets]: phone only; the status bar the pages start below.
 * - [navigationInsets]: phone only; the navigation bar the tab bar grows over.
 * - [searchContent]: phone, the Search tab page; desktop, the body of the search modal (the shell draws the frame).
 * - [searchShortcutEnabled]: desktop only; while true, "/" calls `onSelectTab(SEARCH)`.
 */
@Composable
fun AppShell(
    formFactor: FormFactor,
    nav: ShellNav,
    viewMode: ViewMode,
    folderLabel: String?,
    snackbarHostState: SnackbarHostState,
    onSelectTab: (ShellTab) -> Unit,
    onNewEvent: () -> Unit,
    onImport: () -> Unit,
    onOpenSettings: () -> Unit,
    onCloseSearch: () -> Unit,
    toolbarLeading: @Composable RowScope.() -> Unit,
    sidebarContent: @Composable ColumnScope.() -> Unit = {},
    calendarContent: @Composable () -> Unit,
    searchContent: @Composable () -> Unit,
    systemInsets: WindowInsets = WindowInsets.statusBars,
    navigationInsets: WindowInsets = WindowInsets.navigationBars,
    searchShortcutEnabled: Boolean = true,
    status: @Composable () -> Unit = {},
) {
    when (formFactor) {
        FormFactor.PHONE -> PhoneShell(
            selected = selectedTab(nav, viewMode),
            snackbarHostState = snackbarHostState,
            onSelectTab = onSelectTab,
            onNewEvent = onNewEvent,
            systemInsets = systemInsets,
            navigationInsets = navigationInsets,
            page = { if (nav.searchOpen) searchContent() else calendarContent() },
            status = status,
        )
        FormFactor.DESKTOP -> DesktopShell(
            searchOpen = nav.searchOpen,
            viewMode = viewMode,
            folderLabel = folderLabel,
            snackbarHostState = snackbarHostState,
            onSelectTab = onSelectTab,
            onNewEvent = onNewEvent,
            onImport = onImport,
            onOpenSettings = onOpenSettings,
            onCloseSearch = onCloseSearch,
            toolbarLeading = toolbarLeading,
            sidebarContent = sidebarContent,
            calendarContent = calendarContent,
            searchContent = searchContent,
            searchShortcutEnabled = searchShortcutEnabled,
            status = status,
        )
    }
}
