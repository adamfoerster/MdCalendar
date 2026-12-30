package com.adamfoerster.mdcalendar.feature.importics

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.adamfoerster.mdcalendar.core.data.markdown.DuplicatePolicy
import com.adamfoerster.mdcalendar.core.data.markdown.IcsParser
import com.adamfoerster.mdcalendar.core.data.markdown.ImportTarget
import com.adamfoerster.mdcalendar.core.data.markdown.planIcsImport
import com.adamfoerster.mdcalendar.core.data.markdown.runIcsImport
import com.adamfoerster.mdcalendar.core.domain.CalendarRepository
import com.adamfoerster.mdcalendar.core.presentation.PickedIcs
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** The import `.ics` flow: pick a file, preview what it would do, confirm. Every repository call is guarded. */
class ImportViewModel(
    private val repository: CalendarRepository,
    private val planningDispatcher: CoroutineDispatcher = Dispatchers.Default,
) : ViewModel() {

    private val _state = MutableStateFlow(ImportState())
    val state: StateFlow<ImportState> = _state.asStateFlow()

    private val _events = Channel<ImportUiEvent>(Channel.BUFFERED)
    val events: Flow<ImportUiEvent> = _events.receiveAsFlow()

    fun onAction(action: ImportAction) {
        when (action) {
            is ImportAction.FilePicked -> open(action.file)
            is ImportAction.SetTarget -> change { it.copy(target = action.target) }
            is ImportAction.SetPolicy -> change { it.copy(policy = action.policy) }
            ImportAction.Confirm -> confirm()
            ImportAction.Close -> _state.update { if (it.session?.importing == true) it else ImportState() }
        }
    }

    private fun say(event: ImportUiEvent) {
        viewModelScope.launch { _events.send(event) }
    }

    /** Changes a choice and plans again from what is already read: no file and no repository access. */
    private fun change(edit: (ImportSession) -> ImportSession) {
        _state.update { state ->
            val session = state.session?.takeIf { !it.importing } ?: return@update state
            val next = edit(session)
            state.copy(session = next.copy(plan = planIcsImport(next.raw, next.existing, next.policy, next.target)))
        }
    }

    private fun open(file: PickedIcs) {
        if (state.value.session?.importing == true) return
        val text = file.text
        if (text == null) {
            say(ImportUiEvent.ReadFailed)
            return
        }
        _state.update { it.copy(opening = true) }
        viewModelScope.launch {
            try {
                val raw = withContext(planningDispatcher) { IcsParser.parse(text).events }
                val existing = repository.listEvents()
                val plan = withContext(planningDispatcher) {
                    planIcsImport(raw, existing, DuplicatePolicy.SKIP, ImportTarget.FromFile)
                }
                _state.value = ImportState(ImportSession(file.name, file.sizeBytes, raw, existing, plan = plan))
            } catch (e: CancellationException) {
                _state.update { it.copy(opening = false) }
                throw e
            } catch (_: Exception) {
                _state.update { it.copy(opening = false) }
                _events.send(ImportUiEvent.LoadFailed)
            }
        }
    }

    private fun confirm() {
        val session = state.value.session ?: return
        if (session.importing || session.plan.toWrite == 0) return
        _state.value = ImportState(session.copy(importing = true))
        viewModelScope.launch {
            try {
                // The vault may have changed since the preview: plan again against what is there now.
                val existing = repository.listEvents()
                val plan = withContext(planningDispatcher) {
                    planIcsImport(session.raw, existing, session.policy, session.target)
                }
                if (plan.toWrite == 0) {
                    _state.value = ImportState(session.copy(existing = existing, plan = plan, importing = false))
                    return@launch
                }
                val running = session.copy(existing = existing, plan = plan, importing = true)
                _state.value = ImportState(running)
                val outcome = runIcsImport(plan, { done, _ -> _state.value = ImportState(running.copy(written = done)) }) {
                    repository.saveEvent(it)
                }
                if (outcome.created + outcome.updated > 0) {
                    _state.value = ImportState()
                    _events.send(ImportUiEvent.Done(outcome, plan.toWrite))
                } else {
                    _state.value = ImportState(session.copy(importing = false))
                    _events.send(ImportUiEvent.Failed)
                }
            } catch (e: CancellationException) {
                _state.value = ImportState(session.copy(importing = false))
                throw e
            } catch (_: Exception) {
                _state.value = ImportState(session.copy(importing = false))
                _events.send(ImportUiEvent.Failed)
            }
        }
    }
}
