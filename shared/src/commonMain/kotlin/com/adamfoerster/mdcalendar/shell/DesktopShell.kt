package com.adamfoerster.mdcalendar.shell

import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Icon
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.key.utf16CodePoint
import androidx.compose.ui.text.style.TextOverflow
import com.adamfoerster.mdcalendar.core.designsystem.MdIcons
import com.adamfoerster.mdcalendar.core.designsystem.MdSearchDimens
import com.adamfoerster.mdcalendar.core.designsystem.MdShellDimens
import com.adamfoerster.mdcalendar.core.designsystem.MdTheme
import com.adamfoerster.mdcalendar.core.designsystem.components.MdButton
import com.adamfoerster.mdcalendar.core.designsystem.components.MdButtonVariant
import com.adamfoerster.mdcalendar.core.designsystem.components.MdModalFrame
import com.adamfoerster.mdcalendar.core.designsystem.components.MdSearchTrigger
import com.adamfoerster.mdcalendar.core.designsystem.components.MdSegmented
import com.adamfoerster.mdcalendar.core.designsystem.components.bottomBorder
import com.adamfoerster.mdcalendar.core.designsystem.components.endBorder
import com.adamfoerster.mdcalendar.core.designsystem.components.topBorder
import com.adamfoerster.mdcalendar.core.i18n.strings
import com.adamfoerster.mdcalendar.feature.calendar.ViewMode

/**
 * Desktop: 264dp sidebar (wordmark, New event, slot, vault footer), 72dp toolbar, and the search modal over a scrim.
 * "/" opens search while [searchShortcutEnabled].
 */
@Composable
internal fun DesktopShell(
    searchOpen: Boolean,
    viewMode: ViewMode,
    folderLabel: String?,
    snackbarHostState: SnackbarHostState,
    onSelectTab: (ShellTab) -> Unit,
    onNewEvent: () -> Unit,
    onImport: () -> Unit,
    onOpenSettings: () -> Unit,
    onCloseSearch: () -> Unit,
    toolbarLeading: @Composable RowScope.() -> Unit,
    sidebarContent: @Composable ColumnScope.() -> Unit,
    calendarContent: @Composable () -> Unit,
    searchContent: @Composable () -> Unit,
    searchShortcutEnabled: Boolean,
    status: @Composable () -> Unit,
) {
    val t = strings.shell
    val c = MdTheme.colors
    // The shell holds the keyboard focus while nothing else does, so "/" reaches it; it asks again whenever the others let go.
    val focus = remember { FocusRequester() }
    LaunchedEffect(searchShortcutEnabled) { if (searchShortcutEnabled) runCatching { focus.requestFocus() } }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(c.bg)
            .onKeyEvent { event ->
                val slash = event.type == KeyEventType.KeyDown && searchShortcutEnabled &&
                    isSearchShortcut(event.slashChar(), event.isCtrlPressed, event.isAltPressed, event.isMetaPressed)
                if (slash) onSelectTab(ShellTab.SEARCH)
                slash
            }
            .focusRequester(focus)
            .focusable(),
    ) {
        Row(modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
            Sidebar(folderLabel, onNewEvent, onOpenSettings, sidebarContent)
            Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(MdShellDimens.toolbarHeight)
                        .background(c.surface)
                        .bottomBorder(MdTheme.borders.hairline, c.border)
                        .padding(horizontal = MdTheme.spacing.s5),
                    horizontalArrangement = Arrangement.spacedBy(MdTheme.spacing.s3),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    toolbarLeading()
                    Spacer(Modifier.weight(1f))
                    MdSearchTrigger(
                        placeholder = t.searchPlaceholder,
                        kbdHint = "/",
                        onClick = { onSelectTab(ShellTab.SEARCH) },
                    )
                    val order = listOf(ShellTab.DAY, ShellTab.WEEK, ShellTab.MONTH)
                    MdSegmented(
                        items = listOf(t.tabDay, t.tabWeek, t.tabMonth),
                        selectedIndex = order.indexOfFirst { it.viewMode == viewMode },
                        onSelect = { onSelectTab(order[it]) },
                        label = t.viewLabel,
                    )
                    MdButton(
                        text = t.importIcs,
                        onClick = onImport,
                        variant = MdButtonVariant.Secondary,
                        leadingIcon = MdIcons.Upload,
                    )
                }
                status()
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    calendarContent()
                    SnackbarHost(snackbarHostState, modifier = Modifier.align(Alignment.BottomCenter))
                }
            }
        }
        if (searchOpen) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                MdModalFrame(
                    onDismiss = onCloseSearch,
                    modifier = Modifier
                        .padding(horizontal = MdSearchDimens.modalSideMargin)
                        .widthIn(max = MdShellDimens.searchModalWidth)
                        .fillMaxWidth()
                        .heightIn(max = maxHeight - MdShellDimens.searchModalTop - MdSearchDimens.modalBottomMargin),
                    top = MdShellDimens.searchModalTop,
                ) { searchContent() }
            }
        }
    }
}

/** The character of a key press: its code point, or "/" for the slash keys when the platform gives none. */
private fun KeyEvent.slashChar(): Char? {
    val code = utf16CodePoint
    return when {
        code in 1..Char.MAX_VALUE.code -> code.toChar()
        key == Key.Slash || key == Key.NumPadDivide -> '/'
        else -> null
    }
}

@Composable
private fun Sidebar(
    folderLabel: String?,
    onNewEvent: () -> Unit,
    onOpenSettings: () -> Unit,
    sidebarContent: @Composable ColumnScope.() -> Unit,
) {
    val t = strings.shell
    val c = MdTheme.colors
    Column(
        modifier = Modifier
            .width(MdShellDimens.sidebarWidth)
            .fillMaxHeight()
            .background(c.surface)
            .endBorder(MdTheme.borders.hairline, c.border)
            .padding(top = MdTheme.spacing.s5, bottom = MdTheme.spacing.s4),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = MdTheme.spacing.s5),
            verticalArrangement = Arrangement.spacedBy(MdTheme.spacing.s5),
        ) {
            Text(strings.common.appName.uppercase(), style = MdTheme.type.wordmark, color = c.text)
            MdButton(t.newEvent, onNewEvent, block = true, leadingIcon = MdIcons.Plus)
        }
        Column(modifier = Modifier.weight(1f).fillMaxWidth()) { sidebarContent() }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .topBorder(MdTheme.borders.hairline, c.border)
                .padding(start = MdTheme.spacing.s5, end = MdTheme.spacing.s5, top = MdTheme.spacing.s4),
            verticalArrangement = Arrangement.spacedBy(MdTheme.spacing.s3),
        ) {
            Text(t.vault.uppercase(), style = MdTheme.type.overline, color = c.textMuted)
            Row(
                horizontalArrangement = Arrangement.spacedBy(MdTheme.spacing.s2),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(MdIcons.Folder, contentDescription = null, tint = c.textMuted, modifier = Modifier.size(MdShellDimens.icon))
                Text(
                    folderLabel ?: t.defaultFolder,
                    style = MdTheme.type.mono,
                    color = c.text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            MdButton(t.settings, onOpenSettings, variant = MdButtonVariant.Secondary, block = true, leadingIcon = MdIcons.Cog)
        }
    }
}
