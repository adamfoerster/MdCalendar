package com.adamfoerster.mdcalendar.feature.importics

import com.adamfoerster.mdcalendar.core.data.markdown.ImportOutcome
import com.adamfoerster.mdcalendar.core.i18n.ImportStrings
import com.adamfoerster.mdcalendar.core.i18n.Strings
import com.adamfoerster.mdcalendar.core.i18n.fill

private const val KB = 1024L
private const val MB = KB * 1024

/** "900 B", "14 KB", "1.5 MB": whole bytes below 1 KB, then whole KB (rounded up), then MB with one decimal (a trailing zero dropped). */
fun formatFileSize(bytes: Long, decimalSeparator: String): String {
    val kb = (bytes + KB - 1) / KB
    return when {
        bytes < KB -> "$bytes B"
        kb < KB -> "$kb KB"
        else -> {
            val tenths = (bytes * 10 + MB / 2) / MB
            val whole = tenths / 10
            val fraction = tenths % 10
            if (fraction == 0L) "$whole MB" else "$whole$decimalSeparator$fraction MB"
        }
    }
}

/** The snackbar text of a one-off import event. */
fun importUiMessage(event: ImportUiEvent, strings: Strings): String = when (event) {
    ImportUiEvent.ReadFailed -> strings.calendar.readFailed
    ImportUiEvent.LoadFailed -> strings.calendar.loadFailed
    ImportUiEvent.Failed -> strings.importIcs.failed
    is ImportUiEvent.Done -> importMessage(event.outcome, event.total, strings.importIcs)
}

/** The snackbar text after an import (the ViewModel never reads `Strings`). */
fun importMessage(outcome: ImportOutcome, total: Int, strings: ImportStrings): String = when {
    outcome.failed == 1 -> strings.partialOneFailed.fill("done" to (outcome.created + outcome.updated), "total" to total)
    outcome.failed > 1 -> strings.partial.fill(
        "done" to (outcome.created + outcome.updated), "total" to total, "failed" to outcome.failed,
    )
    outcome.updated > 0 && outcome.created > 0 -> strings.doneWithUpdates.fill(
        "created" to if (outcome.created == 1) strings.createdOne else strings.createdN.fill("n" to outcome.created),
        "updated" to if (outcome.updated == 1) strings.updatedOne else strings.updatedN.fill("n" to outcome.updated),
    )
    outcome.updated == 1 -> strings.updatedOnlyOne
    outcome.updated > 1 -> strings.updatedOnlyN.fill("n" to outcome.updated)
    outcome.created == 1 -> strings.doneOne
    else -> strings.doneN.fill("n" to outcome.created)
}
