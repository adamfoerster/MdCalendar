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
}
