package com.adamfoerster.mdcalendar.feature.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.unit.Dp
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
import com.adamfoerster.mdcalendar.core.designsystem.MdTheme
import com.adamfoerster.mdcalendar.core.domain.CalendarEvent
import com.adamfoerster.mdcalendar.core.domain.EventCategory
import com.adamfoerster.mdcalendar.core.presentation.tone
import com.adamfoerster.mdcalendar.core.domain.datetime.plusDays
import com.adamfoerster.mdcalendar.core.i18n.DateFormats
import com.adamfoerster.mdcalendar.core.i18n.strings
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime

private const val TitleRequired = "title"
private const val EndBeforeStart = "end"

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
    var category by remember { mutableStateOf(event.category) }

    var showStartPicker by remember { mutableStateOf(false) }
    var showEndPicker by remember { mutableStateOf(false) }
    var showStartTime by remember { mutableStateOf(false) }
    var showEndTime by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isNew) strings.editor.newEvent else strings.editor.editEvent) },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(strings.editor.titleLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                Row {
                    TextButton(onClick = { showStartPicker = true }) {
                        Text(DateFormats.fullDate(strings.common, startDate))
                    }
                    if (!allDay) {
                        TextButton(onClick = { showStartTime = true }) { Text(startTime) }
                    }
                }
                Row {
                    TextButton(onClick = { showEndPicker = true }) {
                        Text(if (event.end.date == startDate && event.start.date == startDate) strings.editor.until else DateFormats.fullDate(strings.common, endDate))
                    }
                    if (!allDay) {
                        TextButton(onClick = { showEndTime = true }) { Text(endTime) }
                    }
                }
                Row {
                    Text(strings.calendar.allDay, modifier = Modifier.weight(1f))
                    Switch(checked = allDay, onCheckedChange = { allDay = it })
                }
                OutlinedTextField(
                    value = location,
                    onValueChange = { location = it },
                    label = { Text(strings.editor.location) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text(strings.editor.description) },
                    modifier = Modifier.fillMaxWidth().height(100.dp),
                )
                Spacer(Modifier.height(MdTheme.spacing.s2))
                Text(strings.category.label, style = MaterialTheme.typography.labelMedium)
                CategoryChips(selected = category, onSelect = { category = it })
                if (error != null) {
                    Text(if (error == TitleRequired) strings.editor.titleRequired else strings.editor.endBeforeStart, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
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
                        error = TitleRequired
                        return@TextButton
                    }
                    if (end < start) {
                        error = EndBeforeStart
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
                            category = category,
                        )
                    )
                },
            ) { Text(strings.common.save) }
        },
        dismissButton = {
            Row {
                if (onDelete != null) {
                    TextButton(onClick = onDelete) { Text(strings.common.delete, color = MaterialTheme.colorScheme.error) }
                }
                TextButton(onClick = onDismiss) { Text(strings.common.cancel) }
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CategoryChips(selected: EventCategory?, onSelect: (EventCategory?) -> Unit) {
    val colors = FilterChipDefaults.filterChipColors(
        containerColor = MdTheme.colors.surfaceElevated,
        labelColor = MdTheme.colors.text,
        selectedContainerColor = MdTheme.colors.selected,
        selectedLabelColor = MdTheme.colors.text,
    )
    @Composable fun border(isSelected: Boolean) = FilterChipDefaults.filterChipBorder(
        enabled = true, selected = isSelected,
        borderColor = MdTheme.colors.border, selectedBorderColor = MdTheme.colors.primary,
    )
    CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides Dp.Unspecified) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(MdTheme.spacing.s2),
            verticalArrangement = Arrangement.spacedBy(MdTheme.spacing.s1),
        ) {
            FilterChip(
                selected = selected == null,
                onClick = { onSelect(null) },
                label = { Text(strings.category.none) },
                colors = colors, border = border(selected == null),
            )
            EventCategory.entries.forEach { c ->
                FilterChip(
                    selected = selected == c,
                    onClick = { onSelect(c) },
                    label = { Text(strings.category.of(c)) },
                    leadingIcon = { Box(Modifier.size(MdTheme.spacing.s2).background(MdTheme.categories[c.tone()].color, CircleShape)) },
                    colors = colors, border = border(selected == c),
                )
            }
        }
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
            ) { Text(strings.common.ok) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(strings.common.cancel) } },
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
        confirmButton = { TextButton(onClick = { onConfirm(state.hour, state.minute); onDismiss() }) { Text(strings.common.ok) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(strings.common.cancel) } },
        text = { TimePicker(state = state) },
    )
}

private fun LocalDate.toEpochMillis(): Long = toEpochDays().toLong() * 86_400_000L