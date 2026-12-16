package com.adamfoerster.mdcalendar.feature.calendar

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.adamfoerster.mdcalendar.core.domain.CalendarEvent
import com.adamfoerster.mdcalendar.core.i18n.DateFormats
import com.adamfoerster.mdcalendar.core.i18n.strings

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
