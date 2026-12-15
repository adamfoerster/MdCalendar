package com.adamfoerster.mdcalendar.feature.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.adamfoerster.mdcalendar.core.domain.CalendarRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class OnboardingState(
    /** Pasta escolhida, ainda não confirmada; null = nenhuma. */
    val chosenFolderLabel: String? = null,
    val finished: Boolean = false,
)

sealed interface OnboardingAction {
    data class FolderChosen(val treeUri: String, val label: String) : OnboardingAction
    data object UseDefaultFolder : OnboardingAction
    data object Finish : OnboardingAction
}

class OnboardingViewModel(private val repository: CalendarRepository) : ViewModel() {
    private val _state = MutableStateFlow(OnboardingState())
    val state: StateFlow<OnboardingState> = _state.asStateFlow()

    fun onAction(action: OnboardingAction) {
        when (action) {
            is OnboardingAction.FolderChosen -> viewModelScope.launch {
                repository.setFolder(action.treeUri, action.label)
                _state.update { it.copy(chosenFolderLabel = action.label) }
            }
            OnboardingAction.UseDefaultFolder -> viewModelScope.launch {
                repository.setFolder(null, null)
                _state.update { it.copy(finished = true) }
            }
            OnboardingAction.Finish -> _state.update { it.copy(finished = true) }
        }
    }
}
