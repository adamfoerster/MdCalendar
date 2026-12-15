package com.mdcalendar.ui

import com.mdcalendar.shared.util.plusDays
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mdcalendar.shared.model.CalendarEvent
import com.mdcalendar.shared.util.DateFormats
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EventEditorDialog(
    event: CalendarEvent,
    isNew: Boolean,
    onDismiss: () -> Unit,
    onSave: (CalendarEvent) -> Unit,
    onDelete: (() -> Unit)? = null,
) {
    var title by remember { mutableStateOf(event.title) }
    var startDate by remember { mutableStateOf(event.start.date) }
    var endDate by remember { mutableStateOf(event.end.date) }
    var startTime by remember { mutableStateOf("%02d:%02d".format(event.start.hour, event.start.minute)) }
    var endTime by remember { mutableStateOf("%02d:%02d".format(event.end.hour, event.end.minute)) }
    var allDay by remember { mutableStateOf(event.allDay) }
    var location by remember { mutableStateOf(event.location ?: "") }
    var description by remember { mutableStateOf(event.description ?: "") }

    var showStartPicker by remember { mutableStateOf(false) }
    var showEndPicker by remember { mutableStateOf(false) }
    var showStartTime by remember { mutableStateOf(false) }
    var showEndTime by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isNew) "Novo evento" else "Editar evento") },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Título *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                Row {
                    TextButton(onClick = { showStartPicker = true }) {
                        Text(DateFormats.fullDate(startDate))
                    }
                    if (!allDay) {
                        TextButton(onClick = { showStartTime = true }) { Text(startTime) }
                    }
                }
                Row {
                    TextButton(onClick = { showEndPicker = true }) {
                        Text(if (event.end.date == startDate && event.start.date == startDate) "até" else DateFormats.fullDate(endDate))
                    }
                    if (!allDay) {
                        TextButton(onClick = { showEndTime = true }) { Text(endTime) }
                    }
                }
                Row {
                    Text("Dia inteiro", modifier = Modifier.weight(1f))
                    Switch(checked = allDay, onCheckedChange = { allDay = it })
                }
                OutlinedTextField(
                    value = location,
                    onValueChange = { location = it },
                    label = { Text("Local") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Descrição (Markdown)") },
                    modifier = Modifier.fillMaxWidth().height(100.dp),
                )
                if (error != null) {
                    Text(error ?: "", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val (sh, sm) = parseTime(startTime)
                    val (eh, em) = parseTime(endTime)
                    val start = if (allDay) {
                        LocalDateTime(startDate, LocalTime(0, 0))
                    } else LocalDateTime(startDate, LocalTime(sh, sm))
                    val end = if (allDay) {
                        val endD = if (endDate <= startDate) startDate.plusDays(1) else endDate.plusDays(1)
                        LocalDateTime(endD, LocalTime(0, 0))
                    } else LocalDateTime(endDate, LocalTime(eh, em))
                    if (title.isBlank()) {
                        error = "Informe um título."
                        return@TextButton
                    }
                    if (end < start) {
                        error = "Término antes do início."
                        return@TextButton
                    }
                    onSave(
                        event.copy(
                            id = event.id.ifBlank { CalendarEvent.newId() },
                            title = title.trim(),
                            start = start,
                            end = end,
                            location = location.trim().takeIf { it.isNotEmpty() },
                            description = description.trim().takeIf { it.isNotEmpty() },
                            allDay = allDay,
                        )
                    )
                },
            ) { Text("Salvar") }
        },
        dismissButton = {
            Row {
                if (onDelete != null) {
                    TextButton(onClick = onDelete) { Text("Excluir", color = MaterialTheme.colorScheme.error) }
                }
                TextButton(onClick = onDismiss) { Text("Cancelar") }
            }
        },
    )

    if (showStartPicker) {
        DatePickerDialogInternal(
            initial = startDate,
            onDismiss = { showStartPicker = false },
            onConfirm = { showStartPicker = false; startDate = it; if (endDate < it) endDate = it },
        )
    }
    if (showEndPicker) {
        DatePickerDialogInternal(
            initial = endDate,
            onDismiss = { showEndPicker = false },
            onConfirm = { showEndPicker = false; endDate = it },
        )
    }
    if (showStartTime) {
        TimePickerDialogInternal(
            initialHour = parseTime(startTime).first,
            initialMinute = parseTime(startTime).second,
            onDismiss = { showStartTime = false },
            onConfirm = { h, m -> showStartTime = false; startTime = "%02d:%02d".format(h, m) },
        )
    }
    if (showEndTime) {
        TimePickerDialogInternal(
            initialHour = parseTime(endTime).first,
            initialMinute = parseTime(endTime).second,
            onDismiss = { showEndTime = false },
            onConfirm = { h, m -> showEndTime = false; endTime = "%02d:%02d".format(h, m) },
        )
    }
}

private fun parseTime(text: String): Pair<Int, Int> {
    val parts = text.split(":")
    val h = parts.getOrNull(0)?.toIntOrNull()?.coerceIn(0, 23) ?: 9
    val m = parts.getOrNull(1)?.toIntOrNull()?.coerceIn(0, 59) ?: 0
    return Pair(h, m)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DatePickerDialogInternal(
    initial: LocalDate,
    onDismiss: () -> Unit,
    onConfirm: (LocalDate) -> Unit,
) {
    val state = rememberDatePickerState(initialSelectedDateMillis = initial.toEpochMillis())
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    val millis = state.selectedDateMillis
                    if (millis != null) onConfirm(LocalDate.fromEpochDays((millis / 86_400_000L).toInt()))
                    else onConfirm(initial)
                    onDismiss()
                },
            ) { Text("OK") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    ) {
        DatePicker(state = state)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TimePickerDialogInternal(
    initialHour: Int,
    initialMinute: Int,
    onDismiss: () -> Unit,
    onConfirm: (Int, Int) -> Unit,
) {
    val state = rememberTimePickerState(initialHour = initialHour, initialMinute = initialMinute, is24Hour = true)
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { TextButton(onClick = { onConfirm(state.hour, state.minute); onDismiss() }) { Text("OK") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
        text = { TimePicker(state = state) },
    )
}

private fun LocalDate.toEpochMillis(): Long = toEpochDays().toLong() * 86_400_000L