package com.adamfoerster.mdcalendar.feature.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.adamfoerster.mdcalendar.core.domain.CalendarEvent
import com.adamfoerster.mdcalendar.core.domain.datetime.minusDays
import com.adamfoerster.mdcalendar.core.domain.datetime.plusDays
import com.adamfoerster.mdcalendar.core.i18n.DateFormats
import com.adamfoerster.mdcalendar.core.i18n.fill
import com.adamfoerster.mdcalendar.core.i18n.strings
import kotlinx.datetime.LocalDate
import kotlinx.datetime.isoDayNumber

@Composable
fun ViewModeSelector(state: CalendarState, onAction: (CalendarAction) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        ViewModeButton(strings.calendar.viewMonth, state.viewMode == ViewMode.MONTH) { onAction(CalendarAction.SetViewMode(ViewMode.MONTH)) }
        ViewModeButton(strings.calendar.viewWeek, state.viewMode == ViewMode.WEEK) { onAction(CalendarAction.SetViewMode(ViewMode.WEEK)) }
        ViewModeButton(strings.calendar.viewDay, state.viewMode == ViewMode.DAY) { onAction(CalendarAction.SetViewMode(ViewMode.DAY)) }
    }
}

@Composable
private fun ViewModeButton(text: String, selected: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Box(
        modifier = Modifier
            .border(
                1.dp,
                if (selected) colors.primary else colors.outlineVariant,
                MaterialTheme.shapes.small,
            )
            .background(
                if (selected) colors.primaryContainer else Color.Transparent,
                MaterialTheme.shapes.small,
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 6.dp),
    ) {
        Text(
            text,
            color = if (selected) colors.onPrimaryContainer else colors.onSurface,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
        )
    }
}

/** Agrupa eventos por dia (considera eventos de vários dias). */
fun eventsByDay(events: List<CalendarEvent>): Map<LocalDate, List<CalendarEvent>> {
    val map = mutableMapOf<LocalDate, MutableList<CalendarEvent>>()
    for (e in events) {
        var d = e.start.date
        val last = e.end.date
        while (d <= last) {
            map.getOrPut(d) { mutableListOf() } += e
            d = d.plusDays(1)
        }
    }
    return map
}

@Composable
fun MonthView(state: CalendarState, onAction: (CalendarAction) -> Unit) {
    val byDay = remember(state.events) { eventsByDay(state.events) }
    val today = state.today
    val cursor = state.cursor
    val firstOfMonth = LocalDate(cursor.year, cursor.monthNumber, 1)
    // semana começa na segunda (ISO)
    val offset = (firstOfMonth.dayOfWeek.isoDayNumber - 1)
    val gridStart = firstOfMonth.minusDays(offset)

    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp)) {
        Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
            val names = strings.common.weekdaysShort
            for (i in 0..6) {
                Box(modifier = Modifier.weight(1f)) {
                    Text(
                        names[i],
                        modifier = Modifier.align(Alignment.Center),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 12.sp,
                    )
                }
            }
        }
        Column {
            var week = 0
            while (week < 6) {
                Row(modifier = Modifier.fillMaxWidth()) {
                    for (dow in 0..6) {
                        val date = gridStart.plusDays(week * 7 + dow)
                        DayCell(
                            date = date,
                            inMonth = date.monthNumber == cursor.monthNumber,
                            isToday = date == today,
                            events = byDay[date].orEmpty(),
                            onClick = { onAction(CalendarAction.OpenDay(date)) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                week++
            }
        }
    }
}

@Composable
private fun DayCell(
    date: LocalDate,
    inMonth: Boolean,
    isToday: Boolean,
    events: List<CalendarEvent>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier = modifier
            .clickable(onClick = onClick)
            .border(
                if (isToday) 1.5.dp else 0.dp,
                colors.primary,
                MaterialTheme.shapes.small,
            )
            .padding(vertical = 10.dp, horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            date.dayOfMonth.toString(),
            color = when {
                isToday -> colors.primary
                inMonth -> colors.onSurface
                else -> colors.onSurfaceVariant.copy(alpha = 0.4f)
            },
            fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal,
        )
        if (events.isNotEmpty()) {
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                events.take(3).forEach { e ->
                    Box(
                        Modifier
                            .size(6.dp)
                            .background(
                                if (e.allDay) colors.secondary else colors.primary,
                                MaterialTheme.shapes.extraSmall,
                            )
                    )
                }
                if (events.size > 3) {
                    Text("+${events.size - 3}", fontSize = 9.sp, color = colors.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
fun WeekView(state: CalendarState, onAction: (CalendarAction) -> Unit) {
    val byDay = remember(state.events) { eventsByDay(state.events) }
    val cursor = state.cursor
    // segunda-feira da semana do cursor
    val monday = cursor.minusDays(cursor.dayOfWeek.isoDayNumber - 1)
    val today = state.today

    LazyColumn(modifier = Modifier.fillMaxSize()) {
        item {
            Text(
                strings.calendar.weekOf.fill(
                    "from" to DateFormats.fullDate(strings.common, monday),
                    "to" to DateFormats.fullDate(strings.common, monday.plusDays(6)),
                ),
                modifier = Modifier.padding(16.dp),
                fontWeight = FontWeight.Bold,
            )
        }
        items((0..6).toList()) { i ->
            val date = monday.plusDays(i)
            WeekRow(date, byDay[date].orEmpty(), onAction, isToday = date == today)
        }
    }
}

@Composable
private fun WeekRow(date: LocalDate, events: List<CalendarEvent>, onAction: (CalendarAction) -> Unit, isToday: Boolean) {
    val colors = MaterialTheme.colorScheme
    OutlinedCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onAction(CalendarAction.OpenDay(date)) }
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                DateFormats.dayOfWeekShort(strings.common, date),
                modifier = Modifier.width(48.dp),
                color = if (isToday) colors.primary else colors.onSurfaceVariant,
                fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal,
            )
            Text(
                "%02d".format(date.dayOfMonth),
                modifier = Modifier.width(32.dp),
                fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal,
            )
            if (events.isEmpty()) {
                Text("—", color = colors.onSurfaceVariant)
            } else {
                Column {
                    events.take(3).forEach { e ->
                        Text(
                            buildString {
                                if (!e.allDay) append(DateFormats.time(e.start))
                                append(" ")
                                append(e.title)
                            },
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                    if (events.size > 3) Text("+${events.size - 3}", style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}

@Composable
fun DayView(state: CalendarState, onAction: (CalendarAction) -> Unit) {
    val byDay = remember(state.events) { eventsByDay(state.events) }
    val date = state.dayInView
    val today = state.today

    Column(modifier = Modifier.fillMaxSize().padding(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                DateFormats.fullDate(strings.common, date),
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f),
            )
            if (date == today) {
                Text(strings.common.today, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Medium)
            }
        }
        Spacer(Modifier.height(8.dp))
        val dayEvents = byDay[date].orEmpty().sortedBy { it.start }
        if (dayEvents.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(strings.calendar.noEventsToday, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(dayEvents) { event ->
                    EventCard(event, onAction)
                }
            }
        }
    }
}

@Composable
private fun EventCard(event: CalendarEvent, onAction: (CalendarAction) -> Unit) {
    val colors = MaterialTheme.colorScheme
    OutlinedCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onAction(CalendarAction.EditEvent(event)) },
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    event.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                val timeRange = if (event.allDay) {
                    strings.calendar.allDay
                } else {
                    "${DateFormats.time(event.start)} – ${DateFormats.time(event.end)}"
                }
                Text(
                    timeRange,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (event.allDay) colors.secondary else colors.onSurfaceVariant,
                )
                if (!event.location.isNullOrBlank()) {
                    Text(event.location.orEmpty(), style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}
