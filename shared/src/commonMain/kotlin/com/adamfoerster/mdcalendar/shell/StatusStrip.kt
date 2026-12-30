package com.adamfoerster.mdcalendar.shell

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.adamfoerster.mdcalendar.core.designsystem.MdTheme
import com.adamfoerster.mdcalendar.core.designsystem.components.MdProgress
import com.adamfoerster.mdcalendar.core.designsystem.components.bottomBorder
import com.adamfoerster.mdcalendar.core.domain.LoadPhase
import com.adamfoerster.mdcalendar.core.domain.LoadProgress
import com.adamfoerster.mdcalendar.core.domain.PendingWrites
import com.adamfoerster.mdcalendar.core.i18n.fill
import com.adamfoerster.mdcalendar.core.i18n.strings

/** The one strip over the calendar: a refused write first, then the .ics being opened, then reading, then saving. */
@Composable
fun StatusStrip(progress: LoadProgress?, pending: PendingWrites, openingIcs: Boolean) {
    val t = strings.progress
    val reading = progress?.takeIf { it.phase == LoadPhase.READING }
    val saving = progress?.takeIf { it.phase == LoadPhase.WRITING }
    val (text, done, total) = when {
        pending.failing -> Triple(t.writeFailing, 0, 0)
        openingIcs -> Triple(t.openingIcs, 0, 0)
        reading != null -> Triple(
            if (reading.total == 0) t.reading else t.readingCount.fill("done" to reading.done, "total" to reading.total),
            reading.done,
            reading.total,
        )
        saving != null -> Triple(t.savingCount.fill("done" to saving.done, "total" to saving.total), saving.done, saving.total)
        else -> return
    }
    Column(
        Modifier.fillMaxWidth().background(MdTheme.colors.surface)
            .bottomBorder(MdTheme.borders.hairline, MdTheme.colors.border),
    ) {
        MdProgress(text, done, total)
    }
}
