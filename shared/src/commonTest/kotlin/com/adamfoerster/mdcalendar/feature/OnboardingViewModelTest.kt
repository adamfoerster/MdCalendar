package com.adamfoerster.mdcalendar.feature

import com.adamfoerster.mdcalendar.core.domain.FolderChange
import com.adamfoerster.mdcalendar.core.domain.LoadPhase
import com.adamfoerster.mdcalendar.core.domain.LoadProgress
import com.adamfoerster.mdcalendar.feature.onboarding.ImportStatus
import com.adamfoerster.mdcalendar.feature.onboarding.NoteCount
import com.adamfoerster.mdcalendar.feature.onboarding.OnboardingAction
import com.adamfoerster.mdcalendar.feature.onboarding.OnboardingFolder
import com.adamfoerster.mdcalendar.feature.onboarding.OnboardingViewModel
import kotlinx.coroutines.CompletableDeferred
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
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class OnboardingViewModelTest {
    @BeforeTest fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())
    @AfterTest fun tearDown() = Dispatchers.resetMain()

    private val ics = "BEGIN:VCALENDAR\nEND:VCALENDAR"

    private fun atStep2(fake: FakeCalendarRepository): OnboardingViewModel {
        fake.noteCounts["content://v"] = 5
        return OnboardingViewModel(fake).also { it.onAction(OnboardingAction.FolderPicked("content://v", "vault")) }
    }

    @Test
    fun `starts at step 1 of 2 with nothing chosen`() {
        val s = OnboardingViewModel(FakeCalendarRepository()).state.value
        assertEquals(1, s.step)
        assertEquals(2, s.totalSteps)
        assertNull(s.folder)
        assertFalse(s.finished)
    }

    @Test
    fun `picking a folder stores it, counts its notes and moves to step 2`() {
        val fake = FakeCalendarRepository().apply { noteCounts["content://v"] = 142 }
        val vm = OnboardingViewModel(fake)
        vm.onAction(OnboardingAction.FolderPicked("content://v", "vault"))
        assertEquals("content://v" to "vault", fake.folder)
        val s = vm.state.value
        assertEquals(2, s.step)
        assertEquals(OnboardingFolder.Chosen("vault"), s.folder)
        assertEquals(NoteCount.Found(142), s.notes)
    }

    @Test
    fun `an empty folder is found with zero notes`() {
        val fake = FakeCalendarRepository().apply { noteCounts["content://v"] = 0 }
        val vm = OnboardingViewModel(fake)
        vm.onAction(OnboardingAction.FolderPicked("content://v", "vault"))
        assertEquals(NoteCount.Found(0), vm.state.value.notes)
    }

    @Test
    fun `a folder that cannot be counted is unreadable but still moves to step 2`() {
        val fake = FakeCalendarRepository()
        val vm = OnboardingViewModel(fake)
        vm.onAction(OnboardingAction.FolderPicked("content://gone", "gone"))
        assertEquals("content://gone" to "gone", fake.folder)
        assertEquals(2, vm.state.value.step)
        assertEquals(NoteCount.Unreadable, vm.state.value.notes)
    }

    @Test
    fun `using the app folder clears the stored folder and moves to step 2`() {
        val fake = FakeCalendarRepository().apply { folder = "old" to "Old" }
        val vm = OnboardingViewModel(fake)
        vm.onAction(OnboardingAction.UseAppFolder)
        assertEquals(null to null, fake.folder)
        val s = vm.state.value
        assertEquals(2, s.step)
        assertEquals(OnboardingFolder.AppFolder, s.folder)
        assertNull(s.notes)
    }

    @Test
    fun `importing an ics reports how many events came in`() {
        val fake = FakeCalendarRepository().apply { importResult = 3 }
        val vm = atStep2(fake)
        vm.onAction(OnboardingAction.IcsPicked(ics))
        assertEquals(listOf(ics), fake.imports)
        assertEquals(ImportStatus.Imported(3), vm.state.value.import)
    }

    @Test
    fun `an ics with nothing new reports nothing new`() {
        val vm = atStep2(FakeCalendarRepository().apply { importResult = 0 })
        vm.onAction(OnboardingAction.IcsPicked(ics))
        assertEquals(ImportStatus.NothingNew, vm.state.value.import)
    }

    @Test
    fun `an unreadable ics file reports read failed and imports nothing`() {
        val fake = FakeCalendarRepository()
        val vm = atStep2(fake)
        vm.onAction(OnboardingAction.IcsPicked(null))
        assertEquals(ImportStatus.ReadFailed, vm.state.value.import)
        assertTrue(fake.imports.isEmpty())
    }

    @Test
    fun `a repository failure during import reports failed without crashing`() {
        val vm = atStep2(FakeCalendarRepository().apply { importFails = true })
        vm.onAction(OnboardingAction.IcsPicked(ics))
        assertEquals(ImportStatus.Failed, vm.state.value.import)
    }

    @Test
    fun `back from step 2 returns to step 1 keeping the folder and resetting the import`() {
        val vm = atStep2(FakeCalendarRepository().apply { importResult = 0 })
        vm.onAction(OnboardingAction.IcsPicked(ics))
        vm.onAction(OnboardingAction.Back)
        val s = vm.state.value
        assertEquals(1, s.step)
        assertEquals(OnboardingFolder.Chosen("vault"), s.folder)
        assertEquals(ImportStatus.Idle, s.import)
    }

    @Test
    fun `back is ignored once events were imported`() {
        val vm = atStep2(FakeCalendarRepository().apply { importResult = 3 })
        vm.onAction(OnboardingAction.IcsPicked(ics))
        vm.onAction(OnboardingAction.Back)
        assertEquals(2, vm.state.value.step)
        assertEquals(ImportStatus.Imported(3), vm.state.value.import)
    }

    @Test
    fun `finish works without an import`() {
        val vm = atStep2(FakeCalendarRepository())
        vm.onAction(OnboardingAction.Finish)
        assertTrue(vm.state.value.finished)
    }

    @Test
    fun `finish works after an import`() {
        val vm = atStep2(FakeCalendarRepository().apply { importResult = 2 })
        vm.onAction(OnboardingAction.IcsPicked(ics))
        vm.onAction(OnboardingAction.Finish)
        assertTrue(vm.state.value.finished)
    }

    private fun slowPick(fake: FakeCalendarRepository): Pair<OnboardingViewModel, CompletableDeferred<Unit>> {
        val gate = CompletableDeferred<Unit>()
        fake.noteCounts["content://v"] = 5
        fake.countGate = gate
        val vm = OnboardingViewModel(fake)
        vm.onAction(OnboardingAction.FolderPicked("content://v", "vault"))
        return vm to gate
    }

    @Test
    fun `state is counting while the picked folder is being counted and not after`() {
        val (vm, gate) = slowPick(FakeCalendarRepository())
        assertTrue(vm.state.value.counting)
        gate.complete(Unit)
        val s = vm.state.value
        assertFalse(s.counting)
        assertEquals(2, s.step)
        assertEquals(NoteCount.Found(5), s.notes)
    }

    @Test
    fun `using the app folder during a count is ignored so saved folder and screen agree`() {
        val fake = FakeCalendarRepository()
        val (vm, gate) = slowPick(fake)
        vm.onAction(OnboardingAction.UseAppFolder)
        gate.complete(Unit)
        assertEquals("content://v" to "vault", fake.folder)
        assertEquals(OnboardingFolder.Chosen("vault"), vm.state.value.folder)
        assertEquals(2, vm.state.value.step)
    }

    @Test
    fun `picking another folder during a count is ignored`() {
        val fake = FakeCalendarRepository().apply { noteCounts["content://w"] = 9 }
        val (vm, gate) = slowPick(fake)
        vm.onAction(OnboardingAction.FolderPicked("content://w", "other"))
        gate.complete(Unit)
        assertEquals("content://v" to "vault", fake.folder)
        assertEquals(OnboardingFolder.Chosen("vault"), vm.state.value.folder)
        assertEquals(NoteCount.Found(5), vm.state.value.notes)
    }

    @Test
    fun `the import progress of the repository shows while importing`() {
        val gate = CompletableDeferred<Unit>()
        val fake = FakeCalendarRepository().apply { importGate = gate; importResult = 3 }
        val vm = atStep2(fake)
        vm.onAction(OnboardingAction.IcsPicked(ics))
        fake.progress.value = LoadProgress(LoadPhase.IMPORTING, 1, 3)
        assertEquals(LoadProgress(LoadPhase.IMPORTING, 1, 3), vm.state.value.importProgress)
        fake.progress.value = null
        gate.complete(Unit)
        assertNull(vm.state.value.importProgress)
        assertEquals(ImportStatus.Imported(3), vm.state.value.import)
    }

    @Test
    fun `a blocked folder change is shown as a folder error on step 1`() {
        val fake = FakeCalendarRepository().apply { folderChange = FolderChange.Blocked(1); noteCounts["content://v"] = 3 }
        val vm = OnboardingViewModel(fake)
        vm.onAction(OnboardingAction.FolderPicked("content://v", "vault"))
        assertTrue(vm.state.value.folderError)
        assertEquals(1, vm.state.value.step)
        assertNull(vm.state.value.folder)
    }

    @Test
    fun `back on step 1 does nothing`() {
        val vm = OnboardingViewModel(FakeCalendarRepository())
        val before = vm.state.value
        vm.onAction(OnboardingAction.Back)
        assertEquals(before, vm.state.value)
        assertEquals(1, vm.state.value.step)
        assertFalse(vm.state.value.finished)
    }

    @Test
    fun `a setFolder failure on pick sets folderError and stays on step 1 without crashing`() {
        val fake = FakeCalendarRepository().apply { setFolderFailure = IllegalStateException("tree gone") }
        val vm = OnboardingViewModel(fake)
        vm.onAction(OnboardingAction.FolderPicked("content://v", "vault"))
        val s = vm.state.value
        assertTrue(s.folderError)
        assertFalse(s.counting)
        assertEquals(1, s.step)
        assertNull(s.folder)
    }

    @Test
    fun `a count failure on pick sets folderError and stays on step 1 without crashing`() {
        val fake = FakeCalendarRepository().apply { countFailure = IllegalStateException("boom") }
        val vm = OnboardingViewModel(fake)
        vm.onAction(OnboardingAction.FolderPicked("content://v", "vault"))
        val s = vm.state.value
        assertTrue(s.folderError)
        assertFalse(s.counting)
        assertEquals(1, s.step)
    }

    @Test
    fun `a setFolder failure on using the app folder sets folderError and stays on step 1`() {
        val fake = FakeCalendarRepository().apply { setFolderFailure = IllegalStateException("nope") }
        val vm = OnboardingViewModel(fake)
        vm.onAction(OnboardingAction.UseAppFolder)
        val s = vm.state.value
        assertTrue(s.folderError)
        assertFalse(s.counting)
        assertEquals(1, s.step)
        assertNull(s.folder)
    }

    @Test
    fun `a later successful pick clears folderError`() {
        val fake = FakeCalendarRepository().apply { setFolderFailure = IllegalStateException("x"); noteCounts["content://v"] = 3 }
        val vm = OnboardingViewModel(fake)
        vm.onAction(OnboardingAction.FolderPicked("content://v", "vault"))
        assertTrue(vm.state.value.folderError)
        fake.setFolderFailure = null
        vm.onAction(OnboardingAction.FolderPicked("content://v", "vault"))
        assertFalse(vm.state.value.folderError)
        assertEquals(2, vm.state.value.step)
    }

    @Test
    fun `a later successful app folder choice clears folderError`() {
        val fake = FakeCalendarRepository().apply { setFolderFailure = IllegalStateException("x") }
        val vm = OnboardingViewModel(fake)
        vm.onAction(OnboardingAction.UseAppFolder)
        assertTrue(vm.state.value.folderError)
        fake.setFolderFailure = null
        vm.onAction(OnboardingAction.UseAppFolder)
        assertFalse(vm.state.value.folderError)
        assertEquals(2, vm.state.value.step)
    }

    @Test
    fun `back clears folderError`() {
        val fake = FakeCalendarRepository().apply { setFolderFailure = IllegalStateException("x") }
        val vm = OnboardingViewModel(fake)
        vm.onAction(OnboardingAction.UseAppFolder)
        assertTrue(vm.state.value.folderError)
        vm.onAction(OnboardingAction.Back)
        assertFalse(vm.state.value.folderError)
        assertEquals(1, vm.state.value.step)
    }

    @Test
    fun `cancellation while counting is rethrown to the scope and counting is reset`() {
        val fake = FakeCalendarRepository().apply { countFailure = kotlinx.coroutines.CancellationException("cancelled") }
        val vm = OnboardingViewModel(fake)
        vm.onAction(OnboardingAction.FolderPicked("content://v", "vault"))
        val s = vm.state.value
        assertFalse(s.counting)
        assertFalse(s.folderError)
        assertEquals(1, s.step)
    }
}
