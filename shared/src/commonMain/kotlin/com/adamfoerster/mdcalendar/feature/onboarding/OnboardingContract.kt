package com.adamfoerster.mdcalendar.feature.onboarding

import com.adamfoerster.mdcalendar.core.domain.LoadProgress

/** Where the events will live, once step 1 is done. */
sealed interface OnboardingFolder {
    /** A folder the user picked; [label] is what the UI shows. */
    data class Chosen(val label: String) : OnboardingFolder

    /** The app's own folder. */
    data object AppFolder : OnboardingFolder
}

/** What was found when the chosen folder was inspected. */
sealed interface NoteCount {
    data class Found(val n: Int) : NoteCount
    data object Unreadable : NoteCount
}

/** The state of the optional `.ics` import on step 2. */
sealed interface ImportStatus {
    data object Idle : ImportStatus
    data object Importing : ImportStatus
    data class Imported(val n: Int) : ImportStatus
    data object NothingNew : ImportStatus
    data object ReadFailed : ImportStatus
    data object Failed : ImportStatus
}

data class OnboardingState(
    val step: Int = 1,
    val totalSteps: Int = 2,
    val folder: OnboardingFolder? = null,
    val notes: NoteCount? = null,
    val import: ImportStatus = ImportStatus.Idle,
    val finished: Boolean = false,
    /** True from FolderPicked until the note count ends; the folder cards are disabled meanwhile. */
    val counting: Boolean = false,
    /** Choosing the folder failed; step 1 shows an error. Cleared by the next success or Back. */
    val folderError: Boolean = false,
    /** How far the import (or the writing that follows it) is; null when there is nothing to show. */
    val importProgress: LoadProgress? = null,
)

sealed interface OnboardingAction {
    data class FolderPicked(val treeUri: String, val label: String) : OnboardingAction
    data object UseAppFolder : OnboardingAction
    data class IcsPicked(val text: String?) : OnboardingAction
    data object Back : OnboardingAction
    data object Finish : OnboardingAction
}
