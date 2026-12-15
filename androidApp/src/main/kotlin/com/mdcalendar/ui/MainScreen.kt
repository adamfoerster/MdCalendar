package com.mdcalendar.ui

import com.mdcalendar.shared.util.plusDays
import com.mdcalendar.shared.util.minusDays
import com.mdcalendar.shared.util.plusMonths
import com.mdcalendar.shared.util.minusMonths
import kotlinx.datetime.isoDayNumber
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mdcalendar.shared.io.IcsParser
import com.mdcalendar.shared.model.CalendarEvent
import com.mdcalendar.shared.storage.SafHelpers
import com.mdcalendar.shared.util.DateFormats
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.number

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(state: CalendarState) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var folderDialog by remember { mutableStateOf(false) }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val text = context.contentResolver.openInputStream(uri)
                    ?.bufferedReader()?.use { it.readText() }
                if (text == null) {
                    state.showMessage("Não foi possível ler o arquivo.")
                } else {
                    val result = IcsParser.parse(text)
                    if (result.events.isEmpty()) {
                        state.showMessage("Nenhum evento encontrado no .ics.")
                    } else {
                        val imported = state.repository.importIcs(text)
                        state.refresh()
                        state.showMessage(
                            if (imported > 0) "Importados $imported evento(s)."
                            else "Todos os eventos já existem."
                        )
                    }
                }
            }
        }
    }

    val folderPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree(),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                state.repository.setFolder(uri.toString(), SafHelpers.treeLabel(context, uri))
                state.refresh()
                state.showMessage("Pasta alterada.")
            }
        }
    }

    LaunchedEffect(state.message) {
        val msg = state.message
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            state.message = null
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(DateFormats.monthTitle(state.cursor.year, state.cursor.monthNumber)) },
                navigationIcon = {
                    Row {
                        IconButton(onClick = { state.cursor = state.cursor.minusMonths(1) }) {
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Mês anterior")
                        }
                        IconButton(onClick = { state.cursor = state.cursor.plusMonths(1) }) {
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Próximo mês")
                        }
                    }
                },
                actions = {
                    IconButton(onClick = {
                        state.cursor = com.mdcalendar.shared.util.todayLocal()
                        state.selectedDay = state.cursor
                    }) {
                        Text("Hoje", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Medium)
                    }
                    IconButton(onClick = { importLauncher.launch(arrayOf("text/*")) }) {
                        Icon(Icons.Default.Upload, contentDescription = "Importar .ics")
                    }
                    IconButton(onClick = { folderDialog = true }) {
                        Icon(Icons.Default.Folder, contentDescription = "Pasta")
                    }
                },
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    val day = state.selectedDay ?: state.cursor
                    state.editingEvent = CalendarEvent(
                        id = "",
                        title = "",
                        start = kotlinx.datetime.LocalDateTime(day, kotlinx.datetime.LocalTime(9, 0)),
                        end = kotlinx.datetime.LocalDateTime(day, kotlinx.datetime.LocalTime(10, 0)),
                    )
                },
            ) {
                Icon(Icons.Default.Add, contentDescription = "Novo evento")
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { padding ->
        Column(modifier = Modifier.padding(padding).fillMaxSize()) {
            ViewModeSelector(state)
            when (state.viewMode) {
                ViewMode.MONTH -> MonthView(state)
                ViewMode.WEEK -> WeekView(state)
                ViewMode.DAY -> DayView(state)
            }
        }
    }

    // Diálogo de pasta
    if (folderDialog) {
        val label = remember { mutableStateOf<String?>(null) }
        LaunchedEffect(Unit) { label.value = state.repository.activeFolderLabel() }
        AlertDialog(
            onDismissRequest = { folderDialog = false },
            title = { Text("Pasta do calendário") },
            text = {
                Text(
                    "Os arquivos Markdown são salvos em:\n" +
                        (label.value ?: "Pasta padrão do app (arquivos internos)") + "\n\n" +
                        "Você pode escolher outra pasta no dispositivo ou voltar ao padrão."
                )
            },
            confirmButton = {
                TextButton(onClick = { folderDialog = false }) { Text("Fechar") }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = {
                        folderDialog = false
                        folderPicker.launch(null)
                    }) { Text("Escolher pasta…") }
                    TextButton(onClick = {
                        folderDialog = false
                        scope.launch {
                            state.repository.setFolder(null, null)
                            state.refresh()
                            state.showMessage("Usando pasta padrão do app.")
                        }
                    }) { Text("Usar padrão") }
                }
            },
        )
    }

    // Editor de evento
    state.editingEvent?.let { event ->
        EventEditorDialog(
            event = event,
            isNew = event.id.isEmpty(),
            onDismiss = { state.editingEvent = null },
            onSave = { saved ->
                scope.launch {
                    state.repository.saveEvent(saved)
                    state.refresh()
                    state.editingEvent = null
                }
            },
            onDelete = if (event.id.isNotEmpty()) {
                {
                    scope.launch {
                        state.repository.deleteEvent(event)
                        state.refresh()
                        state.editingEvent = null
                    }
                }
            } else null,
        )
    }
}

@Composable
private fun ViewModeSelector(state: CalendarState) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        ViewModeButton("Mês", state.viewMode == ViewMode.MONTH) { state.viewMode = ViewMode.MONTH }
        ViewModeButton("Semana", state.viewMode == ViewMode.WEEK) { state.viewMode = ViewMode.WEEK }
        ViewModeButton("Dia", state.viewMode == ViewMode.DAY) { state.viewMode = ViewMode.DAY }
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
fun MonthView(state: CalendarState) {
    val byDay = remember(state.events.value) { eventsByDay(state.events.value) }
    val today = com.mdcalendar.shared.util.todayLocal()
    val cursor = state.cursor
    val firstOfMonth = LocalDate(cursor.year, cursor.monthNumber, 1)
    // semana começa na segunda (ISO)
    val offset = (firstOfMonth.dayOfWeek.isoDayNumber - 1)
    val gridStart = firstOfMonth.minusDays(offset)

    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp)) {
        Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
            val names = listOf("Seg", "Ter", "Qua", "Qui", "Sex", "Sáb", "Dom")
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
                            onClick = {
                                state.selectedDay = date
                                state.cursor = date
                                state.viewMode = ViewMode.DAY
                            },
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
fun WeekView(state: CalendarState) {
    val byDay = remember(state.events.value) { eventsByDay(state.events.value) }
    val cursor = state.cursor
    // segunda-feira da semana do cursor
    val monday = cursor.minusDays(cursor.dayOfWeek.isoDayNumber - 1)
    val today = com.mdcalendar.shared.util.todayLocal()

    LazyColumn(modifier = Modifier.fillMaxSize()) {
        item {
            Text(
                "Semana de ${DateFormats.fullDate(monday)} a ${DateFormats.fullDate(monday.plusDays(6))}",
                modifier = Modifier.padding(16.dp),
                fontWeight = FontWeight.Bold,
            )
        }
        items((0..6).toList()) { i ->
            val date = monday.plusDays(i)
            WeekRow(date, byDay[date].orEmpty(), state, isToday = date == today)
        }
    }
}

@Composable
private fun WeekRow(date: LocalDate, events: List<CalendarEvent>, state: CalendarState, isToday: Boolean) {
    val colors = MaterialTheme.colorScheme
    OutlinedCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable {
                    state.selectedDay = date
                    state.viewMode = ViewMode.DAY
                }
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                DateFormats.dayOfWeekShort(date),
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
fun DayView(state: CalendarState) {
    val byDay = remember(state.events.value) { eventsByDay(state.events.value) }
    val date = state.selectedDay ?: state.cursor
    val today = com.mdcalendar.shared.util.todayLocal()

    Column(modifier = Modifier.fillMaxSize().padding(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                DateFormats.fullDate(date),
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f),
            )
            if (date == today) {
                Text("Hoje", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Medium)
            }
        }
        Spacer(Modifier.height(8.dp))
        val dayEvents = byDay[date].orEmpty().sortedBy { it.start }
        if (dayEvents.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Nenhum evento neste dia", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(dayEvents) { event ->
                    EventCard(event, state)
                }
            }
        }
    }
}

@Composable
private fun EventCard(event: CalendarEvent, state: CalendarState) {
    val colors = MaterialTheme.colorScheme
    OutlinedCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable {
                // abrir editor: reutiliza o estado de edição via callback simples
                state.editingEvent = event
            },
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
                    "Dia inteiro"
                } else {
                    "${DateFormats.time(event.start)} – ${DateFormats.time(event.end)}"
                }
                Text(
                    timeRange,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (event.allDay) colors.secondary else colors.onSurfaceVariant,
                )
                if (!event.location.isNullOrBlank()) {
                    Text(event.location!!, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}
