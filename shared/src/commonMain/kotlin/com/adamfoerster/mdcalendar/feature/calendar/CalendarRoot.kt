package com.adamfoerster.mdcalendar.feature.calendar

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.adamfoerster.mdcalendar.core.i18n.fill
import com.adamfoerster.mdcalendar.core.i18n.strings
import com.adamfoerster.mdcalendar.core.presentation.ObserveAsEvents
import com.adamfoerster.mdcalendar.core.presentation.rememberFolderPicker
import com.adamfoerster.mdcalendar.core.presentation.rememberIcsPicker
import com.adamfoerster.mdcalendar.feature.settings.SettingsDialog
import com.adamfoerster.mdcalendar.shell.AppAction
import com.adamfoerster.mdcalendar.shell.AppState
import kotlinx.coroutines.launch
import org.koin.compose.viewmodel.koinViewModel

/** Holds the ViewModel, the platform pickers and the snackbar; everything visual is in [CalendarScreen]. */
@Composable
fun CalendarRoot(
    app: AppState,
    onAppAction: (AppAction) -> Unit,
    viewModel: CalendarViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var settingsOpen by remember { mutableStateOf(false) }
    val t = strings.calendar
    val scope = rememberCoroutineScope()

    ObserveAsEvents(viewModel.events) { event ->
        val message = when (event) {
            is CalendarUiEvent.Imported -> t.imported.fill("n" to event.count)
            CalendarUiEvent.AllAlreadyExist -> t.allAlreadyExist
            CalendarUiEvent.NoEventsInFile -> t.noEventsInFile
            CalendarUiEvent.ReadFailed -> t.readFailed
            CalendarUiEvent.FolderChanged -> t.folderChanged
            CalendarUiEvent.UsingDefaultFolder -> t.usingDefaultFolder
            CalendarUiEvent.SaveFailed -> t.saveFailed
        }
        scope.launch { snackbarHostState.showSnackbar(message) }
    }

    val pickIcs = rememberIcsPicker { text -> viewModel.onAction(CalendarAction.ImportIcs(text)) }
    val pickFolder = rememberFolderPicker { folder ->
        viewModel.onAction(CalendarAction.SetFolder(folder.uri, folder.label))
    }

    CalendarScreen(
        state = state,
        snackbarHostState = snackbarHostState,
        onAction = viewModel::onAction,
        onImport = pickIcs,
        onOpenSettings = { settingsOpen = true },
    )

    if (settingsOpen) {
        SettingsDialog(
            folderLabel = state.folderLabel,
            languageOverride = app.languageOverride,
            version = app.version,
            onPickFolder = { settingsOpen = false; pickFolder() },
            onUseDefaultFolder = { settingsOpen = false; viewModel.onAction(CalendarAction.UseDefaultFolder) },
            onSetLanguage = { onAppAction(AppAction.SetLanguage(it)) },
            onOpenReleaseNotes = { settingsOpen = false; onAppAction(AppAction.OpenReleaseNotes) },
            onDismiss = { settingsOpen = false },
        )
    }
}
