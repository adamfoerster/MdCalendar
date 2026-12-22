package com.adamfoerster.mdcalendar.feature.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.adamfoerster.mdcalendar.core.designsystem.MdDayDimens
import com.adamfoerster.mdcalendar.core.designsystem.MdMonthDimens
import com.adamfoerster.mdcalendar.core.designsystem.MdShellDimens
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
        events.forEach { AgendaRow(it, onClick = { onAction(CalendarAction.OpenEvent(it)) }, compact = true, day = day.date) }
    }
}

/** d3: header with the days, an all-day row and the hourly time grid with side-by-side overlaps and the now-line. */
@Composable
fun DesktopWeekBoard(state: CalendarState, onAction: (CalendarAction) -> Unit) {
    val week = rememberWeek(state)
    Column(modifier = Modifier.fillMaxSize()) {
        WeekHeader(week, onAction)
        AllDayRow(week, onAction)
        key(week.first().date) {
            TimeGrid(
                days = week,
                today = state.today,
                now = state.now,
                hourHeight = MdWeekDimens.hourHeight,
                selectedEventId = null,
                onEventClick = { event, day -> onAction(CalendarAction.OpenEvent(event, day)) },
                modifier = Modifier.weight(1f),
            )
        }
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
                chips.shown.forEach { event -> AllDayChip(event, onClick = { onAction(CalendarAction.OpenEvent(event, day.date)) }) }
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

/**
 * An all-day event chip. The week's is one line; the phone Day's ([trailingLabel] given) is roomier, wraps its title and ends
 * with the label. [selected] draws the ring of the event open in the desktop panel.
 */
@Composable
internal fun AllDayChip(
    event: CalendarEvent,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    trailingLabel: String? = null,
) {
    val colors = categoryColors(event.category)
    val roomy = trailingLabel != null
    val shape = RoundedCornerShape(MdTheme.radii.xs)
    // The roomy chip keeps its 28dp look but its tap target is the 44dp+ box around it.
    Box(
        modifier = modifier
            .then(if (roomy) Modifier.heightIn(min = MdShellDimens.iconButton).clickable(onClick = onClick) else Modifier),
        contentAlignment = Alignment.CenterStart,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
                .heightIn(min = if (roomy) MdDayDimens.allDayChipMinHeight else MdWeekDimens.allDayChipMinHeight)
                .clip(shape)
                .background(colors.soft)
                .selectionRing(selected, shape)
                .then(if (roomy) Modifier else Modifier.clickable(onClick = onClick)),
        ) {
            Box(Modifier.width(MdMonthDimens.pillBar).fillMaxHeight().background(colors.color))
            Row(
                modifier = Modifier
                    .weight(1f)
                    .padding(
                        horizontal = if (roomy) MdDayDimens.allDayChipPadH else MdWeekDimens.allDayChipPadH,
                        vertical = if (roomy) MdDayDimens.allDayChipPadV else MdWeekDimens.allDayChipPadV,
                    ),
                horizontalArrangement = Arrangement.spacedBy(MdTheme.spacing.s2),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(MdMonthDimens.categorySquare).background(colors.color, RoundedCornerShape(MdTheme.radii.xs)))
                Text(
                    event.title,
                    modifier = Modifier.weight(1f),
                    style = MdTheme.type.caption.copy(
                        fontSize = if (roomy) MdDayDimens.allDayChipTextSize else MdWeekDimens.allDayChipTextSize,
                        lineHeight = if (roomy) MdDayDimens.allDayChipTextLine else MdWeekDimens.allDayChipTextLine,
                    ),
                    fontWeight = FontWeight.Medium,
                    color = MdTheme.colors.text,
                    maxLines = if (roomy) Int.MAX_VALUE else 1,
                    overflow = if (roomy) TextOverflow.Clip else TextOverflow.Ellipsis,
                )
                if (trailingLabel != null) {
                    Text(trailingLabel, style = MdTheme.type.caption, color = MdTheme.colors.textMuted)
                }
            }
        }
    }
}

/** The 2dp primary ring (`.sel-ev`) of the event that is open in the desktop panel. */
@Composable
private fun Modifier.selectionRing(selected: Boolean, shape: Shape): Modifier =
    if (selected) border(MdDayDimens.selectedRing, MdTheme.colors.primary, shape) else this

/**
 * The hourly time grid shared by Week (7 columns) and Day (1 column): hour labels, hairlines, blocks side by side where they
 * overlap, and the now-line on today. [bottomPadding] leaves room under the 23:00 slot (the phone FAB).
 */
@Composable
internal fun TimeGrid(
    days: List<WeekDay>,
    today: LocalDate,
    now: LocalTime?,
    hourHeight: Dp,
    selectedEventId: String?,
    onEventClick: (CalendarEvent, LocalDate) -> Unit,
    modifier: Modifier,
    bottomPadding: Dp = 0.dp,
    selectedOccurrence: LocalDate? = null,
) {
    val c = MdTheme.colors
    val density = LocalDensity.current
    val gridHeight = hourHeight * HOURS
    val startHour = remember(days) { scrollStartHour(days) }
    val initialScroll = with(density) {
        gridScrollOffset(startHour, hourHeight.toPx(), MdWeekDimens.hourLabelNudge.toPx()).roundToInt()
    }
    val scroll = rememberScrollState(initialScroll)
    val label = MdTheme.type.caption.copy(fontFeatureSettings = "tnum")
    val hairline = MdTheme.borders.hairline
    val gutterWidth = MdWeekDimens.gutterWidth
    Row(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(scroll)
            .height(gridHeight + bottomPadding)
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
                    DateFormats.time(LocalDateTime(days.first().date, LocalTime(h, 0))),
                    modifier = Modifier
                        .offset(y = hourHeight * h - MdWeekDimens.hourLabelNudge)
                        .width(MdWeekDimens.hourLabelWidth)
                        .padding(end = MdWeekDimens.hourLabelPadEnd),
                    style = label,
                    color = c.textMuted,
                    textAlign = TextAlign.End,
                    maxLines = 1,
                )
            }
        }
        days.forEach { day ->
            DayColumn(
                day, today, now, hourHeight, selectedEventId, selectedOccurrence, onEventClick,
                Modifier.weight(1f).height(gridHeight),
            )
        }
    }
}

@Composable
private fun DayColumn(
    day: WeekDay,
    today: LocalDate,
    now: LocalTime?,
    hourHeight: Dp,
    selectedEventId: String?,
    selectedOccurrence: LocalDate?,
    onEventClick: (CalendarEvent, LocalDate) -> Unit,
    modifier: Modifier,
) {
    val c = MdTheme.colors
    val blocks = remember(day.date, day.timed) { layoutTimed(day.date, day.timed) }
    val nowAt = nowMinute(day.date, today, now)
    BoxWithConstraints(modifier = modifier.startBorder(MdTheme.borders.hairline, c.border)) {
        val usable = maxWidth - MdWeekDimens.blockInsetStart - MdWeekDimens.blockInsetEnd
        blocks.forEach { block ->
            val width = usable / block.columns
            EventBlock(
                block,
                modifier = Modifier
                    .offset(
                        x = MdWeekDimens.blockInsetStart + width * block.column,
                        y = hourOffset(block.startMinute, hourHeight) + MdWeekDimens.blockGap,
                    )
                    .width(width)
                    .height(hourOffset(maxOf(block.endMinute - block.startMinute, 30), hourHeight) - MdWeekDimens.blockGap * 2),
                selected = block.event.id == selectedEventId && block.event.occurrence == selectedOccurrence,
                onClick = { onEventClick(block.event, day.date) },
            )
        }
        if (nowAt != null) {
            Box(
                Modifier
                    .offset(y = hourOffset(nowAt, hourHeight) - MdWeekDimens.nowLine / 2)
                    .fillMaxWidth()
                    .height(MdWeekDimens.nowLine)
                    .background(c.error),
            )
            Box(
                Modifier
                    .offset(x = -MdWeekDimens.nowDot / 2, y = hourOffset(nowAt, hourHeight) - MdWeekDimens.nowDot / 2)
                    .size(MdWeekDimens.nowDot)
                    .background(c.error, CircleShape),
            )
        }
    }
}

private fun hourOffset(minutes: Int, hourHeight: Dp): Dp = hourHeight * (minutes / 60f)

@Composable
private fun EventBlock(block: TimedBlock, modifier: Modifier, selected: Boolean, onClick: () -> Unit) {
    val colors = categoryColors(block.event.category)
    val showTime = blockShowsTime(block)
    val time = strings.common.rangePattern.fill(
        "from" to DateFormats.time(block.event.start),
        "to" to DateFormats.time(block.event.end),
    )
    val description = "${block.event.title}, $time"
    val shape = RoundedCornerShape(MdTheme.radii.xs)
    Row(
        modifier = modifier
            .clip(shape)
            .background(colors.soft)
            .selectionRing(selected, shape)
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
