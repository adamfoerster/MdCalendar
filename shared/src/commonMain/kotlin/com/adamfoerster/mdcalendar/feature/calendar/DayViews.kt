package com.adamfoerster.mdcalendar.feature.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import com.adamfoerster.mdcalendar.core.designsystem.MdDayDimens
import com.adamfoerster.mdcalendar.core.designsystem.MdMonthDimens
import com.adamfoerster.mdcalendar.core.designsystem.MdTheme
import com.adamfoerster.mdcalendar.core.designsystem.MdWeekDimens
import com.adamfoerster.mdcalendar.core.designsystem.components.bottomBorder
import com.adamfoerster.mdcalendar.core.i18n.DateFormats
import com.adamfoerster.mdcalendar.core.i18n.strings

@Composable
private fun rememberDay(state: CalendarState): WeekDay =
    remember(state.dayInView, state.today, state.events) {
        val date = state.dayInView
        val (allDay, timed) = eventsOn(date, state.events).partition { it.allDay }
        WeekDay(date, isToday = date == state.today, isSelected = true, allDay = allDay, timed = timed)
    }

/** The day's eyebrow ("TERÇA · HOJE") over its title ("15 de dezembro"). Both wrap rather than being cut. */
@Composable
internal fun DayTitleBlock(state: CalendarState, modifier: Modifier = Modifier) {
    val day = state.dayInView
    Column(modifier = modifier) {
        Text(
            dayEyebrow(strings.common, day, state.today).uppercase(),
            style = MdTheme.type.h6,
            color = MdTheme.colors.accentText,
        )
        Text(DateFormats.dayMonth(strings.common, day), style = MdTheme.type.h2, color = MdTheme.colors.text)
    }
}

/** m4: the day's all-day events as a strip, and the hourly timeline below it. */
@Composable
fun PhoneDayPage(state: CalendarState, onAction: (CalendarAction) -> Unit) {
    val day = rememberDay(state)
    val c = MdTheme.colors
    Column(modifier = Modifier.fillMaxSize()) {
        if (day.allDay.isNotEmpty() || day.timed.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(c.surface)
                    .bottomBorder(MdTheme.borders.hairline, c.border)
                    // The chips carry their own 44dp+ touch height, so the strip adds no vertical padding of its own.
                    .padding(horizontal = MdMonthDimens.phoneSidePad),
            ) {
                day.allDay.forEach { event ->
                    AllDayChip(
                        event,
                        onClick = { onAction(CalendarAction.OpenEvent(event)) },
                        trailingLabel = strings.calendar.allDay,
                    )
                }
                if (day.allDay.isEmpty()) NoEventsLine(Modifier.padding(vertical = MdTheme.spacing.s3))
            }
        }
        // Keyed on the date, so another day opens at its own start hour (as the Week does).
        key(day.date) {
            TimeGrid(
                days = listOf(day),
                today = state.today,
                now = state.now,
                hourHeight = MdDayDimens.phoneHourHeight,
                selectedEventId = null,
                onEventClick = { event, _ -> onAction(CalendarAction.OpenEvent(event)) },
                modifier = Modifier.weight(1f),
                bottomPadding = MdMonthDimens.agendaFabClearance,
            )
        }
    }
}

@Composable
private fun NoEventsLine(modifier: Modifier = Modifier) {
    Text(strings.calendar.noEventsToday, modifier = modifier, style = MdTheme.type.bodySm, color = MdTheme.colors.textMuted)
}

/** d4: the day's timeline and, when an event is open, its panel on the right. */
@Composable
fun DesktopDayBoard(state: CalendarState, onAction: (CalendarAction) -> Unit) {
    val day = rememberDay(state)
    val open = state.openEvent
    Row(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
            DesktopAllDayRow(day, state.openEventId, open?.occurrence, onAction)
            key(day.date) {
                TimeGrid(
                    days = listOf(day),
                    today = state.today,
                    now = state.now,
                    hourHeight = MdWeekDimens.hourHeight,
                    selectedEventId = state.openEventId,
                    selectedOccurrence = open?.occurrence,
                    onEventClick = { event, _ -> onAction(CalendarAction.OpenEvent(event)) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
        if (open != null) EventPanel(open, onAction, note = state.openNote ?: open)
    }
}

/** The Week's all-day row for one column: a gutter label that wraps on its space, and the chips stacked. */
@Composable
private fun DesktopAllDayRow(day: WeekDay, selectedEventId: String?, selectedOccurrence: kotlinx.datetime.LocalDate?, onAction: (CalendarAction) -> Unit) {
    if (day.allDay.isEmpty() && day.timed.isNotEmpty()) return
    val c = MdTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .heightIn(min = MdWeekDimens.allDayRowMinHeight)
            .background(c.surface)
            .bottomBorder(MdTheme.borders.hairline, c.border),
    ) {
        if (day.allDay.isEmpty()) {
            Text(
                strings.calendar.noEventsToday,
                modifier = Modifier.padding(horizontal = MdTheme.spacing.s4, vertical = MdTheme.spacing.s2),
                style = MdTheme.type.bodySm,
                color = c.textMuted,
            )
        } else {
            Text(
                strings.calendar.allDayShort,
                modifier = Modifier
                    .width(MdWeekDimens.gutterWidth)
                    .padding(top = MdWeekDimens.allDayLabelPadTop, end = MdWeekDimens.allDayLabelPadEnd),
                style = MdTheme.type.caption,
                color = c.textMuted,
                textAlign = TextAlign.End,
                maxLines = 2,
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = MdWeekDimens.allDayCellPadH, vertical = MdWeekDimens.allDayCellPadV),
                verticalArrangement = Arrangement.spacedBy(MdTheme.spacing.s0_5),
            ) {
                day.allDay.forEach { event ->
                    AllDayChip(
                        event,
                        onClick = { onAction(CalendarAction.OpenEvent(event)) },
                        selected = event.id == selectedEventId && event.occurrence == selectedOccurrence,
                    )
                }
            }
        }
    }
}
