package com.adamfoerster.mdcalendar.shell

import androidx.lifecycle.ViewModel
import com.adamfoerster.mdcalendar.AppVersion
import com.adamfoerster.mdcalendar.core.domain.AppSettings
import com.adamfoerster.mdcalendar.core.i18n.Lang
import com.adamfoerster.mdcalendar.core.i18n.langFromTag
import com.adamfoerster.mdcalendar.core.i18n.resolveLang
import com.adamfoerster.mdcalendar.core.releasenotes.shouldShowReleaseNotes
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class AppState(
    val onboardingDone: Boolean,
    /** A escolha do usuário; null = seguir o idioma do sistema. */
    val languageOverride: Lang?,
    val lang: Lang,
    val releaseNotesVisible: Boolean,
    val version: String = AppVersion.NAME,
    val nav: ShellNav = ShellNav(),
)

sealed interface AppAction {
    data object OnboardingCompleted : AppAction
    data class SetLanguage(val lang: Lang?) : AppAction
    data object OpenReleaseNotes : AppAction
    data object DismissReleaseNotes : AppAction
    data class SelectTab(val tab: ShellTab) : AppAction
    data object OpenSettings : AppAction
    data object CloseSettings : AppAction
    data object Back : AppAction

    /** Closes Search only, whatever else is open (a result was opened on the desktop). */
    data object CloseSearch : AppAction
}

/** Estado do app inteiro: onboarding, idioma e a tela "Novidades". */
class AppViewModel(
    private val settings: AppSettings,
    private val systemLanguageTag: () -> String?,
    private val version: String = AppVersion.NAME,
) : ViewModel() {

    private val _state = MutableStateFlow(initialState())
    val state: StateFlow<AppState> = _state.asStateFlow()

    private fun initialState(): AppState {
        val override = settings.languageTag?.let(::langFromTag)
        return AppState(
            onboardingDone = settings.onboardingDone,
            languageOverride = override,
            lang = resolveLang(override, systemLanguageTag()),
            releaseNotesVisible = shouldShowReleaseNotes(version, settings.lastSeenVersion, settings.onboardingDone),
            version = version,
        ).also {
            // A fresh install has nothing to catch up on: remember this version straight away.
            if (settings.lastSeenVersion == null && !settings.onboardingDone) settings.lastSeenVersion = version
        }
    }

    fun onAction(action: AppAction) {
        when (action) {
            AppAction.OnboardingCompleted -> {
                settings.onboardingDone = true
                settings.lastSeenVersion = version
                _state.update { it.copy(onboardingDone = true) }
            }
            is AppAction.SetLanguage -> {
                settings.languageTag = action.lang?.tag
                _state.update {
                    it.copy(languageOverride = action.lang, lang = resolveLang(action.lang, systemLanguageTag()))
                }
            }
            AppAction.OpenReleaseNotes -> _state.update {
                it.copy(releaseNotesVisible = true, nav = it.nav.copy(overlay = null))
            }
            is AppAction.SelectTab -> _state.update {
                it.copy(nav = it.nav.copy(searchOpen = action.tab == ShellTab.SEARCH))
            }
            AppAction.OpenSettings -> _state.update { it.copy(nav = it.nav.copy(overlay = ShellOverlay.Settings)) }
            AppAction.CloseSettings -> _state.update { it.copy(nav = it.nav.copy(overlay = null)) }
            AppAction.Back -> _state.update {
                val nav = it.nav
                it.copy(nav = if (nav.overlay != null) nav.copy(overlay = null) else nav.copy(searchOpen = false))
            }
            AppAction.CloseSearch -> _state.update { it.copy(nav = it.nav.copy(searchOpen = false)) }
            AppAction.DismissReleaseNotes -> {
                settings.lastSeenVersion = version
                _state.update { it.copy(releaseNotesVisible = false) }
            }
        }
    }
}
