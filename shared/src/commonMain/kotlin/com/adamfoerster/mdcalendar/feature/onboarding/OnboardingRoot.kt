package com.adamfoerster.mdcalendar.feature.onboarding

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.adamfoerster.mdcalendar.core.presentation.PlatformBackHandler
import com.adamfoerster.mdcalendar.core.presentation.rememberFolderPicker
import com.adamfoerster.mdcalendar.core.presentation.rememberIcsPicker
import com.adamfoerster.mdcalendar.core.presentation.formFactorFor
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun OnboardingRoot(onFinished: () -> Unit, viewModel: OnboardingViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(state.finished) { if (state.finished) onFinished() }

    val pickFolder = rememberFolderPicker { folder ->
        viewModel.onAction(OnboardingAction.FolderPicked(folder.uri, folder.label))
    }
    val pickIcs = rememberIcsPicker { viewModel.onAction(OnboardingAction.IcsPicked(it.text)) }

    PlatformBackHandler(
        enabled = state.step == 2 && state.import !is ImportStatus.Imported && state.import !is ImportStatus.Importing,
    ) { viewModel.onAction(OnboardingAction.Back) }

    BoxWithConstraints {
        OnboardingScreen(
            state = state,
            formFactor = formFactorFor(maxWidth.value.toInt(), maxHeight.value.toInt()),
            onAction = viewModel::onAction,
            onPickFolder = pickFolder,
            onPickIcs = pickIcs,
        )
    }
}
