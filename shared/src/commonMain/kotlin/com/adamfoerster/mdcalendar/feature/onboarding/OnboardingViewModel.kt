package com.adamfoerster.mdcalendar.feature.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.adamfoerster.mdcalendar.core.domain.CalendarRepository
import com.adamfoerster.mdcalendar.core.domain.FolderChange
import com.adamfoerster.mdcalendar.core.domain.LoadPhase
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Every result is persistent state the screen shows, so there is no one-off UiEvent. */
class OnboardingViewModel(private val repository: CalendarRepository) : ViewModel() {
    private val _state = MutableStateFlow(OnboardingState())
    val state: StateFlow<OnboardingState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            repository.progress.collect { progress ->
                _state.update {
                    val shows = it.import is ImportStatus.Importing || progress?.phase == LoadPhase.WRITING
                    it.copy(importProgress = progress.takeIf { shows })
                }
            }
        }
    }

    fun onAction(action: OnboardingAction) {
        when (action) {
            is OnboardingAction.FolderPicked -> if (!_state.value.counting) viewModelScope.launch {
                _state.update { it.copy(counting = true) }
                try {
                    if (repository.setFolder(action.treeUri, action.label) is FolderChange.Blocked) {
                        _state.update { it.copy(counting = false, step = 1, folderError = true) }
                        return@launch
                    }
                    val count = repository.countMarkdownNotes(action.treeUri)
                    _state.update {
                        it.copy(
                            counting = false,
                            folderError = false,
                            step = 2,
                            folder = OnboardingFolder.Chosen(action.label),
                            notes = count?.let(NoteCount::Found) ?: NoteCount.Unreadable,
                            import = ImportStatus.Idle,
                        )
                    }
                } catch (e: CancellationException) {
                    _state.update { it.copy(counting = false) }
                    throw e
                } catch (e: Exception) {
                    _state.update { it.copy(counting = false, step = 1, folderError = true) }
                }
            }
            OnboardingAction.UseAppFolder -> if (!_state.value.counting) viewModelScope.launch {
                try {
                    if (repository.setFolder(null, null) is FolderChange.Blocked) {
                        _state.update { it.copy(step = 1, folderError = true) }
                        return@launch
                    }
                    _state.update {
                        it.copy(
                            step = 2, folderError = false, folder = OnboardingFolder.AppFolder,
                            notes = null, import = ImportStatus.Idle,
                        )
                    }
                } catch (e: CancellationException) {
                    _state.update { it.copy(counting = false) }
                    throw e
                } catch (e: Exception) {
                    _state.update { it.copy(counting = false, step = 1, folderError = true) }
                }
            }
            is OnboardingAction.IcsPicked -> importIcs(action.text)
            OnboardingAction.Back -> _state.update {
                // Events already imported would stay behind in a folder the user then leaves.
                if (it.step != 2 || it.import is ImportStatus.Imported || it.import is ImportStatus.Importing) it.copy(folderError = false)
                else it.copy(step = 1, import = ImportStatus.Idle, folderError = false)
            }
            OnboardingAction.Finish -> _state.update { it.copy(finished = true) }
        }
    }

    private fun importIcs(text: String?) {
        if (text == null) {
            _state.update { it.copy(import = ImportStatus.ReadFailed) }
            return
        }
        _state.update { it.copy(import = ImportStatus.Importing) }
        viewModelScope.launch {
            val result = try {
                val n = repository.importIcs(text)
                if (n > 0) ImportStatus.Imported(n) else ImportStatus.NothingNew
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                ImportStatus.Failed
            }
            _state.update { it.copy(import = result, importProgress = null) }
        }
    }
}
