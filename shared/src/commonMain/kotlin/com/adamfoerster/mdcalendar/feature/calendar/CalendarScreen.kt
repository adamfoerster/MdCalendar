package com.adamfoerster.mdcalendar.feature.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import com.adamfoerster.mdcalendar.core.designsystem.MdIcons
import com.adamfoerster.mdcalendar.core.designsystem.MdTheme
import com.adamfoerster.mdcalendar.core.designsystem.components.MdButton
import com.adamfoerster.mdcalendar.core.designsystem.components.MdButtonSize
import com.adamfoerster.mdcalendar.core.designsystem.components.MdButtonVariant
import com.adamfoerster.mdcalendar.core.designsystem.components.MdIconButton
import com.adamfoerster.mdcalendar.core.designsystem.components.bottomBorder
import com.adamfoerster.mdcalendar.core.i18n.DateFormats
import com.adamfoerster.mdcalendar.core.i18n.strings

/** Phone calendar page: its own top bar plus the current view. The shell owns the FAB, tab bar and snackbar. */
@Composable
fun CalendarScreen(
    state: CalendarState,
    onAction: (CalendarAction) -> Unit,
    onImport: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val t = strings.calendar
    val c = MdTheme.colors
    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(c.surface)
                .bottomBorder(MdTheme.borders.hairline, c.border)
                .padding(
                    start = MdTheme.spacing.s4,
                    end = MdTheme.spacing.s3,
                    top = MdTheme.spacing.s3,
                    bottom = MdTheme.spacing.s3,
                ),
            horizontalArrangement = Arrangement.spacedBy(MdTheme.spacing.s2),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(MdTheme.spacing.s3)) {
                    Text(
                        state.cursor.year.toString(),
                        style = MdTheme.type.h6,
                        color = c.accentText,
                        maxLines = 1,
                    )
                    MdButton(
                        text = strings.common.today,
                        onClick = { onAction(CalendarAction.GoToToday) },
                        variant = MdButtonVariant.Secondary,
                        size = MdButtonSize.Sm,
                    )
                }
                Text(
                    strings.common.months[(state.cursor.monthNumber - 1) % 12],
                    style = MdTheme.type.h2,
                    color = c.text,
                    maxLines = 1,
                )
            }
            Row {
                MdIconButton(MdIcons.ChevronLeft, t.previousMonth, { onAction(CalendarAction.PreviousMonth) }, small = true)
                MdIconButton(MdIcons.ChevronRight, t.nextMonth, { onAction(CalendarAction.NextMonth) }, small = true)
                MdIconButton(MdIcons.Upload, t.importIcs, onImport, small = true)
                MdIconButton(MdIcons.Cog, t.settings, onOpenSettings, small = true)
            }
        }
        if (state.viewMode == ViewMode.MONTH) PhoneMonthPage(state, onAction) else CalendarBody(state, onAction)
    }
}

/** The current view (month, week or day). */
@Composable
fun CalendarBody(state: CalendarState, onAction: (CalendarAction) -> Unit) {
    when (state.viewMode) {
        ViewMode.MONTH -> DesktopMonthBoard(state, onAction)
        ViewMode.WEEK -> WeekView(state, onAction)
        ViewMode.DAY -> DayView(state, onAction)
    }
}

/** Desktop toolbar content: month title, Today and previous/next. */
@Composable
fun RowScope.CalendarToolbarNav(state: CalendarState, onAction: (CalendarAction) -> Unit) {
    val t = strings.calendar
    Text(
        DateFormats.monthTitle(strings.common, state.cursor.year, state.cursor.monthNumber),
        style = MdTheme.type.h2,
        color = MdTheme.colors.text,
    )
    MdButton(
        text = strings.common.today,
        onClick = { onAction(CalendarAction.GoToToday) },
        variant = MdButtonVariant.Secondary,
        size = MdButtonSize.Sm,
    )
    MdIconButton(MdIcons.ChevronLeft, t.previousMonth, { onAction(CalendarAction.PreviousMonth) }, small = true)
    MdIconButton(MdIcons.ChevronRight, t.nextMonth, { onAction(CalendarAction.NextMonth) }, small = true)
}

/** The event editor, shown while a event is being created or edited. */
@Composable
fun CalendarDialogs(state: CalendarState, onAction: (CalendarAction) -> Unit) {
    state.editing?.let { event ->
        EventEditorDialog(
            event = event,
            isNew = event.id.isEmpty(),
            onDismiss = { onAction(CalendarAction.DismissEditor) },
            onSave = { onAction(CalendarAction.SaveEvent(it)) },
            onDelete = if (event.id.isNotEmpty()) ({ onAction(CalendarAction.DeleteEvent(event)) }) else null,
        )
    }
}
