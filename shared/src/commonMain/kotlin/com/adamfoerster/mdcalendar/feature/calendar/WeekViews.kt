package com.adamfoerster.mdcalendar.feature.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import com.adamfoerster.mdcalendar.core.designsystem.MdMonthDimens
import com.adamfoerster.mdcalendar.core.designsystem.MdTheme
import com.adamfoerster.mdcalendar.core.designsystem.MdWeekDimens
import com.adamfoerster.mdcalendar.core.designsystem.components.MdBadge
import com.adamfoerster.mdcalendar.core.designsystem.components.bottomBorder
import com.adamfoerster.mdcalendar.core.designsystem.components.startBorder
import com.adamfoerster.mdcalendar.core.domain.CalendarEvent
import com.adamfoerster.mdcalendar.core.i18n.DateFormats
import com.adamfoerster.mdcalendar.core.i18n.fill
import com.adamfoerster.mdcalendar.core.i18n.strings
import com.adamfoerster.mdcalendar.core.presentation.categoryColors
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime

private const val HOURS = 24

@Composable
private fun rememberWeek(state: CalendarState): List<WeekDay> =
    remember(state.dayInView, state.today, state.events, state.firstDayOfWeek) {
        buildWeek(state.dayInView, state.today, state.dayInView, state.firstDayOfWeek, state.events)
    }

/** The week's 7 dates, for the sidebar mini calendar. */
fun weekDates(state: CalendarState): Set<LocalDate> =
    buildWeek(state.dayInView, state.today, state.dayInView, state.firstDayOfWeek, emptyList()).map { it.date }.toSet()

private fun WeekDay.events(): List<CalendarEvent> = allDay + timed

/** m3: a strip of the week's days and the agenda of all seven days below it. */
@Composable
fun PhoneWeekPage(state: CalendarState, onAction: (CalendarAction) -> Unit) {
    val week = rememberWeek(state)
    val c = MdTheme.colors
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val labels = DateFormats.weekdayLabels(strings.common.weekdaysShort, state.firstDayOfWeek)
    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(c.surface)
                .padding(horizontal = MdMonthDimens.phoneSidePad)
                .padding(bottom = MdWeekDimens.phoneStripPadBottom),
        ) {
            Row(modifier = Modifier.fillMaxWidth().padding(vertical = MdTheme.spacing.s2)) {
                labels.forEach { label ->
                    Text(
                        label.uppercase(),
                        modifier = Modifier.weight(1f),
                        style = MdTheme.type.overline,
                        color = c.textMuted,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                    )
                }
            }
            Row(modifier = Modifier.fillMaxWidth()) {
                week.forEachIndexed { index, day ->
                    val cell = MonthCell(day.date, inMonth = true, isToday = day.isToday, isSelected = day.isSelected, events = day.events())
                    PhoneDayCell(
                        cell,
                        onClick = {
                            onAction(CalendarAction.SelectDay(day.date))
                            scope.launch { listState.animateScrollToItem(index) }
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            state = listState,
            contentPadding = PaddingValues(
                start = MdMonthDimens.phoneSidePad,
                end = MdMonthDimens.phoneSidePad,
                bottom = MdMonthDimens.agendaFabClearance,
            ),
        ) {
            items(week.size) { index -> DayAgenda(week[index], onAction) }
        }
    }
}

@Composable
private fun DayAgenda(day: WeekDay, onAction: (CalendarAction) -> Unit) {
    val c = MdTheme.colors
    val events = day.events()
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = MdWeekDimens.phoneDayHeadingPadTop, bottom = MdTheme.spacing.s2),
            horizontalArrangement = Arrangement.spacedBy(MdTheme.spacing.s2),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(DateFormats.weekdayDay(strings.common, day.date), style = MdTheme.type.h4, color = c.text)
            if (day.isToday) MdBadge(strings.common.today, accent = true)
        }
        if (events.isEmpty()) {
            Text(
                strings.calendar.noEventsToday,
                modifier = Modifier.padding(vertical = MdTheme.spacing.s2),
                style = MdTheme.type.bodySm,
                color = c.textMuted,
            )
        }
        events.forEach { AgendaRow(it, onClick = { onAction(CalendarAction.EditEvent(it)) }, compact = true, day = day.date) }
    }
}

/** d3: header with the days, an all-day row and the hourly time grid with side-by-side overlaps and the now-line. */
@Composable
fun DesktopWeekBoard(state: CalendarState, onAction: (CalendarAction) -> Unit) {
    val week = rememberWeek(state)
    Column(modifier = Modifier.fillMaxSize()) {
        WeekHeader(week, onAction)
        AllDayRow(week, onAction)
        key(week.first().date) { TimeGrid(week, state, onAction, modifier = Modifier.weight(1f)) }
    }
}

@Composable
private fun WeekHeader(week: List<WeekDay>, onAction: (CalendarAction) -> Unit) {
    val c = MdTheme.colors
    Row(modifier = Modifier.fillMaxWidth().background(c.surface).bottomBorder(MdTheme.borders.hairline, c.border)) {
        Spacer(Modifier.width(MdWeekDimens.gutterWidth))
        week.forEach { day ->
            val description = DateFormats.dayHeading(strings.common, day.date)
            Row(
                modifier = Modifier
                    .weight(1f)
                    .background(if (day.isSelected && !day.isToday) c.selected else Color.Transparent)
                    .startBorder(MdTheme.borders.hairline, c.border)
                    .clickable { onAction(CalendarAction.SelectDay(day.date)) }
                    .semantics(mergeDescendants = true) { contentDescription = description }
                    .padding(start = MdWeekDimens.headerPadH, end = MdWeekDimens.headerPadH, top = MdWeekDimens.headerPadTop, bottom = MdWeekDimens.headerPadBottom),
                horizontalArrangement = Arrangement.spacedBy(MdTheme.spacing.s2),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    DateFormats.dayOfWeekShort(strings.common, day.date).uppercase(),
                    style = MdTheme.type.overline,
                    color = c.textMuted,
                    maxLines = 1,
                )
                Box(
                    modifier = Modifier
                        .size(MdMonthDimens.desktopDayCircle)
                        .clip(CircleShape)
                        .background(if (day.isToday) c.primary else Color.Transparent),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        day.date.day.toString(),
                        style = MdTheme.type.bodySm,
                        color = if (day.isToday) c.onPrimary else c.text,
                        fontWeight = if (day.isToday) FontWeight.SemiBold else FontWeight.Normal,
                    )
                }
            }
        }
    }
}

@Composable
private fun AllDayRow(week: List<WeekDay>, onAction: (CalendarAction) -> Unit) {
    val c = MdTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .heightIn(min = MdWeekDimens.allDayRowMinHeight)
            .background(c.surface)
            .bottomBorder(MdTheme.borders.hairline, c.border),
    ) {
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
        week.forEach { day ->
            val chips = chipsFor(day.allDay)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .startBorder(MdTheme.borders.hairline, c.border)
                    .padding(horizontal = MdWeekDimens.allDayCellPadH, vertical = MdWeekDimens.allDayCellPadV),
                verticalArrangement = Arrangement.spacedBy(MdTheme.spacing.s0_5),
            ) {
                chips.shown.forEach { event -> AllDayChip(event, onClick = { onAction(CalendarAction.EditEvent(event)) }) }
                if (chips.more > 0) {
                    Text(
                        strings.calendar.moreEvents.fill("n" to chips.more),
                        modifier = Modifier
                            .heightIn(min = MdWeekDimens.moreMinHeight)
                            .clickable { onAction(CalendarAction.OpenDay(day.date)) }
                            .padding(horizontal = MdMonthDimens.pillPadH, vertical = MdTheme.spacing.s0_5),
                        style = MdTheme.type.caption,
                        color = c.textMuted,
                    )
                }
            }
        }
    }
}

@Composable
private fun AllDayChip(event: CalendarEvent, onClick: () -> Unit) {
    val colors = categoryColors(event.category)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .heightIn(min = MdWeekDimens.allDayChipMinHeight)
            .clip(RoundedCornerShape(MdTheme.radii.xs))
            .background(colors.soft)
            .clickable(onClick = onClick),
    ) {
        Box(Modifier.width(MdMonthDimens.pillBar).fillMaxHeight().background(colors.color))
        Row(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = MdWeekDimens.allDayChipPadH, vertical = MdWeekDimens.allDayChipPadV),
            horizontalArrangement = Arrangement.spacedBy(MdTheme.spacing.s2),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(MdMonthDimens.categorySquare).background(colors.color, RoundedCornerShape(MdTheme.radii.xs)))
            Text(
                event.title,
                modifier = Modifier.weight(1f),
                style = MdTheme.type.caption.copy(
                    fontSize = MdWeekDimens.allDayChipTextSize,
                    lineHeight = MdWeekDimens.allDayChipTextLine,
                ),
                fontWeight = FontWeight.Medium,
                color = MdTheme.colors.text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun TimeGrid(week: List<WeekDay>, state: CalendarState, onAction: (CalendarAction) -> Unit, modifier: Modifier) {
    val c = MdTheme.colors
    val density = LocalDensity.current
    val gridHeight = MdWeekDimens.hourHeight * HOURS
    val startHour = remember(week) { scrollStartHour(week) }
    val initialScroll = with(density) {
        gridScrollOffset(startHour, MdWeekDimens.hourHeight.toPx(), MdWeekDimens.hourLabelNudge.toPx()).roundToInt()
    }
    val scroll = rememberScrollState(initialScroll)
    val label = MdTheme.type.caption.copy(fontFeatureSettings = "tnum")
    val hairline = MdTheme.borders.hairline
    val hourHeight = MdWeekDimens.hourHeight
    val gutterWidth = MdWeekDimens.gutterWidth
    Row(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(scroll)
            .height(gridHeight)
            .drawBehind {
                val gutter = gutterWidth.toPx()
                for (h in 1 until HOURS) {
                    drawRect(c.border, Offset(gutter, hourHeight.toPx() * h), Size(size.width - gutter, hairline.toPx()))
                }
            },
    ) {
        Box(modifier = Modifier.width(MdWeekDimens.gutterWidth).height(gridHeight)) {
            for (h in 1 until HOURS) {
                Text(
                    DateFormats.time(LocalDateTime(week.first().date, LocalTime(h, 0))),
                    modifier = Modifier
                        .offset(y = MdWeekDimens.hourHeight * h - MdWeekDimens.hourLabelNudge)
                        .width(MdWeekDimens.hourLabelWidth)
                        .padding(end = MdWeekDimens.hourLabelPadEnd),
                    style = label,
                    color = c.textMuted,
                    textAlign = TextAlign.End,
                    maxLines = 1,
                )
            }
        }
        week.forEach { day ->
            DayColumn(day, state, onAction, Modifier.weight(1f).height(gridHeight))
        }
    }
}

@Composable
private fun DayColumn(day: WeekDay, state: CalendarState, onAction: (CalendarAction) -> Unit, modifier: Modifier) {
    val c = MdTheme.colors
    val blocks = remember(day.date, day.timed) { layoutTimed(day.date, day.timed) }
    val nowAt = nowMinute(day.date, state.today, state.now)
    BoxWithConstraints(modifier = modifier.startBorder(MdTheme.borders.hairline, c.border)) {
        val usable = maxWidth - MdWeekDimens.blockInsetStart - MdWeekDimens.blockInsetEnd
        blocks.forEach { block ->
            val width = usable / block.columns
            EventBlock(
                block,
                modifier = Modifier
                    .offset(
                        x = MdWeekDimens.blockInsetStart + width * block.column,
                        y = hourOffset(block.startMinute) + MdWeekDimens.blockGap,
                    )
                    .width(width)
                    .height(hourOffset(maxOf(block.endMinute - block.startMinute, 30)) - MdWeekDimens.blockGap * 2),
                onClick = { onAction(CalendarAction.EditEvent(block.event)) },
            )
        }
        if (nowAt != null) {
            Box(
                Modifier
                    .offset(y = hourOffset(nowAt) - MdWeekDimens.nowLine / 2)
                    .fillMaxWidth()
                    .height(MdWeekDimens.nowLine)
                    .background(c.error),
            )
            Box(
                Modifier
                    .offset(x = -MdWeekDimens.nowDot / 2, y = hourOffset(nowAt) - MdWeekDimens.nowDot / 2)
                    .size(MdWeekDimens.nowDot)
                    .background(c.error, CircleShape),
            )
        }
    }
}

private fun hourOffset(minutes: Int): Dp = MdWeekDimens.hourHeight * (minutes / 60f)

@Composable
private fun EventBlock(block: TimedBlock, modifier: Modifier, onClick: () -> Unit) {
    val colors = categoryColors(block.event.category)
    val showTime = blockShowsTime(block)
    val time = strings.common.rangePattern.fill(
        "from" to DateFormats.time(block.event.start),
        "to" to DateFormats.time(block.event.end),
    )
    val description = "${block.event.title}, $time"
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(MdTheme.radii.xs))
            .background(colors.soft)
            .clickable(onClick = onClick)
            .semantics(mergeDescendants = true) { contentDescription = description },
    ) {
        Box(Modifier.width(MdWeekDimens.blockBar).fillMaxHeight().background(colors.color))
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(
                    horizontal = if (showTime) MdWeekDimens.blockPadH else MdWeekDimens.compactPadH,
                    vertical = if (showTime) MdWeekDimens.blockPadV else MdWeekDimens.compactPadV,
                ),
        ) {
            Text(
                block.event.title,
                style = MdTheme.type.caption.copy(
                    fontSize = if (showTime) MdWeekDimens.blockTitleSize else MdWeekDimens.compactTitleSize,
                    lineHeight = if (showTime) MdWeekDimens.blockTitleLine else MdWeekDimens.compactTitleLine,
                ),
                fontWeight = FontWeight.SemiBold,
                color = MdTheme.colors.text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (showTime) {
                Text(
                    time,
                    style = MdTheme.type.caption.copy(
                        fontSize = MdWeekDimens.blockTimeSize,
                        lineHeight = MdWeekDimens.blockTimeLine,
                        fontFeatureSettings = "tnum",
                    ),
                    color = colors.onSoft,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
