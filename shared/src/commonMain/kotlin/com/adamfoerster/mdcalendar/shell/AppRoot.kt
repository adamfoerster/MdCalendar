package com.adamfoerster.mdcalendar.shell

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.adamfoerster.mdcalendar.core.designsystem.MdCalendarTheme
import com.adamfoerster.mdcalendar.core.i18n.LocalStrings
import com.adamfoerster.mdcalendar.core.i18n.stringsFor
import com.adamfoerster.mdcalendar.core.presentation.ReleaseNotesDialog
import com.adamfoerster.mdcalendar.feature.calendar.CalendarRoot
import com.adamfoerster.mdcalendar.feature.onboarding.OnboardingRoot
import org.koin.compose.viewmodel.koinViewModel

/** Composition root of the UI: language, theme, onboarding vs. calendar, and the "What's new" popup. */
@Composable
fun AppRoot(viewModel: AppViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val strings = remember(state.lang) { stringsFor(state.lang) }

    CompositionLocalProvider(LocalStrings provides strings) {
        MdCalendarTheme {
            if (!state.onboardingDone) {
                OnboardingRoot(onFinished = { viewModel.onAction(AppAction.OnboardingCompleted) })
            } else {
                CalendarRoot(app = state, onAppAction = viewModel::onAction)
                if (state.releaseNotesVisible) {
                    ReleaseNotesDialog(
                        version = state.version,
                        lang = state.lang,
                        onDismiss = { viewModel.onAction(AppAction.DismissReleaseNotes) },
                    )
                }
            }
        }
    }
}
