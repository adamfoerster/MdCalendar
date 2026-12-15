package com.adamfoerster.mdcalendar.feature

import com.adamfoerster.mdcalendar.feature.onboarding.OnboardingAction
import com.adamfoerster.mdcalendar.feature.onboarding.OnboardingViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class OnboardingViewModelTest {
    @BeforeTest fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())
    @AfterTest fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `choosing a folder stores it but waits for the user to finish`() {
        val repo = FakeCalendarRepository()
        val vm = OnboardingViewModel(repo)
        vm.onAction(OnboardingAction.FolderChosen("content://tree/x", "Agenda"))
        assertEquals("content://tree/x" to "Agenda", repo.folder)
        assertEquals("Agenda", vm.state.value.chosenFolderLabel)
        assertFalse(vm.state.value.finished)
        vm.onAction(OnboardingAction.Finish)
        assertTrue(vm.state.value.finished)
    }

    @Test
    fun `using the default folder finishes straight away`() {
        val repo = FakeCalendarRepository().apply { folder = "old" to "Old" }
        val vm = OnboardingViewModel(repo)
        vm.onAction(OnboardingAction.UseDefaultFolder)
        assertEquals(null to null, repo.folder)
        assertTrue(vm.state.value.finished)
    }
}
