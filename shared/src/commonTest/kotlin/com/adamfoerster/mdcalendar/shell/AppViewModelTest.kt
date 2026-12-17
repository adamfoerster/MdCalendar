package com.adamfoerster.mdcalendar.shell

import com.adamfoerster.mdcalendar.core.i18n.Lang
import com.adamfoerster.mdcalendar.feature.FakeSettings
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AppViewModelTest {
    private fun vm(settings: FakeSettings, system: String? = "pt-BR") =
        AppViewModel(settings, systemLanguageTag = { system }, version = "0.2.0")

    @Test
    fun `follows the system language until the user chooses one`() {
        val settings = FakeSettings()
        val vm = vm(settings)
        assertEquals(Lang.PT, vm.state.value.lang)
        vm.onAction(AppAction.SetLanguage(Lang.ES))
        assertEquals(Lang.ES, vm.state.value.lang)
        assertEquals("es", settings.languageTag)
        vm.onAction(AppAction.SetLanguage(null))
        assertEquals(Lang.PT, vm.state.value.lang)
        assertEquals(null, settings.languageTag)
    }

    @Test
    fun `a saved language choice is restored`() {
        assertEquals(Lang.EN, vm(FakeSettings(languageTag = "en")).state.value.lang)
    }

    @Test
    fun `a fresh install skips the what's new popup and remembers the version`() {
        val settings = FakeSettings(onboardingDone = false)
        val vm = vm(settings)
        assertFalse(vm.state.value.releaseNotesVisible)
        assertEquals("0.2.0", settings.lastSeenVersion)
    }

    @Test
    fun `an update shows the popup until it's dismissed`() {
        val settings = FakeSettings(onboardingDone = true, lastSeenVersion = "0.1.0")
        val vm = vm(settings)
        assertTrue(vm.state.value.releaseNotesVisible)
        vm.onAction(AppAction.DismissReleaseNotes)
        assertFalse(vm.state.value.releaseNotesVisible)
        assertEquals("0.2.0", settings.lastSeenVersion)
        assertFalse(vm(settings).state.value.releaseNotesVisible)
    }

    @Test
    fun `finishing the onboarding is remembered`() {
        val settings = FakeSettings()
        val vm = vm(settings)
        vm.onAction(AppAction.OnboardingCompleted)
        assertTrue(vm.state.value.onboardingDone)
        assertTrue(settings.onboardingDone)
    }

    @Test
    fun `the release notes can be reopened from settings`() {
        val vm = vm(FakeSettings(onboardingDone = true, lastSeenVersion = "0.2.0"))
        assertFalse(vm.state.value.releaseNotesVisible)
        vm.onAction(AppAction.OpenReleaseNotes)
        assertTrue(vm.state.value.releaseNotesVisible)
    }

    @Test
    fun a_new_view_model_has_default_nav() {
        val vm = vm(FakeSettings())
        assertEquals(ShellNav(), vm.state.value.nav)
        assertFalse(vm.state.value.nav.canGoBack)
    }

    @Test
    fun selecting_search_opens_it_and_another_tab_closes_it() {
        val vm = vm(FakeSettings())
        vm.onAction(AppAction.SelectTab(ShellTab.SEARCH))
        assertTrue(vm.state.value.nav.searchOpen)
        vm.onAction(AppAction.SelectTab(ShellTab.MONTH))
        assertFalse(vm.state.value.nav.searchOpen)
    }

    @Test
    fun back_closes_settings_first_then_search() {
        val vm = vm(FakeSettings())
        vm.onAction(AppAction.SelectTab(ShellTab.SEARCH))
        vm.onAction(AppAction.OpenSettings)
        assertEquals(ShellOverlay.Settings, vm.state.value.nav.overlay)
        vm.onAction(AppAction.Back)
        assertEquals(null, vm.state.value.nav.overlay)
        assertTrue(vm.state.value.nav.searchOpen)
        vm.onAction(AppAction.Back)
        assertFalse(vm.state.value.nav.searchOpen)
        assertFalse(vm.state.value.nav.canGoBack)
    }

    @Test
    fun opening_release_notes_closes_settings() {
        val vm = vm(FakeSettings(onboardingDone = true, lastSeenVersion = "0.2.0"))
        vm.onAction(AppAction.OpenSettings)
        vm.onAction(AppAction.OpenReleaseNotes)
        assertEquals(null, vm.state.value.nav.overlay)
        assertTrue(vm.state.value.releaseNotesVisible)
    }

    @Test
    fun changing_language_keeps_nav() {
        val vm = vm(FakeSettings())
        vm.onAction(AppAction.SelectTab(ShellTab.SEARCH))
        val before = vm.state.value.nav
        vm.onAction(AppAction.SetLanguage(Lang.ES))
        assertEquals(before, vm.state.value.nav)
    }

    @Test
    fun closing_search_keeps_the_settings_overlay() {
        val vm = vm(FakeSettings())
        vm.onAction(AppAction.SelectTab(ShellTab.SEARCH))
        vm.onAction(AppAction.OpenSettings)
        vm.onAction(AppAction.CloseSearch)
        assertFalse(vm.state.value.nav.searchOpen)
        assertEquals(ShellOverlay.Settings, vm.state.value.nav.overlay)
    }

    @Test
    fun closing_search_without_an_overlay_leaves_the_calendar() {
        val vm = vm(FakeSettings())
        vm.onAction(AppAction.SelectTab(ShellTab.SEARCH))
        assertTrue(vm.state.value.nav.searchOpen)
        vm.onAction(AppAction.CloseSearch)
        assertFalse(vm.state.value.nav.searchOpen)
        assertFalse(vm.state.value.nav.canGoBack)
        vm.onAction(AppAction.CloseSearch)
        assertFalse(vm.state.value.nav.searchOpen, "closing twice is harmless")
    }
}
