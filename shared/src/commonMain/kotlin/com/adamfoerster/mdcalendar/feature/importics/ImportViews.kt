package com.adamfoerster.mdcalendar.feature.importics

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import com.adamfoerster.mdcalendar.core.data.markdown.DuplicatePolicy
import com.adamfoerster.mdcalendar.core.data.markdown.ImportTarget
import com.adamfoerster.mdcalendar.core.data.markdown.MarkdownCodec
import com.adamfoerster.mdcalendar.core.data.markdown.PlanKind
import com.adamfoerster.mdcalendar.core.data.markdown.PlannedItem
import com.adamfoerster.mdcalendar.core.designsystem.MdDayDimens
import com.adamfoerster.mdcalendar.core.designsystem.MdIcons
import com.adamfoerster.mdcalendar.core.designsystem.MdImportDimens
import com.adamfoerster.mdcalendar.core.designsystem.MdShellDimens
import com.adamfoerster.mdcalendar.core.designsystem.MdTheme
import com.adamfoerster.mdcalendar.core.designsystem.components.MdAlert
import com.adamfoerster.mdcalendar.core.designsystem.components.MdAlertKind
import com.adamfoerster.mdcalendar.core.designsystem.components.MdBadge
import com.adamfoerster.mdcalendar.core.designsystem.components.MdButton
import com.adamfoerster.mdcalendar.core.designsystem.components.MdButtonSize
import com.adamfoerster.mdcalendar.core.designsystem.components.MdButtonVariant
import com.adamfoerster.mdcalendar.core.designsystem.components.MdIconButton
import com.adamfoerster.mdcalendar.core.designsystem.components.MdModal
import com.adamfoerster.mdcalendar.core.designsystem.components.MdRadioRow
import com.adamfoerster.mdcalendar.core.designsystem.components.MdSelectField
import com.adamfoerster.mdcalendar.core.designsystem.components.MdSelectOption
import com.adamfoerster.mdcalendar.core.designsystem.components.MdProgress
import com.adamfoerster.mdcalendar.core.designsystem.components.bottomBorder
import com.adamfoerster.mdcalendar.core.designsystem.components.topBorder
import com.adamfoerster.mdcalendar.core.domain.EventCategory
import com.adamfoerster.mdcalendar.core.i18n.DateFormats
import com.adamfoerster.mdcalendar.core.i18n.fill
import com.adamfoerster.mdcalendar.core.i18n.strings
import com.adamfoerster.mdcalendar.core.presentation.categoryColors
import com.adamfoerster.mdcalendar.core.presentation.eventFooterBottomPadding

/** m7: the import page of the phone, drawn over the whole shell (no tab bar, no FAB), opaque to touches. */
@Composable
fun PhoneImportScreen(
    state: ImportState,
    folderLabel: String?,
    onAction: (ImportAction) -> Unit,
    onChangeFile: () -> Unit,
    insets: WindowInsets = WindowInsets.systemBars.union(WindowInsets.displayCutout),
) {
    val session = state.session ?: return
    val c = MdTheme.colors
    val t = strings.importIcs
    val footerBottom = with(LocalDensity.current) { eventFooterBottomPadding(insets.getBottom(this).toDp()) }
    val sides = insets.only(WindowInsetsSides.Horizontal)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(c.bg)
            // Nothing under the page (the calendar, the tab bar) may react to touches.
            .pointerInput(Unit) { detectTapGestures { } },
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(c.surface)
                    .bottomBorder(MdTheme.borders.hairline, c.border)
                    .windowInsetsPadding(insets.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
                    .padding(horizontal = MdTheme.spacing.s2, vertical = MdTheme.spacing.s2),
                horizontalArrangement = Arrangement.spacedBy(MdTheme.spacing.s2),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                MdIconButton(MdIcons.Close, t.close, { onAction(ImportAction.Close) })
                Text(t.title, style = MdTheme.type.h5, color = c.text, modifier = Modifier.weight(1f))
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .windowInsetsPadding(sides)
                    .padding(start = MdTheme.spacing.s4, end = MdTheme.spacing.s4, top = MdImportDimens.phoneBodyPadTop),
                verticalArrangement = Arrangement.spacedBy(MdImportDimens.phoneGap),
            ) {
                FileCard(session, onChangeFile)
                if (session.plan.total == 0) {
                    MdAlert(MdAlertKind.Error, strings.calendar.noEventsInFile)
                } else {
                    TargetSelect(session, onAction)
                    PolicyGroup(session, onAction, MdImportDimens.radioRowPhone, showDuplicates = true)
                    PhonePreview(session)
                    if (session.plan.toWrite == 0) MdAlert(MdAlertKind.Info, t.allDuplicates)
                }
                WhereInfo(folderLabel)
                Spacer(Modifier.height(MdTheme.spacing.s2))
            }
            if (session.importing || state.opening) ImportProgress(session, state.opening, Modifier.background(c.surface))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(c.surface)
                    .topBorder(MdTheme.borders.hairline, c.border)
                    .windowInsetsPadding(sides)
                    .padding(
                        start = MdTheme.spacing.s4,
                        end = MdTheme.spacing.s4,
                        top = MdTheme.spacing.s3,
                        bottom = footerBottom,
                    ),
                horizontalArrangement = Arrangement.spacedBy(MdTheme.spacing.s3),
            ) {
                MdButton(
                    text = strings.common.cancel,
                    onClick = { onAction(ImportAction.Close) },
                    variant = MdButtonVariant.Secondary,
                    size = MdButtonSize.Lg,
                    enabled = !session.importing,
                )
                MdButton(
                    text = primaryLabel(session),
                    onClick = { onAction(ImportAction.Confirm) },
                    modifier = Modifier.weight(1f),
                    size = MdButtonSize.Lg,
                    enabled = canConfirm(session),
                )
            }
        }
    }
}

/** d6: the import modal of the desktop, an 880dp panel (less when the window is narrow). Esc and the scrim close it. */
@Composable
fun DesktopImportModal(
    state: ImportState,
    folderLabel: String?,
    onAction: (ImportAction) -> Unit,
    onChangeFile: () -> Unit,
) {
    val session = state.session ?: return
    val t = strings.importIcs
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val width = minOf(MdImportDimens.modalMaxWidth, maxWidth - MdImportDimens.modalMargin * 2)
        MdModal(
            title = t.heading,
            closeLabel = t.close,
            onDismiss = { onAction(ImportAction.Close) },
            modifier = Modifier.width(width),
            top = MdImportDimens.modalTop,
            eyebrow = t.eyebrow,
            eyebrowStyle = MdTheme.type.h6,
            scrollBody = true,
            footer = { DesktopFooter(session, state.opening, onAction) },
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(MdImportDimens.columnGap),
                verticalAlignment = Alignment.Top,
            ) {
                Column(
                    modifier = Modifier.width(MdImportDimens.leftColumn),
                    verticalArrangement = Arrangement.spacedBy(MdImportDimens.leftColumnGap),
                ) {
                    FileCard(session, onChangeFile)
                    if (session.plan.total > 0) {
                        TargetSelect(session, onAction)
                        PolicyGroup(session, onAction, MdImportDimens.radioRowDesktop, showDuplicates = false)
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(MdTheme.spacing.s4)) {
                    if (session.plan.total == 0) {
                        MdAlert(MdAlertKind.Error, strings.calendar.noEventsInFile)
                    } else {
                        DesktopPreview(session)
                        if (session.plan.toWrite == 0) MdAlert(MdAlertKind.Info, t.allDuplicates)
                    }
                    WhereInfo(folderLabel)
                }
            }
        }
    }
}

@Composable
private fun DesktopFooter(session: ImportSession, opening: Boolean, onAction: (ImportAction) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(MdTheme.spacing.s4),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (session.importing || opening) {
            ImportProgress(session, opening, Modifier.weight(1f))
        } else {
            Text(
                "${eventCountText(session.plan.total)} · ${duplicatesText(session.plan.duplicates)}",
                style = MdTheme.type.caption,
                color = MdTheme.colors.textMuted,
                modifier = Modifier.weight(1f),
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(MdTheme.spacing.s3)) {
            MdButton(
                text = strings.common.cancel,
                onClick = { onAction(ImportAction.Close) },
                variant = MdButtonVariant.Secondary,
                enabled = !session.importing,
            )
            MdButton(text = primaryLabel(session), onClick = { onAction(ImportAction.Confirm) }, enabled = canConfirm(session))
        }
    }
}

/** How far the queueing is, or that another file is being read. */
@Composable
private fun ImportProgress(session: ImportSession, opening: Boolean, modifier: Modifier = Modifier) {
    val t = strings.progress
    if (opening) {
        MdProgress(t.openingIcs, 0, 0, modifier)
    } else {
        val total = session.plan.toWrite
        MdProgress(t.importingCount.fill("done" to session.written, "total" to total), session.written, total, modifier)
    }
}

private fun canConfirm(session: ImportSession): Boolean = !session.importing && session.plan.toWrite > 0

/** "Import 38 events", or why there is nothing to press. */
@Composable
private fun primaryLabel(session: ImportSession): String {
    val t = strings.importIcs
    return when {
        session.importing -> t.importing
        session.plan.toWrite == 0 -> t.nothingToImport
        session.plan.toWrite == 1 -> t.importOne
        else -> t.importN.fill("n" to session.plan.toWrite)
    }
}

@Composable
private fun eventCountText(n: Int): String =
    if (n == 1) strings.calendar.eventCountOne else strings.calendar.eventCount.fill("n" to n)

@Composable
private fun duplicatesText(n: Int): String =
    if (n == 1) strings.importIcs.duplicatesFoundOne else strings.importIcs.duplicatesFound.fill("n" to n)

/** The file: its name (wraps, never cut), "38 events · 14 KB", and Change, which opens the picker again. */
@Composable
private fun FileCard(session: ImportSession, onChangeFile: () -> Unit) {
    val c = MdTheme.colors
    val t = strings.importIcs
    val shape = RoundedCornerShape(MdTheme.radii.md)
    val events = eventCountText(session.plan.total)
    val summary = session.sizeBytes
        ?.let { t.fileSummary.fill("events" to events, "size" to formatFileSize(it, t.decimalSeparator)) }
        ?: events
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(c.surface, shape)
            .border(MdTheme.borders.hairline, c.border, shape)
            .padding(MdTheme.spacing.s3),
        horizontalArrangement = Arrangement.spacedBy(MdTheme.spacing.s3),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(MdIcons.File, contentDescription = null, tint = c.textMuted, modifier = Modifier.size(MdShellDimens.icon))
        Column(modifier = Modifier.weight(1f)) {
            Text(session.fileName, style = MdTheme.type.label, color = c.text)
            Text(summary, style = MdTheme.type.caption, color = c.textMuted)
        }
        Box(
            modifier = Modifier
                .heightIn(min = MdShellDimens.iconButton)
                .clip(RoundedCornerShape(MdTheme.radii.sm))
                .clickable(enabled = !session.importing, role = Role.Button, onClick = onChangeFile)
                .padding(horizontal = MdTheme.spacing.s2),
            contentAlignment = Alignment.Center,
        ) {
            Text(t.change, style = MdTheme.type.button, color = c.accentText)
        }
    }
}

/** The target calendar: "As in the file", "No category" and the four categories. */
@Composable
private fun TargetSelect(session: ImportSession, onAction: (ImportAction) -> Unit) {
    val t = strings.importIcs
    val neutral = categoryColors(null).color
    val options = listOf(MdSelectOption(t.targetFromFile, neutral), MdSelectOption(strings.category.none, neutral)) +
        EventCategory.entries.map { MdSelectOption(strings.category.of(it), categoryColors(it).color) }
    val selected = when (val target = session.target) {
        ImportTarget.FromFile -> 0
        ImportTarget.NoCategory -> 1
        is ImportTarget.Category -> EventCategory.entries.indexOf(target.category) + 2
    }
    MdSelectField(
        label = t.target,
        options = options,
        selectedIndex = selected,
        onSelect = { index ->
            val target = when (index) {
                0 -> ImportTarget.FromFile
                1 -> ImportTarget.NoCategory
                else -> ImportTarget.Category(EventCategory.entries[index - 2])
            }
            onAction(ImportAction.SetTarget(target))
        },
    )
}

/** "If the event already exists": skip, update or copy; every whole row is the touch target. */
@Composable
private fun PolicyGroup(session: ImportSession, onAction: (ImportAction) -> Unit, rowHeight: Dp, showDuplicates: Boolean) {
    val t = strings.importIcs
    val choices = listOf(
        DuplicatePolicy.SKIP to t.skipDuplicates,
        DuplicatePolicy.UPDATE to t.updateExisting,
        DuplicatePolicy.COPY to t.createCopy,
    )
    Column {
        Text(t.ifExists, style = MdTheme.type.label, color = MdTheme.colors.text, modifier = Modifier.padding(bottom = MdTheme.spacing.s1))
        for ((policy, label) in choices) {
            MdRadioRow(label, selected = session.policy == policy, onClick = { onAction(ImportAction.SetPolicy(policy)) }, minHeight = rowHeight)
        }
        if (showDuplicates && session.plan.duplicates > 0) {
            Text(
                duplicatesText(session.plan.duplicates),
                style = MdTheme.type.caption,
                color = MdTheme.colors.textMuted,
                modifier = Modifier.padding(top = MdTheme.spacing.s1),
            )
        }
    }
}

/** "Preview" and "4 of 38". */
@Composable
private fun PreviewHeader(shown: Int, total: Int) {
    val t = strings.importIcs
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(MdTheme.spacing.s3),
        verticalAlignment = Alignment.Bottom,
    ) {
        Text(t.preview, style = MdTheme.type.label, color = MdTheme.colors.text, modifier = Modifier.weight(1f))
        Text(t.previewCount.fill("shown" to shown, "total" to total), style = MdTheme.type.caption, color = MdTheme.colors.textMuted)
    }
}

/** Duplicates are the plan's SKIP and UPDATE rows: they carry the "Already exists" badge. */
private fun PlannedItem.alreadyExists(): Boolean = kind == PlanKind.SKIP || kind == PlanKind.UPDATE

/** The first events by date: the day, the month and the title, with a badge for those that already exist. */
@Composable
private fun PhonePreview(session: ImportSession) {
    val c = MdTheme.colors
    val rows = session.plan.items.take(MdImportDimens.PREVIEW_ROWS_PHONE)
    Column(verticalArrangement = Arrangement.spacedBy(MdTheme.spacing.s1)) {
        PreviewHeader(rows.size, session.plan.total)
        Column(modifier = Modifier.fillMaxWidth().bottomBorder(MdTheme.borders.hairline, c.border)) {
            for (item in rows) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = MdTheme.spacing.s1, vertical = MdTheme.spacing.s2),
                    horizontalArrangement = Arrangement.spacedBy(MdTheme.spacing.s3),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val date = item.event.start.date
                    Column(modifier = Modifier.width(MdImportDimens.dateBlock), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            date.day.toString().padStart(2, '0'),
                            style = MdTheme.type.h5.copy(fontSize = MdImportDimens.previewDaySize, lineHeight = MdImportDimens.previewDayLine),
                            color = c.text,
                        )
                        Text(strings.common.monthsShort[date.monthNumber - 1], style = MdTheme.type.caption, color = c.textMuted)
                    }
                    Text(
                        item.event.title,
                        style = MdTheme.type.bodySm.copy(fontWeight = FontWeight.Medium),
                        color = c.text,
                        modifier = Modifier.weight(1f),
                    )
                    if (item.alreadyExists()) MdBadge(strings.importIcs.alreadyExists)
                }
            }
        }
    }
}

/** d6: the preview as a table, Date | Event | File created. */
@Composable
private fun DesktopPreview(session: ImportSession) {
    val c = MdTheme.colors
    val t = strings.importIcs
    val rows = session.plan.items.take(MdImportDimens.PREVIEW_ROWS_DESKTOP)
    val shape = RoundedCornerShape(MdTheme.radii.md)
    val cellPad = Modifier.padding(horizontal = MdTheme.spacing.s3)
    Column {
        PreviewHeader(rows.size, session.plan.total)
        Spacer(Modifier.height(MdTheme.spacing.s2))
        Column(modifier = Modifier.fillMaxWidth().clip(shape).border(MdTheme.borders.hairline, c.border, shape)) {
            Row(
                modifier = Modifier.fillMaxWidth().background(c.surfaceSunken).padding(vertical = MdTheme.spacing.s2),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(t.colDate, style = MdTheme.type.overline, color = c.textMuted, modifier = Modifier.width(MdImportDimens.dateColumn).then(cellPad))
                Text(t.colEvent, style = MdTheme.type.overline, color = c.textMuted, modifier = Modifier.weight(1f).then(cellPad))
                Text(t.colFile, style = MdTheme.type.overline, color = c.textMuted, modifier = Modifier.weight(1f).then(cellPad))
            }
            for (item in rows) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .topBorder(MdTheme.borders.hairline, c.border)
                        .padding(vertical = MdTheme.spacing.s2 + MdTheme.spacing.s0_5),
                ) {
                    Text(
                        DateFormats.shortDateWithYear(strings.common, item.event.start.date),
                        style = MdTheme.type.bodySm,
                        color = c.text,
                        modifier = Modifier.width(MdImportDimens.dateColumn).then(cellPad),
                    )
                    Column(modifier = Modifier.weight(1f).then(cellPad), verticalArrangement = Arrangement.spacedBy(MdTheme.spacing.s1)) {
                        Text(item.event.title, style = MdTheme.type.bodySm, color = c.text)
                        if (item.alreadyExists()) MdBadge(t.alreadyExists)
                    }
                    Text(
                        createdFileName(item),
                        style = MdTheme.type.mono.copy(fontSize = MdDayDimens.fileNameSize, lineHeight = MdDayDimens.fileNameLine),
                        color = if (item.kind == PlanKind.SKIP) c.textMuted else c.text,
                        modifier = Modifier.weight(1f).then(cellPad),
                    )
                }
            }
        }
    }
}

/** The note the row stands for: the existing one for UPDATE and SKIP, otherwise the name a new one gets (its id is only known at save). */
private fun createdFileName(item: PlannedItem): String {
    val existing = item.existing
    return if (existing != null && item.kind != PlanKind.COPY) {
        MarkdownCodec.fileNameFor(existing)
    } else {
        MarkdownCodec.fileNameFor(item.event.copy(id = "…"))
    }
}

/** Says where the notes go; the long path breaks anywhere instead of being cut. */
@Composable
private fun WhereInfo(folderLabel: String?) {
    val t = strings.importIcs
    MdAlert(MdAlertKind.Info, if (folderLabel == null) t.whereInfoDefault else t.whereInfo.fill("folder" to folderLabel))
}
