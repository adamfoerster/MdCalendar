package com.adamfoerster.mdcalendar.feature.onboarding

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.adamfoerster.mdcalendar.core.presentation.rememberFolderPicker
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun OnboardingRoot(onFinished: () -> Unit, viewModel: OnboardingViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(state.finished) { if (state.finished) onFinished() }

    val pickFolder = rememberFolderPicker { folder ->
        viewModel.onAction(OnboardingAction.FolderChosen(folder.uri, folder.label))
    }

    OnboardingScreen(
        state = state,
        onAction = viewModel::onAction,
        onPickFolder = pickFolder,
    )
}
