package com.adamfoerster.mdcalendar.feature.calendar

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import com.adamfoerster.mdcalendar.core.i18n.DateFormats
import com.adamfoerster.mdcalendar.core.i18n.strings

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarScreen(
    state: CalendarState,
    snackbarHostState: SnackbarHostState,
    onAction: (CalendarAction) -> Unit,
    onImport: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val t = strings.calendar
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(DateFormats.monthTitle(strings.common, state.cursor.year, state.cursor.monthNumber))
                },
                navigationIcon = {
                    Row {
                        IconButton(onClick = { onAction(CalendarAction.PreviousMonth) }) {
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = t.previousMonth)
                        }
                        IconButton(onClick = { onAction(CalendarAction.NextMonth) }) {
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = t.nextMonth)
                        }
                    }
                },
                actions = {
                    TextButton(onClick = { onAction(CalendarAction.GoToToday) }) {
                        Text(strings.common.today, fontWeight = FontWeight.Medium)
                    }
                    IconButton(onClick = onImport) {
                        Icon(Icons.Default.Upload, contentDescription = t.importIcs)
                    }
                    IconButton(onClick = onOpenSettings) {
                        Icon(Icons.Default.Settings, contentDescription = t.settings)
                    }
                },
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { onAction(CalendarAction.NewEvent) }) {
                Icon(Icons.Default.Add, contentDescription = t.newEvent)
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { padding ->
        Column(modifier = Modifier.padding(padding).fillMaxSize()) {
            ViewModeSelector(state, onAction)
            when (state.viewMode) {
                ViewMode.MONTH -> MonthView(state, onAction)
                ViewMode.WEEK -> WeekView(state, onAction)
                ViewMode.DAY -> DayView(state, onAction)
            }
        }
    }

    state.editing?.let { event ->
        EventEditorDialog(
            event = event,
            isNew = event.id.isEmpty(),
            onDismiss = { onAction(CalendarAction.DismissEditor) },
            onSave = { onAction(CalendarAction.SaveEvent(it)) },
            onDelete = if (event.id.isNotEmpty()) ({ onAction(CalendarAction.DeleteEvent(event)) }) else null,
        )
    }
}
