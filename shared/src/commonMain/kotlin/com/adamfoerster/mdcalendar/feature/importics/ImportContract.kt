package com.adamfoerster.mdcalendar.feature.importics

import com.adamfoerster.mdcalendar.core.data.markdown.DuplicatePolicy
import com.adamfoerster.mdcalendar.core.data.markdown.IcsParser
import com.adamfoerster.mdcalendar.core.data.markdown.ImportOutcome
import com.adamfoerster.mdcalendar.core.data.markdown.ImportPlan
import com.adamfoerster.mdcalendar.core.data.markdown.ImportTarget
import com.adamfoerster.mdcalendar.core.domain.CalendarEvent
import com.adamfoerster.mdcalendar.core.presentation.PickedIcs

/** The page (phone) or modal (desktop) is shown if and only if [session] is not null. */
data class ImportState(
    val session: ImportSession? = null,
    /** A picked file is being read and planned. */
    val opening: Boolean = false,
)

/** An open import: the file, what was parsed and what the vault held, the choices, and the plan they give. */
data class ImportSession(
    val fileName: String,
    val sizeBytes: Long?,
    val raw: List<IcsParser.RawEvent>,
    val existing: List<CalendarEvent>,
    val target: ImportTarget = ImportTarget.FromFile,
    val policy: DuplicatePolicy = DuplicatePolicy.SKIP,
    val plan: ImportPlan,
    val importing: Boolean = false,
    /** How many events of the plan were queued so far. */
    val written: Int = 0,
)

sealed interface ImportAction {
    /** A file came from the picker: opens the preview, or replaces the one that is open. */
    data class FilePicked(val file: PickedIcs) : ImportAction
    data class SetTarget(val target: ImportTarget) : ImportAction
    data class SetPolicy(val policy: DuplicatePolicy) : ImportAction
    data object Confirm : ImportAction
    data object Close : ImportAction
}

/** One-off events; the text comes from the shell, which knows the language. */
sealed interface ImportUiEvent {
    data object ReadFailed : ImportUiEvent
    data object LoadFailed : ImportUiEvent
    data object Failed : ImportUiEvent
    data class Done(val outcome: ImportOutcome, val total: Int) : ImportUiEvent
}
