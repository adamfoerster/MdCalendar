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
import com.adamfoerster.mdcalendar.core.domain.datetime.plusDays
import com.adamfoerster.mdcalendar.core.i18n.DateFormats
import com.adamfoerster.mdcalendar.core.i18n.fill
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
    val week = state.viewMode == ViewMode.WEEK
    val day = state.viewMode == ViewMode.DAY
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
            if (day) {
                DayTitleBlock(state, modifier = Modifier.weight(1f))
            } else if (week) {
                val first = weekStart(state.dayInView, state.firstDayOfWeek)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        DateFormats.weekRange(strings.common, first, first.plusDays(6), withYear = false).uppercase(),
                        style = MdTheme.type.h6,
                        color = c.accentText,
                        maxLines = 1,
                    )
                    Text(
                        t.weekNumber.fill("n" to weekNumber(first)),
                        style = MdTheme.type.h2,
                        color = c.text,
                        maxLines = 1,
                    )
                }
            } else {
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
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (day) {
                    // m4: four 44dp buttons, no Today (the Month tab has it).
                    MdIconButton(MdIcons.ChevronLeft, t.previousDay, { onAction(CalendarAction.PreviousDay) })
                    MdIconButton(MdIcons.ChevronRight, t.nextDay, { onAction(CalendarAction.NextDay) })
                    MdIconButton(MdIcons.Upload, t.importIcs, onImport)
                    MdIconButton(MdIcons.Cog, t.settings, onOpenSettings)
                } else if (week) {
                    MdButton(
                        text = strings.common.today,
                        onClick = { onAction(CalendarAction.GoToToday) },
                        variant = MdButtonVariant.Secondary,
                        size = MdButtonSize.Sm,
                    )
                    MdIconButton(MdIcons.ChevronLeft, t.previousWeek, { onAction(CalendarAction.PreviousWeek) }, small = true)
                    MdIconButton(MdIcons.ChevronRight, t.nextWeek, { onAction(CalendarAction.NextWeek) }, small = true)
                } else {
                    MdIconButton(MdIcons.ChevronLeft, t.previousMonth, { onAction(CalendarAction.PreviousMonth) }, small = true)
                    MdIconButton(MdIcons.ChevronRight, t.nextMonth, { onAction(CalendarAction.NextMonth) }, small = true)
                }
                if (!day) {
                    MdIconButton(MdIcons.Upload, t.importIcs, onImport, small = true)
                    MdIconButton(MdIcons.Cog, t.settings, onOpenSettings, small = true)
                }
            }
        }
        when (state.viewMode) {
            ViewMode.MONTH -> PhoneMonthPage(state, onAction)
            ViewMode.WEEK -> PhoneWeekPage(state, onAction)
            ViewMode.DAY -> PhoneDayPage(state, onAction)
        }
    }
}

/** The current view (month, week or day). */
@Composable
fun CalendarBody(state: CalendarState, onAction: (CalendarAction) -> Unit) {
    when (state.viewMode) {
        ViewMode.MONTH -> DesktopMonthBoard(state, onAction)
        ViewMode.WEEK -> DesktopWeekBoard(state, onAction)
        ViewMode.DAY -> DesktopDayBoard(state, onAction)
    }
}

/** Desktop toolbar content: the title (month, week range or day), Today and previous/next. */
@Composable
fun RowScope.CalendarToolbarNav(state: CalendarState, onAction: (CalendarAction) -> Unit) {
    val t = strings.calendar
    val week = state.viewMode == ViewMode.WEEK
    val day = state.viewMode == ViewMode.DAY
    val first = weekStart(state.dayInView, state.firstDayOfWeek)
    if (day) {
        DayTitleBlock(state)
    } else {
        Text(
            if (week) {
                DateFormats.weekRange(strings.common, first, first.plusDays(6), withYear = true)
            } else {
                DateFormats.monthTitle(strings.common, state.cursor.year, state.cursor.monthNumber)
            },
            style = MdTheme.type.h2,
            color = MdTheme.colors.text,
        )
    }
    MdButton(
        text = strings.common.today,
        onClick = { onAction(CalendarAction.GoToToday) },
        variant = MdButtonVariant.Secondary,
        size = MdButtonSize.Sm,
    )
    if (day) {
        MdIconButton(MdIcons.ChevronLeft, t.previousDay, { onAction(CalendarAction.PreviousDay) }, small = true)
        MdIconButton(MdIcons.ChevronRight, t.nextDay, { onAction(CalendarAction.NextDay) }, small = true)
    } else if (week) {
        MdIconButton(MdIcons.ChevronLeft, t.previousWeek, { onAction(CalendarAction.PreviousWeek) }, small = true)
        MdIconButton(MdIcons.ChevronRight, t.nextWeek, { onAction(CalendarAction.NextWeek) }, small = true)
    } else {
        MdIconButton(MdIcons.ChevronLeft, t.previousMonth, { onAction(CalendarAction.PreviousMonth) }, small = true)
        MdIconButton(MdIcons.ChevronRight, t.nextMonth, { onAction(CalendarAction.NextMonth) }, small = true)
    }
}

/** The event editor (while an event is being created or edited) and the delete confirmation. */
@Composable
fun CalendarDialogs(state: CalendarState, onAction: (CalendarAction) -> Unit) {
    state.editing?.let { event ->
        EventEditorDialog(
            event = event,
            isNew = event.id.isEmpty(),
            onDismiss = { onAction(CalendarAction.DismissEditor) },
            onSave = { onAction(CalendarAction.SaveEvent(it)) },
            onDelete = if (event.id.isNotEmpty()) ({ onAction(CalendarAction.AskDelete(event)) }) else null,
        )
    }
    DeleteConfirm(state, onAction)
}
