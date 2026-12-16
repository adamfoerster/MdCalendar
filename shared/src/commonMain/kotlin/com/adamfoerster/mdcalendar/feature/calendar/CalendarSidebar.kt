package com.adamfoerster.mdcalendar.feature.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import com.adamfoerster.mdcalendar.core.designsystem.MdIcons
import com.adamfoerster.mdcalendar.core.designsystem.MdMonthDimens
import com.adamfoerster.mdcalendar.core.designsystem.MdTheme
import com.adamfoerster.mdcalendar.core.designsystem.components.MdIconButton
import com.adamfoerster.mdcalendar.core.designsystem.components.bottomBorder
import com.adamfoerster.mdcalendar.core.domain.EventCategory
import com.adamfoerster.mdcalendar.core.i18n.DateFormats
import com.adamfoerster.mdcalendar.core.i18n.strings
import com.adamfoerster.mdcalendar.core.presentation.categoryColors

/** d2 sidebar: a mini calendar that follows the grid month, and category counts (display only). */
@Composable
fun ColumnScope.CalendarSidebar(state: CalendarState, onAction: (CalendarAction) -> Unit) {
    val c = MdTheme.colors
    val grid = remember(state.cursor, state.dayInView, state.today, state.events, state.firstDayOfWeek, state.viewMode) {
        val selectedDays = if (state.viewMode == ViewMode.WEEK) weekDates(state) else setOf(state.dayInView)
        buildMonthGrid(state.cursor, state.today, state.dayInView, state.firstDayOfWeek, state.events, selectedDays)
    }
    val counts = remember(state.events) { categoryCounts(state.events) }
    Column(
        modifier = Modifier
            .weight(1f)
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = MdTheme.spacing.s5),
        verticalArrangement = Arrangement.spacedBy(MdTheme.spacing.s5),
    ) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Text(
                    DateFormats.monthTitle(strings.common, state.cursor.year, state.cursor.monthNumber),
                    modifier = Modifier.weight(1f),
                    style = MdTheme.type.bodySm,
                    color = c.text,
                )
                MdIconButton(MdIcons.ChevronLeft, strings.calendar.previousMonth, { onAction(CalendarAction.PreviousMonth) }, small = true)
                MdIconButton(MdIcons.ChevronRight, strings.calendar.nextMonth, { onAction(CalendarAction.NextMonth) }, small = true)
            }
            Row(modifier = Modifier.fillMaxWidth().padding(bottom = MdTheme.spacing.s1)) {
                DateFormats.weekdayLabels(strings.common.weekdaysNarrow, state.firstDayOfWeek).forEach { label ->
                    Text(
                        label,
                        modifier = Modifier.weight(1f),
                        style = MdTheme.type.caption,
                        color = c.textMuted,
                        textAlign = TextAlign.Center,
                    )
                }
            }
            grid.weeks.forEach { week ->
                Row(modifier = Modifier.fillMaxWidth().padding(vertical = MdTheme.borders.hairline)) {
                    week.forEach { cell -> MiniDay(cell, onClick = { onAction(CalendarAction.SelectDay(cell.date)) }, Modifier.weight(1f)) }
                }
            }
        }
        Column {
            Text(
                strings.calendar.calendarsHeading.uppercase(),
                style = MdTheme.type.overline,
                color = c.textMuted,
                modifier = Modifier.padding(bottom = MdTheme.spacing.s2),
            )
            val rows = EventCategory.entries.map { it as EventCategory? } + listOf(null)
            rows.forEach { category ->
                val count = counts[category] ?: 0
                if (category != null || count > 0) CalendarItem(category, count)
            }
        }
    }
}

@Composable
private fun MiniDay(cell: MonthCell, onClick: () -> Unit, modifier: Modifier) {
    val c = MdTheme.colors
    val description = DateFormats.dayHeading(strings.common, cell.date)
    Box(
        modifier = modifier
            .height(MdMonthDimens.miniDayHeight)
            .then(if (cell.inMonth) Modifier else Modifier.alpha(MdMonthDimens.outAlphaMini))
            .background(if (cell.isSelected) c.primary else Color.Transparent, RoundedCornerShape(MdTheme.radii.sm))
            .then(if (cell.isToday) Modifier.bottomBorder(MdTheme.borders.rule, c.accent) else Modifier)
            .clickable(onClick = onClick)
            .semantics(mergeDescendants = true) { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            cell.date.dayOfMonth.toString(),
            style = MdTheme.type.bodySm.copy(fontSize = MdTheme.type.caption.fontSize),
            color = if (cell.isSelected) c.onPrimary else c.text,
            fontWeight = if (cell.isToday) FontWeight.SemiBold else FontWeight.Normal,
        )
        if (cell.events.isNotEmpty()) {
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = MdMonthDimens.markInset, end = MdMonthDimens.markInset)
                    .size(MdMonthDimens.markDot)
                    .background(c.accent, RoundedCornerShape(MdMonthDimens.markDot)),
            )
        }
    }
}

@Composable
private fun CalendarItem(category: EventCategory?, count: Int) {
    val colors = categoryColors(category)
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = MdMonthDimens.calItemMinHeight),
        horizontalArrangement = Arrangement.spacedBy(MdTheme.spacing.s3),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(MdMonthDimens.categorySquare).background(colors.color, RoundedCornerShape(MdTheme.radii.xs)))
        Text(
            if (category == null) strings.category.none else strings.category.of(category),
            modifier = Modifier.weight(1f),
            style = MdTheme.type.bodySm,
            color = MdTheme.colors.text,
        )
        Text(count.toString(), style = MdTheme.type.caption, color = MdTheme.colors.textMuted)
    }
}
