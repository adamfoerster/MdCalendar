package com.adamfoerster.mdcalendar.feature.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import com.adamfoerster.mdcalendar.core.designsystem.MdMonthDimens
import com.adamfoerster.mdcalendar.core.designsystem.MdTheme
import com.adamfoerster.mdcalendar.core.designsystem.MdWeekDimens
import com.adamfoerster.mdcalendar.core.designsystem.components.bottomBorder
import com.adamfoerster.mdcalendar.core.designsystem.components.startBorder
import com.adamfoerster.mdcalendar.core.designsystem.components.topBorder
import com.adamfoerster.mdcalendar.core.domain.CalendarEvent
import com.adamfoerster.mdcalendar.core.i18n.DateFormats
import com.adamfoerster.mdcalendar.core.i18n.fill
import com.adamfoerster.mdcalendar.core.i18n.strings
import com.adamfoerster.mdcalendar.core.presentation.categoryColors
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime

private fun hhmm(t: LocalTime) = t.hour.toString().padStart(2, '0') + ":" + t.minute.toString().padStart(2, '0')

@Composable
private fun rememberGrid(state: CalendarState): MonthGrid =
    remember(state.cursor, state.dayInView, state.today, state.events, state.firstDayOfWeek) {
        buildMonthGrid(state.cursor, state.today, state.dayInView, state.firstDayOfWeek, state.events)
    }

/** m2: the month grid with category dots, and the selected day's agenda below. */
@Composable
fun PhoneMonthPage(state: CalendarState, onAction: (CalendarAction) -> Unit) {
    val grid = rememberGrid(state)
    val c = MdTheme.colors
    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(c.surface)
                .padding(horizontal = MdMonthDimens.phoneSidePad),
        ) {
            Row(modifier = Modifier.fillMaxWidth().padding(vertical = MdTheme.spacing.s2)) {
                val labels = DateFormats.weekdayLabels(strings.common.weekdaysNarrow, state.firstDayOfWeek)
                labels.forEach { label ->
                    Text(
                        label,
                        modifier = Modifier.weight(1f),
                        style = MdTheme.type.overline,
                        color = c.textMuted,
                        textAlign = TextAlign.Center,
                    )
                }
            }
            grid.weeks.forEach { week ->
                Row(modifier = Modifier.fillMaxWidth()) {
                    week.forEach { cell ->
                        PhoneDayCell(cell, onClick = { onAction(CalendarAction.SelectDay(cell.date)) }, modifier = Modifier.weight(1f))
                    }
                }
            }
        }
        Agenda(state, onAction, modifier = Modifier.weight(1f))
    }
}

@Composable
internal fun PhoneDayCell(cell: MonthCell, onClick: () -> Unit, modifier: Modifier) {
    val c = MdTheme.colors
    val description = DateFormats.dayHeading(strings.common, cell.date)
    Column(
        modifier = modifier
            .height(MdMonthDimens.phoneCellHeight)
            .background(if (cell.isSelected) c.selected else androidx.compose.ui.graphics.Color.Transparent)
            .topBorder(if (cell.isSelected) MdMonthDimens.phoneSelectedRule else MdTheme.borders.hairline, if (cell.isSelected) c.accent else c.border)
            .clickable(onClick = onClick)
            .semantics(mergeDescendants = true) { contentDescription = description }
            .padding(top = MdTheme.spacing.s1),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(MdTheme.spacing.s1),
    ) {
        Box(
            modifier = Modifier
                .size(MdMonthDimens.phoneDayCircle)
                .clip(CircleShape)
                .background(if (cell.isToday) c.primary else androidx.compose.ui.graphics.Color.Transparent),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                cell.date.dayOfMonth.toString(),
                style = MdTheme.type.body.copy(fontSize = MdMonthDimens.phoneDayNumberSize),
                color = when {
                    cell.isToday -> c.onPrimary
                    cell.inMonth -> c.text
                    else -> c.textMuted
                },
                fontWeight = if (cell.isToday) FontWeight.SemiBold else FontWeight.Normal,
                modifier = if (cell.inMonth) Modifier else Modifier.alpha(MdMonthDimens.outAlphaPhone),
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(MdMonthDimens.dotGap), modifier = Modifier.height(MdMonthDimens.dot)) {
            dotsFor(cell.events).forEach { category ->
                Box(
                    Modifier
                        .size(MdMonthDimens.dot)
                        .background(categoryColors(category).color, RoundedCornerShape(MdMonthDimens.dotRadius)),
                )
            }
        }
    }
}

@Composable
private fun Agenda(state: CalendarState, onAction: (CalendarAction) -> Unit, modifier: Modifier) {
    val c = MdTheme.colors
    val day = state.dayInView
    val events = remember(day, state.events) { eventsOn(day, state.events) }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = MdMonthDimens.phoneSidePad)
            .padding(bottom = MdMonthDimens.agendaFabClearance),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = MdTheme.spacing.s3, bottom = MdTheme.spacing.s2),
            horizontalArrangement = Arrangement.spacedBy(MdTheme.spacing.s2),
            verticalAlignment = Alignment.Bottom,
        ) {
            Text(
                DateFormats.dayHeading(strings.common, day),
                modifier = Modifier.weight(1f),
                style = MdTheme.type.h4,
                color = c.text,
            )
            Text(
                if (events.size == 1) strings.calendar.eventCountOne else strings.calendar.eventCount.fill("n" to events.size),
                style = MdTheme.type.caption,
                color = c.textMuted,
            )
        }
        if (events.isEmpty()) {
            Text(
                strings.calendar.noEventsToday,
                modifier = Modifier.padding(vertical = MdTheme.spacing.s3),
                style = MdTheme.type.bodySm,
                color = c.textMuted,
            )
        }
        events.forEach { AgendaRow(it, onClick = { onAction(CalendarAction.OpenEvent(it)) }) }
    }
}

/** An agenda line; [compact] (the week agenda) shows the start time only, with tighter padding and a smaller title. */
@Composable
internal fun AgendaRow(event: CalendarEvent, onClick: () -> Unit, compact: Boolean = false, day: LocalDate? = null) {
    val c = MdTheme.colors
    val colors = categoryColors(event.category)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .topBorder(MdTheme.borders.hairline, c.border)
            .clickable(onClick = onClick)
            .padding(vertical = if (compact) MdWeekDimens.phoneAgendaRowPadV else MdTheme.spacing.s3),
        horizontalArrangement = Arrangement.spacedBy(MdTheme.spacing.s3),
    ) {
        Column(modifier = Modifier.width(MdMonthDimens.agendaTimeWidth), horizontalAlignment = Alignment.End) {
            if (event.allDay) {
                if (compact) {
                    Text(strings.calendar.allDayShort, style = MdTheme.type.bodySm, fontWeight = FontWeight.Medium, color = c.text, textAlign = TextAlign.End)
                } else {
                    Text(strings.calendar.allDay, style = MdTheme.type.caption, color = c.textMuted, textAlign = TextAlign.End)
                }
            } else {
                if (compact) {
                    // A continuation day of a multi-day event starts at 00:00, not at the original start.
                    val shownStart = if (day != null && event.start.date < day) LocalDateTime(day, LocalTime(0, 0)) else event.start
                    Text(DateFormats.time(shownStart), style = MdTheme.type.bodySm, fontWeight = FontWeight.Medium, color = c.text)
                } else {
                    Text(DateFormats.time(event.start), style = MdTheme.type.label, color = c.text)
                    Text(
                        DateFormats.time(event.end),
                        style = MdTheme.type.caption.copy(fontSize = MdMonthDimens.agendaEndSize),
                        color = c.textMuted,
                    )
                }
            }
        }
        Box(
            Modifier
                .width(MdMonthDimens.agendaBar)
                .fillMaxHeight()
                .background(colors.color, RoundedCornerShape(MdTheme.radii.xs)),
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                event.title,
                style = MdTheme.type.body.copy(
                    fontSize = if (compact) MdWeekDimens.phoneAgendaTitleSize else MdMonthDimens.agendaTitleSize,
                    lineHeight = MdMonthDimens.agendaTitleLine,
                ),
                fontWeight = FontWeight.Medium,
                color = c.text,
            )
            val sub = listOfNotNull(
                event.category?.let { strings.category.of(it) },
                event.location?.takeIf { it.isNotBlank() },
            ).joinToString(" · ")
            if (sub.isNotEmpty()) Text(sub, style = MdTheme.type.bodySm, color = c.textMuted)
        }
    }
}

/** d2: the board with a header of weekday names, equal-height rows and event pills. */
@Composable
fun DesktopMonthBoard(state: CalendarState, onAction: (CalendarAction) -> Unit) {
    val grid = rememberGrid(state)
    val c = MdTheme.colors
    Column(modifier = Modifier.fillMaxSize()) {
        Row(modifier = Modifier.fillMaxWidth().background(c.surface).bottomBorder(MdTheme.borders.hairline, c.border)) {
            weekdayOrder(state.firstDayOfWeek).forEach { dow ->
                Text(
                    strings.common.weekdaysLong[dow.ordinal].uppercase(),
                    modifier = Modifier.weight(1f).padding(horizontal = MdTheme.spacing.s3, vertical = MdTheme.spacing.s2),
                    style = MdTheme.type.overline,
                    color = c.textMuted,
                    maxLines = 1,
                    textAlign = TextAlign.Center,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Column(modifier = Modifier.weight(1f).fillMaxWidth()) {
            grid.weeks.forEach { week ->
                Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    week.forEachIndexed { i, cell ->
                        BoardCell(cell, firstColumn = i == 0, onAction = onAction, modifier = Modifier.weight(1f).fillMaxHeight())
                    }
                }
            }
        }
    }
}

@Composable
private fun BoardCell(cell: MonthCell, firstColumn: Boolean, onAction: (CalendarAction) -> Unit, modifier: Modifier) {
    val c = MdTheme.colors
    val bg = when {
        cell.isSelected -> c.selected
        !cell.inMonth -> c.surfaceSunken.copy(alpha = MdMonthDimens.outBgAlphaDesktop)
        else -> androidx.compose.ui.graphics.Color.Transparent
    }
    val chips = chipsFor(cell.events)
    Column(
        modifier = modifier
            .background(bg)
            .topBorder(MdTheme.borders.hairline, c.border)
            .then(if (firstColumn) Modifier else Modifier.startBorder(MdTheme.borders.hairline, c.border))
            .clickable { onAction(CalendarAction.SelectDay(cell.date)) }
            .clipToBounds()
            .padding(start = MdMonthDimens.cellPad, end = MdMonthDimens.cellPad, top = MdMonthDimens.cellPad, bottom = MdTheme.spacing.s1),
        verticalArrangement = Arrangement.spacedBy(MdTheme.spacing.s0_5),
    ) {
        Box(
            modifier = Modifier
                .size(MdMonthDimens.desktopDayCircle)
                .clip(CircleShape)
                .background(if (cell.isToday) c.primary else androidx.compose.ui.graphics.Color.Transparent),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                cell.date.dayOfMonth.toString(),
                style = MdTheme.type.bodySm,
                color = when {
                    cell.isToday -> c.onPrimary
                    cell.inMonth -> c.text
                    else -> c.textMuted
                },
                fontWeight = if (cell.isToday) FontWeight.SemiBold else FontWeight.Normal,
            )
        }
        chips.shown.forEach { event -> Pill(event, cell, onClick = { onAction(CalendarAction.OpenEvent(event, cell.date)) }) }
        if (chips.more > 0) {
            Text(
                strings.calendar.moreEvents.fill("n" to chips.more),
                modifier = Modifier
                    .clickable { onAction(CalendarAction.OpenDay(cell.date)) }
                    .padding(horizontal = MdMonthDimens.pillPadH, vertical = MdTheme.spacing.s0_5),
                style = MdTheme.type.caption,
                color = c.textMuted,
            )
        }
    }
}

@Composable
private fun Pill(event: CalendarEvent, cell: MonthCell, onClick: () -> Unit) {
    val colors = categoryColors(event.category)
    val time = chipTime(event, cell.date)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(MdMonthDimens.pillHeight)
            .clip(RoundedCornerShape(MdTheme.radii.xs))
            .background(colors.soft)
            .clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.width(MdMonthDimens.pillBar).fillMaxHeight().background(colors.color))
        Spacer(Modifier.width(MdMonthDimens.pillPadH))
        if (time != null) {
            Text(hhmm(time), style = MdTheme.type.caption, color = colors.onSoft, fontWeight = FontWeight.Medium, maxLines = 1)
            Spacer(Modifier.width(MdMonthDimens.pillPadH))
        }
        Text(
            event.title,
            modifier = Modifier.weight(1f).padding(end = MdMonthDimens.pillPadH),
            style = MdTheme.type.caption,
            color = MdTheme.colors.text,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
