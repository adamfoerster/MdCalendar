package com.adamfoerster.mdcalendar.feature.calendar

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import com.adamfoerster.mdcalendar.core.designsystem.MdIcons
import com.adamfoerster.mdcalendar.core.designsystem.MdTheme
import com.adamfoerster.mdcalendar.core.designsystem.components.MdButton
import com.adamfoerster.mdcalendar.core.designsystem.components.MdButtonSize
import com.adamfoerster.mdcalendar.core.designsystem.components.MdButtonVariant
import com.adamfoerster.mdcalendar.core.designsystem.components.MdIconButton
import com.adamfoerster.mdcalendar.core.i18n.DateFormats
import com.adamfoerster.mdcalendar.core.i18n.strings

/** Phone calendar page: its own top bar plus the current view. The shell owns the FAB, tab bar and snackbar. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarScreen(
    state: CalendarState,
    onAction: (CalendarAction) -> Unit,
    onImport: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val t = strings.calendar
    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = {
                Column {
                    Text(
                        state.cursor.year.toString(),
                        style = MdTheme.type.caption,
                        color = MdTheme.colors.textMuted,
                        maxLines = 1,
                    )
                    Text(
                        strings.common.months[(state.cursor.monthNumber - 1) % 12],
                        style = MdTheme.type.h4,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            },
            navigationIcon = {
                Row {
                    IconButton(onClick = { onAction(CalendarAction.PreviousMonth) }) {
                        Icon(MdIcons.ChevronLeft, contentDescription = t.previousMonth)
                    }
                    IconButton(onClick = { onAction(CalendarAction.NextMonth) }) {
                        Icon(MdIcons.ChevronRight, contentDescription = t.nextMonth)
                    }
                }
            },
            actions = {
                TextButton(onClick = { onAction(CalendarAction.GoToToday) }) {
                    Text(strings.common.today, fontWeight = FontWeight.Medium)
                }
                IconButton(onClick = onImport) {
                    Icon(MdIcons.Upload, contentDescription = t.importIcs)
                }
                IconButton(onClick = onOpenSettings) {
                    Icon(MdIcons.Cog, contentDescription = t.settings)
                }
            },
        )
        CalendarBody(state, onAction)
    }
}

/** The current view (month, week or day). */
@Composable
fun CalendarBody(state: CalendarState, onAction: (CalendarAction) -> Unit) {
    when (state.viewMode) {
        ViewMode.MONTH -> MonthView(state, onAction)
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
