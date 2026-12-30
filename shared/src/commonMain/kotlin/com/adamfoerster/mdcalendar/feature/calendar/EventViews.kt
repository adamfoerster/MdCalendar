package com.adamfoerster.mdcalendar.feature.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import com.adamfoerster.mdcalendar.core.designsystem.MdDayDimens
import com.adamfoerster.mdcalendar.core.designsystem.MdIcons
import com.adamfoerster.mdcalendar.core.designsystem.MdShellDimens
import com.adamfoerster.mdcalendar.core.designsystem.MdTheme
import com.adamfoerster.mdcalendar.core.designsystem.components.MdButton
import com.adamfoerster.mdcalendar.core.designsystem.components.MdButtonSize
import com.adamfoerster.mdcalendar.core.designsystem.components.MdButtonVariant
import com.adamfoerster.mdcalendar.core.designsystem.components.MdChip
import com.adamfoerster.mdcalendar.core.designsystem.components.MdCodeBox
import com.adamfoerster.mdcalendar.core.designsystem.components.MdIconButton
import com.adamfoerster.mdcalendar.core.designsystem.components.bottomBorder
import com.adamfoerster.mdcalendar.core.designsystem.components.startBorder
import com.adamfoerster.mdcalendar.core.designsystem.components.topBorder
import com.adamfoerster.mdcalendar.core.domain.CalendarEvent
import com.adamfoerster.mdcalendar.core.i18n.fill
import com.adamfoerster.mdcalendar.core.i18n.strings
import com.adamfoerster.mdcalendar.core.presentation.categoryColors
import com.adamfoerster.mdcalendar.core.presentation.eventFooterBottomPadding

/** m5: the full-screen Event page of the phone, drawn over the whole shell (no tab bar, no FAB). */
@Composable
fun PhoneEventScreen(
    state: CalendarState,
    onAction: (CalendarAction) -> Unit,
    insets: WindowInsets = WindowInsets.systemBars,
    status: @Composable () -> Unit = {},
) {
    val event = state.openEvent ?: return
    val note = state.openNote ?: event
    val c = MdTheme.colors
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(c.bg)
            // The page is opaque to touches too: nothing under it (the shell, the agenda) may react.
            .pointerInput(Unit) { detectTapGestures { } },
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(c.surface)
                .bottomBorder(MdTheme.borders.hairline, c.border)
                .windowInsetsPadding(insets.only(WindowInsetsSides.Top))
                .padding(horizontal = MdTheme.spacing.s2, vertical = MdTheme.spacing.s2),
            horizontalArrangement = Arrangement.spacedBy(MdTheme.spacing.s2),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            MdIconButton(MdIcons.ChevronLeft, strings.event.back, { onAction(CalendarAction.CloseEvent) })
            Text(strings.event.title, style = MdTheme.type.h5, color = c.text)
        }
        status()
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = MdTheme.spacing.s4, end = MdTheme.spacing.s4, top = MdDayDimens.eventBodyPadTop),
        ) {
            EventCategoryChip(event)
            Spacer(Modifier.height(MdDayDimens.eventTitleGap))
            Text(event.title, style = MdTheme.type.h1, color = c.text)
            Spacer(Modifier.height(MdTheme.spacing.s4))
            EventDetails(event, note)
            Spacer(Modifier.height(MdTheme.spacing.s4))
        }
        EventFooter(
            event,
            onAction,
            size = MdButtonSize.Lg,
            modifier = Modifier
                .background(c.surface)
                .topBorder(MdTheme.borders.hairline, c.border)
                .padding(
                    start = MdTheme.spacing.s4,
                    end = MdTheme.spacing.s4,
                    top = MdTheme.spacing.s3,
                    bottom = eventFooterBottomPadding(with(LocalDensity.current) { insets.getBottom(this).toDp() }),
                ),
        )
    }
}

/** d4: the side panel of the desktop Day, with the open event, a Close button, and Delete / Edit. */
@Composable
fun EventPanel(event: CalendarEvent, onAction: (CalendarAction) -> Unit, note: CalendarEvent = event) {
    val c = MdTheme.colors
    Column(
        modifier = Modifier
            .width(MdDayDimens.panelWidth)
            .fillMaxHeight()
            .background(c.surfaceElevated)
            .startBorder(MdTheme.borders.rule, c.accent),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = MdDayDimens.panelPadH, end = MdDayDimens.panelHeadPadEnd, top = MdDayDimens.panelHeadPadTop),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            EventCategoryChip(event)
            MdIconButton(MdIcons.Close, strings.common.close, { onAction(CalendarAction.CloseEvent) }, small = true)
        }
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = MdDayDimens.panelPadH),
        ) {
            Spacer(Modifier.height(MdDayDimens.eventTitleGap))
            Text(event.title, style = MdTheme.type.h2, color = c.text)
            Spacer(Modifier.height(MdTheme.spacing.s4))
            EventDetails(event, note)
            Spacer(Modifier.height(MdTheme.spacing.s4))
        }
        EventFooter(
            event,
            onAction,
            size = MdButtonSize.Md,
            modifier = Modifier
                .topBorder(MdTheme.borders.hairline, c.border)
                .padding(
                    start = MdDayDimens.panelPadH,
                    end = MdDayDimens.panelPadH,
                    top = MdTheme.spacing.s4,
                    bottom = MdDayDimens.panelFootPadBottom,
                ),
        )
    }
}

/** Delete (asks first) and Edit; Edit takes the rest of the width. */
@Composable
private fun EventFooter(event: CalendarEvent, onAction: (CalendarAction) -> Unit, size: MdButtonSize, modifier: Modifier) {
    Row(modifier = modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(MdTheme.spacing.s3)) {
        MdButton(
            text = strings.common.delete,
            onClick = { onAction(CalendarAction.AskDelete(event)) },
            variant = MdButtonVariant.Destructive,
            size = size,
            leadingIcon = MdIcons.Trash,
        )
        MdButton(
            text = strings.event.editShort,
            onClick = { onAction(CalendarAction.EditEvent(event)) },
            modifier = Modifier.weight(1f),
            size = size,
            leadingIcon = MdIcons.Edit,
        )
    }
}

@Composable
private fun EventCategoryChip(event: CalendarEvent) {
    val colors = categoryColors(event.category)
    MdChip(
        text = event.category?.let { strings.category.of(it) } ?: strings.category.none,
        color = colors.color,
        soft = colors.soft,
        onSoft = colors.onSoft,
    )
}

/** The rows under the title, shared by the phone page and the desktop panel: when, where, description and the note's file. */
@Composable
private fun EventDetails(event: CalendarEvent, note: CalendarEvent) {
    val c = MdTheme.colors
    val (dateLine, timeLine) = eventWhen(event, strings)
    DetailRow(MdIcons.Clock) {
        Text(dateLine, style = MdTheme.type.body, fontWeight = FontWeight.Medium, color = c.text)
        Text(timeLine, style = MdTheme.type.bodySm.copy(fontFeatureSettings = "tnum"), color = c.textMuted)
    }
    val repeat = repeatSummary(event, strings)
    if (repeat.isNotEmpty()) {
        DetailRow(MdIcons.Repeat) { Text(repeat, style = MdTheme.type.body, color = c.text) }
    }
    event.location?.takeIf { it.isNotBlank() }?.let { location ->
        DetailRow(MdIcons.Pin) { Text(location, style = MdTheme.type.body, color = c.text) }
    }
    event.description?.takeIf { it.isNotBlank() }?.let { description ->
        DetailRow(MdIcons.List) { Text(description, style = MdTheme.type.body, color = c.text) }
    }
    DetailRow(MdIcons.File) {
        Text(strings.event.fileInVault, style = MdTheme.type.caption, color = c.textMuted)
        Text(
            eventFileName(note),
            style = MdTheme.type.mono.copy(fontSize = MdDayDimens.fileNameSize, lineHeight = MdDayDimens.fileNameLine),
            color = c.textMuted,
        )
        Spacer(Modifier.height(MdTheme.spacing.s2))
        MdCodeBox(eventFrontmatter(note).joinToString("\n"))
    }
}

/** `.kv`: an icon and its content, under a hairline. */
@Composable
private fun DetailRow(icon: ImageVector, content: @Composable () -> Unit) {
    val c = MdTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .topBorder(MdTheme.borders.hairline, c.border)
            .padding(vertical = MdDayDimens.kvPadV),
        horizontalArrangement = Arrangement.spacedBy(MdDayDimens.kvIconGap),
    ) {
        Icon(icon, contentDescription = null, tint = c.textMuted, modifier = Modifier.size(MdShellDimens.icon))
        Column(modifier = Modifier.weight(1f)) { content() }
    }
}

/** The delete confirmation, for the Event screen and for the editor. A dialog window, so it also sits above the editor. */
@Composable
fun DeleteConfirm(state: CalendarState, onAction: (CalendarAction) -> Unit) {
    val event = state.pendingDelete ?: return
    if (event.recurrence != null) {
        ScopeDialog(
            title = strings.repeat.deleteScopeTitle,
            body = strings.repeat.deleteScopeBody.fill("title" to event.title),
            offersFollowing = state.offersFollowing(event),
            variant = MdButtonVariant.Destructive,
            onPick = { onAction(CalendarAction.DeleteEvent(event, it)) },
            onDismiss = { onAction(CalendarAction.DismissDelete) },
        )
        return
    }
    val c = MdTheme.colors
    val t = strings.event
    AlertDialog(
        onDismissRequest = { onAction(CalendarAction.DismissDelete) },
        containerColor = c.surfaceElevated,
        title = { Text(t.deleteTitle, style = MdTheme.type.h3, color = c.text) },
        text = { Text(t.deleteBody.fill("title" to event.title), style = MdTheme.type.body, color = c.textMuted) },
        confirmButton = {
            MdButton(
                text = strings.common.delete,
                onClick = { onAction(CalendarAction.DeleteEvent(event)) },
                variant = MdButtonVariant.Destructive,
            )
        },
        dismissButton = {
            MdButton(
                text = strings.common.cancel,
                onClick = { onAction(CalendarAction.DismissDelete) },
                variant = MdButtonVariant.Secondary,
            )
        },
    )
}
