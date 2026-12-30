package com.adamfoerster.mdcalendar.shell

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.adamfoerster.mdcalendar.core.designsystem.MdElevation
import com.adamfoerster.mdcalendar.core.designsystem.MdIcons
import com.adamfoerster.mdcalendar.core.designsystem.MdShellDimens
import com.adamfoerster.mdcalendar.core.designsystem.MdTheme
import com.adamfoerster.mdcalendar.core.designsystem.components.MdTab
import com.adamfoerster.mdcalendar.core.designsystem.components.MdTabBar
import com.adamfoerster.mdcalendar.core.i18n.strings

/** Phone: the page, a bottom tab bar (Month / Week / Day / Search) and the "New event" FAB. */
@Composable
internal fun PhoneShell(
    selected: ShellTab,
    snackbarHostState: SnackbarHostState,
    onSelectTab: (ShellTab) -> Unit,
    onNewEvent: () -> Unit,
    systemInsets: WindowInsets,
    navigationInsets: WindowInsets,
    page: @Composable () -> Unit,
    status: @Composable () -> Unit,
) {
    val t = strings.shell
    val tabs = listOf(
        ShellTab.MONTH to MdTab(MdIcons.Calendar, t.tabMonth),
        ShellTab.WEEK to MdTab(MdIcons.List, t.tabWeek),
        ShellTab.DAY to MdTab(MdIcons.Clock, t.tabDay),
        ShellTab.SEARCH to MdTab(MdIcons.Search, t.tabSearch),
    )
    Box(modifier = Modifier.fillMaxSize().background(MdTheme.colors.bg)) {
        Column(modifier = Modifier.fillMaxSize()) {
            // The status bar: the page (and its top bar) starts below it, on the same surface colour.
            Spacer(Modifier.fillMaxWidth().windowInsetsTopHeight(systemInsets).background(MdTheme.colors.surface))
            status()
            // The FAB lives in the page box, so it is always just above the tab bar whatever the navigation inset.
            Box(modifier = Modifier.weight(1f)) {
                page()
                if (selected.showsNewEventButton) {
                    NewEventButton(
                        onClick = onNewEvent,
                        modifier = Modifier.align(Alignment.BottomEnd)
                            .padding(end = MdShellDimens.fabEnd, bottom = MdShellDimens.fabGap),
                    )
                }
                SnackbarHost(snackbarHostState, modifier = Modifier.align(Alignment.BottomCenter))
            }
            MdTabBar(
                items = tabs.map { it.second },
                selectedIndex = tabs.indexOfFirst { it.first == selected },
                onSelect = { onSelectTab(tabs[it].first) },
                label = t.viewsLabel,
                bottomInsets = navigationInsets,
            )
        }
    }
}

@Composable
private fun NewEventButton(onClick: () -> Unit, modifier: Modifier) {
    val t = strings.shell
    val shape = RoundedCornerShape(MdTheme.radii.md)
    Box(
        modifier = modifier
            .size(MdShellDimens.fabSize)
            .shadow(MdElevation.e2, shape)
            .clip(shape)
            .background(MdTheme.colors.primary)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = t.newEvent },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            MdIcons.Plus,
            contentDescription = null,
            tint = MdTheme.colors.onPrimary,
            modifier = Modifier.size(MdShellDimens.iconLarge),
        )
    }
}
