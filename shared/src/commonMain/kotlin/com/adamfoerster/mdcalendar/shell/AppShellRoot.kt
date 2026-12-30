package com.adamfoerster.mdcalendar.shell

import com.adamfoerster.mdcalendar.core.presentation.FormFactor
import com.adamfoerster.mdcalendar.core.presentation.formFactorFor
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.adamfoerster.mdcalendar.core.designsystem.MdTheme
import com.adamfoerster.mdcalendar.core.domain.CurrentTime
import com.adamfoerster.mdcalendar.core.domain.EventCategory
import org.koin.compose.koinInject
import com.adamfoerster.mdcalendar.core.i18n.strings
import com.adamfoerster.mdcalendar.core.presentation.ObserveAsEvents
import com.adamfoerster.mdcalendar.core.presentation.PlatformBackHandler
import com.adamfoerster.mdcalendar.core.presentation.rememberFolderPicker
import com.adamfoerster.mdcalendar.core.presentation.eventSnackbarBottom
import com.adamfoerster.mdcalendar.core.presentation.rememberIcsPicker
import com.adamfoerster.mdcalendar.feature.calendar.CalendarAction
import com.adamfoerster.mdcalendar.feature.calendar.CalendarBody
import com.adamfoerster.mdcalendar.feature.calendar.CalendarDialogs
import com.adamfoerster.mdcalendar.feature.calendar.CalendarScreen
import com.adamfoerster.mdcalendar.feature.calendar.CalendarSidebar
import com.adamfoerster.mdcalendar.feature.calendar.CalendarToolbarNav
import com.adamfoerster.mdcalendar.feature.calendar.CalendarViewModel
import com.adamfoerster.mdcalendar.feature.calendar.DesktopEditorModal
import com.adamfoerster.mdcalendar.feature.calendar.PhoneEditorScreen
import com.adamfoerster.mdcalendar.feature.calendar.PhoneEventScreen
import com.adamfoerster.mdcalendar.feature.calendar.editorSnackbarBottom
import com.adamfoerster.mdcalendar.feature.calendar.calendarMessage
import com.adamfoerster.mdcalendar.feature.calendar.calendarMessageDuration
import com.adamfoerster.mdcalendar.feature.importics.DesktopImportModal
import com.adamfoerster.mdcalendar.feature.importics.ImportAction
import com.adamfoerster.mdcalendar.feature.importics.ImportUiEvent
import com.adamfoerster.mdcalendar.feature.importics.ImportViewModel
import com.adamfoerster.mdcalendar.feature.importics.PhoneImportScreen
import com.adamfoerster.mdcalendar.feature.importics.importUiMessage
import com.adamfoerster.mdcalendar.feature.search.DesktopSearchPanel
import com.adamfoerster.mdcalendar.feature.search.PhoneSearchScreen
import com.adamfoerster.mdcalendar.feature.search.SearchAction
import com.adamfoerster.mdcalendar.feature.search.SearchUiEvent
import com.adamfoerster.mdcalendar.feature.search.SearchViewModel
import com.adamfoerster.mdcalendar.feature.settings.SettingsDialog
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.koin.compose.viewmodel.koinViewModel

private const val MINUTE_MILLIS = 60_000L
private const val SYNC_MILLIS = 30_000L

/**
 * Holds the calendar, import and search ViewModels, the platform pickers and the snackbar; picks the phone or desktop shell
 * from the window size and routes tabs, Settings and Back.
 */
@Composable
fun AppShellRoot(
    app: AppState,
    onAppAction: (AppAction) -> Unit,
    viewModel: CalendarViewModel = koinViewModel(),
    importViewModel: ImportViewModel = koinViewModel(),
    searchViewModel: SearchViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val importState by importViewModel.state.collectAsStateWithLifecycle()
    val searchState by searchViewModel.state.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val t = strings.calendar
    val allStrings = strings
    val scope = rememberCoroutineScope()

    ObserveAsEvents(viewModel.events) { event ->
        val message = calendarMessage(event, t)
        val duration = calendarMessageDuration(event)
        scope.launch { snackbarHostState.showSnackbar(message, duration = duration) }
    }
    ObserveAsEvents(importViewModel.events) { event ->
        val message = importUiMessage(event, allStrings)
        // The notes are on disk: the calendar reads them again before the message is gone.
        if (event is ImportUiEvent.Done) viewModel.onAction(CalendarAction.Refresh)
        scope.launch { snackbarHostState.showSnackbar(message) }
    }

    // Search filters what the calendar already loaded (it never reads the vault) and searches the calendar names of the language in use.
    LaunchedEffect(state.events) { searchViewModel.onAction(SearchAction.SetEvents(state.events)) }
    LaunchedEffect(allStrings) {
        searchViewModel.onAction(SearchAction.SetCategoryNames(EventCategory.entries.associateWith { allStrings.category.of(it) }))
    }
    val focusManager = LocalFocusManager.current

    // Tick when the screen starts and then at every whole minute, while it is started. STARTED, not RESUMED:
    // on Compose desktop RESUMED means the window is focused, which would freeze the now-line when it is not.
    val currentTime = koinInject<CurrentTime>()
    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(lifecycleOwner) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                viewModel.onAction(CalendarAction.Tick)
                searchViewModel.onAction(SearchAction.Tick)
                val t = currentTime()
                delay(MINUTE_MILLIS - (t.second * 1000L + t.nanosecond / 1_000_000L))
            }
        }
    }

    // The folder is looked at when the app comes to the front and every 30 s; what waits is written then and on leaving.
    LaunchedEffect(lifecycleOwner) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            viewModel.onAction(CalendarAction.Flush)
            try {
                while (true) {
                    viewModel.onAction(CalendarAction.Sync)
                    delay(SYNC_MILLIS)
                }
            } finally {
                viewModel.onAction(CalendarAction.Flush)
            }
        }
    }

    val pickIcs = rememberIcsPicker { importViewModel.onAction(ImportAction.FilePicked(it)) }
    val pickFolder = rememberFolderPicker { folder ->
        viewModel.onAction(CalendarAction.SetFolder(folder.uri, folder.label))
    }

    BoxWithConstraints {
        val form = formFactorFor(maxWidth.value.toInt(), maxHeight.value.toInt())
        ObserveAsEvents(searchViewModel.events) { event ->
            when (event) {
                is SearchUiEvent.Open -> {
                    // The keyboard goes down: the event page (phone) or the day view (desktop) takes over.
                    focusManager.clearFocus()
                    val route = routeSearchResult(form, event.event)
                    route.app?.let(onAppAction)
                    viewModel.onAction(route.calendar)
                }
            }
        }
        AppShell(
            formFactor = form,
            nav = app.nav,
            viewMode = state.viewMode,
            folderLabel = state.folderLabel,
            snackbarHostState = snackbarHostState,
            onSelectTab = { tab ->
                onAppAction(AppAction.SelectTab(tab))
                tab.viewMode?.let { viewModel.onAction(CalendarAction.SetViewMode(it)) }
            },
            onNewEvent = { viewModel.onAction(CalendarAction.NewEvent) },
            onImport = pickIcs,
            onOpenSettings = { onAppAction(AppAction.OpenSettings) },
            onCloseSearch = { onAppAction(AppAction.Back) },
            toolbarLeading = { CalendarToolbarNav(state, viewModel::onAction) },
            sidebarContent = { CalendarSidebar(state, viewModel::onAction) },
            calendarContent = {
                if (form == FormFactor.PHONE) {
                    CalendarScreen(
                        state = state,
                        onAction = viewModel::onAction,
                        onImport = pickIcs,
                        onOpenSettings = { onAppAction(AppAction.OpenSettings) },
                    )
                } else {
                    CalendarBody(state, viewModel::onAction)
                }
            },
            status = { StatusStrip(state.progress, state.pendingWrites, importState.opening) },
            searchContent = {
                if (form == FormFactor.PHONE) {
                    PhoneSearchScreen(searchState, searchViewModel::onAction, WindowInsets.navigationBars)
                } else {
                    DesktopSearchPanel(searchState, searchViewModel::onAction)
                }
            },
            searchShortcutEnabled = acceptsSearchShortcut(
                nav = app.nav,
                editorOpen = state.editor != null,
                importOpen = importState.session != null,
                deleteAsked = state.pendingDelete != null,
                editAsked = state.pendingEdit != null,
            ),
        )

        PlatformBackHandler(enabled = app.nav.canGoBack) { onAppAction(AppAction.Back) }

        // m5: on the phone the open event is a full page over the whole shell (no tab bar, no FAB), with its own snackbar.
        val eventPage = form == FormFactor.PHONE && state.openEvent != null
        if (eventPage) {
            PhoneEventScreen(
                state,
                viewModel::onAction,
                // The page covers the shell: a refused write is still told here.
                status = { if (state.pendingWrites.failing) StatusStrip(null, state.pendingWrites, openingIcs = false) },
            )
            SnackbarHost(
                snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = eventSnackbarBottom(WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding())),
            )
        }
        // After the handler above, so it wins: Back closes the event page and leaves the tab, day and scroll as they were.
        PlatformBackHandler(enabled = eventPage) { viewModel.onAction(CalendarAction.CloseEvent) }

        // m6 / d5: the editor goes over everything, the Event page included, with its own snackbar above the footer.
        val editorOpen = state.editor != null
        if (editorOpen) {
            if (form == FormFactor.PHONE) {
                PhoneEditorScreen(state, viewModel::onAction)
                SnackbarHost(
                    snackbarHostState,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(
                            bottom = editorSnackbarBottom(
                                WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding(),
                                WindowInsets.ime.asPaddingValues().calculateBottomPadding(),
                            ),
                        ),
                )
            } else {
                DesktopEditorModal(state, viewModel::onAction)
                SnackbarHost(
                    snackbarHostState,
                    modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = MdTheme.spacing.s5),
                )
            }
        }
        // Declared after the handler above, so it wins: Back closes the date picker, then the discard question, then the editor.
        PlatformBackHandler(enabled = form == FormFactor.PHONE && editorOpen) { viewModel.onAction(CalendarAction.EditorBack) }

        // m7 / d6: the import preview goes over everything, with its own snackbar above the footer.
        val importOpen = importState.session != null
        if (importOpen) {
            if (form == FormFactor.PHONE) {
                PhoneImportScreen(importState, state.folderLabel, importViewModel::onAction, pickIcs)
                SnackbarHost(
                    snackbarHostState,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = eventSnackbarBottom(WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding())),
                )
            } else {
                DesktopImportModal(importState, state.folderLabel, importViewModel::onAction, pickIcs)
                SnackbarHost(
                    snackbarHostState,
                    modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = MdTheme.spacing.s5),
                )
            }
        }
        // Declared last, so it wins: Back closes the import page; while it is importing Back is taken and does nothing.
        PlatformBackHandler(enabled = form == FormFactor.PHONE && importOpen) { importViewModel.onAction(ImportAction.Close) }
    }

    CalendarDialogs(state, viewModel::onAction)

    if (app.nav.overlay == ShellOverlay.Settings) {
        SettingsDialog(
            folderLabel = state.folderLabel,
            languageOverride = app.languageOverride,
            version = app.version,
            waiting = state.pendingWrites.count,
            onPickFolder = { onAppAction(AppAction.CloseSettings); pickFolder() },
            onUseDefaultFolder = {
                onAppAction(AppAction.CloseSettings)
                viewModel.onAction(CalendarAction.UseDefaultFolder)
            },
            onSetLanguage = { onAppAction(AppAction.SetLanguage(it)) },
            onOpenReleaseNotes = { onAppAction(AppAction.OpenReleaseNotes) },
            onDismiss = { onAppAction(AppAction.CloseSettings) },
        )
    }
}
