package com.adamfoerster.mdcalendar.feature.calendar

import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.snap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.BringIntoViewSpec
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import com.adamfoerster.mdcalendar.core.designsystem.MdDayDimens
import com.adamfoerster.mdcalendar.core.designsystem.MdEditorDimens
import com.adamfoerster.mdcalendar.core.designsystem.MdElevation
import com.adamfoerster.mdcalendar.core.designsystem.MdIcons
import com.adamfoerster.mdcalendar.core.designsystem.MdSpacing
import com.adamfoerster.mdcalendar.core.designsystem.MdTheme
import com.adamfoerster.mdcalendar.core.designsystem.components.MdButton
import com.adamfoerster.mdcalendar.core.designsystem.components.MdButtonSize
import com.adamfoerster.mdcalendar.core.designsystem.components.MdButtonVariant
import com.adamfoerster.mdcalendar.core.designsystem.components.MdDateField
import com.adamfoerster.mdcalendar.core.designsystem.components.MdIconButton
import com.adamfoerster.mdcalendar.core.designsystem.components.MdModal
import com.adamfoerster.mdcalendar.core.designsystem.components.MdSelectField
import com.adamfoerster.mdcalendar.core.designsystem.components.MdSelectOption
import com.adamfoerster.mdcalendar.core.designsystem.components.MdTextField
import com.adamfoerster.mdcalendar.core.designsystem.components.MdToggleRow
import com.adamfoerster.mdcalendar.core.designsystem.components.bottomBorder
import com.adamfoerster.mdcalendar.core.designsystem.components.topBorder
import com.adamfoerster.mdcalendar.core.domain.EventCategory
import com.adamfoerster.mdcalendar.core.domain.datetime.minusMonths
import com.adamfoerster.mdcalendar.core.domain.datetime.plusMonths
import com.adamfoerster.mdcalendar.core.i18n.DateFormats
import com.adamfoerster.mdcalendar.core.i18n.strings
import com.adamfoerster.mdcalendar.core.presentation.categoryColors
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.isoDayNumber

/** m6: the full-screen editor of the phone, drawn over the whole shell and over the Event page (opaque to touches). */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PhoneEditorScreen(
    state: CalendarState,
    onAction: (CalendarAction) -> Unit,
    insets: WindowInsets = WindowInsets.systemBars.union(WindowInsets.displayCutout),
    ime: WindowInsets = WindowInsets.ime,
) {
    val editor = state.editor ?: return
    CompositionLocalProvider(LocalBringIntoViewSpec provides FollowCaretSpec) {
        PhoneEditorPage(state, editor, onAction, insets, ime)
    }
}

/** The page itself; [PhoneEditorScreen] only makes the page follow a growing field at once instead of animating. */
@Composable
private fun PhoneEditorPage(
    state: CalendarState,
    editor: EditorState,
    onAction: (CalendarAction) -> Unit,
    insets: WindowInsets,
    ime: WindowInsets,
) {
    val c = MdTheme.colors
    val t = strings.editor
    val density = LocalDensity.current
    val footerBottom = with(density) { editorFooterBottomPadding(insets.getBottom(this).toDp(), ime.getBottom(this).toDp()) }
    val sides = insets.only(WindowInsetsSides.Horizontal)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(c.bg)
            // Nothing under the page (the shell, the Event page) may react to touches.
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
                MdIconButton(MdIcons.Close, t.closeWithoutSaving, { onAction(CalendarAction.RequestCloseEditor) })
                Text(
                    if (editor.isNew) t.newEvent else t.editEvent,
                    style = MdTheme.type.h5,
                    color = c.text,
                    modifier = Modifier.weight(1f),
                )
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .windowInsetsPadding(sides)
                    .padding(start = MdTheme.spacing.s4, end = MdTheme.spacing.s4, top = MdEditorDimens.phoneBodyPadTop),
                verticalArrangement = Arrangement.spacedBy(MdEditorDimens.phoneFieldGap),
            ) {
                EditorFields(editor, state.firstDayOfWeek, onAction, compact = true)
                Spacer(Modifier.height(MdTheme.spacing.s2))
            }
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
                    onClick = { onAction(CalendarAction.RequestCloseEditor) },
                    variant = MdButtonVariant.Secondary,
                    size = MdButtonSize.Lg,
                )
                MdButton(
                    text = t.saveEvent,
                    onClick = { onAction(CalendarAction.SaveEditor) },
                    modifier = Modifier.weight(1f),
                    size = MdButtonSize.Lg,
                    enabled = !editor.saving,
                )
            }
        }
        if (editor.picker != null) {
            EditorDatePicker(state, editor, onAction, cell = MdEditorDimens.pickerCellPhone, panel = Modifier.fillMaxWidth().widthIn(max = MdEditorDimens.pickerPhoneMaxWidth).padding(horizontal = MdTheme.spacing.s4))
        }
    }
}

/** Scrolls straight to the requested spot (no spring), so the line being typed is on screen as soon as it exists. */
@OptIn(ExperimentalFoundationApi::class)
private val FollowCaretSpec = object : BringIntoViewSpec {
    override val scrollAnimationSpec: AnimationSpec<Float> = snap()
}

/** How far above the bottom the editor page's snackbar sits: it rises with the footer (and with the keyboard). */
fun editorSnackbarBottom(nav: Dp, ime: Dp): Dp =
    MdDayDimens.eventSnackbarBottom + (editorFooterBottomPadding(nav, ime) - MdSpacing().s4)

/** d5: the desktop editor, a 560dp modal over the current board. Esc and the scrim go Back; the body scrolls when the window is short. */
@Composable
fun DesktopEditorModal(state: CalendarState, onAction: (CalendarAction) -> Unit) {
    val editor = state.editor ?: return
    val t = strings.editor
    Box(modifier = Modifier.fillMaxSize()) {
        MdModal(
            title = if (editor.isNew) t.newEvent else t.editEvent,
            closeLabel = t.closeWithoutSaving,
            onDismiss = { onAction(CalendarAction.EditorBack) },
            modifier = Modifier.width(MdEditorDimens.modalWidth),
            top = MdEditorDimens.modalTop,
            eyebrow = if (editor.isNew) null else eventFileName(editor.series ?: editor.original),
            scrollBody = true,
            bodyGap = MdEditorDimens.desktopFieldGap,
            footer = {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    if (!editor.isNew) {
                        MdButton(
                            text = t.deleteEvent,
                            onClick = { onAction(CalendarAction.AskDelete(editor.deleteTarget)) },
                            variant = MdButtonVariant.Destructive,
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    Row(horizontalArrangement = Arrangement.spacedBy(MdTheme.spacing.s3)) {
                        MdButton(
                            text = strings.common.cancel,
                            onClick = { onAction(CalendarAction.RequestCloseEditor) },
                            variant = MdButtonVariant.Secondary,
                        )
                        MdButton(
                            text = t.saveEvent,
                            onClick = { onAction(CalendarAction.SaveEditor) },
                            enabled = !editor.saving,
                        )
                    }
                }
            },
        ) {
            EditorFields(editor, state.firstDayOfWeek, onAction, compact = false)
        }
        if (editor.picker != null) {
            EditorDatePicker(state, editor, onAction, cell = MdEditorDimens.pickerCellDesktop, panel = Modifier.width(MdEditorDimens.pickerDesktopWidth))
        }
    }
}

/**
 * The fields, shared by the phone page and the desktop modal; they go into the Column of the caller, which sets the gap.
 * [compact] is the phone: the dates and times in two rows and the calendar above the location.
 */
@Composable
private fun EditorFields(
    editor: EditorState,
    firstDayOfWeek: DayOfWeek,
    onAction: (CalendarAction) -> Unit,
    compact: Boolean,
) {
    val t = strings.editor
    val form = editor.form
    val errors = editor.errors
    fun edit(change: FormEdit) = onAction(CalendarAction.EditorEdit(change))
    val titleMissing = EditorError.TitleRequired in errors

    MdTextField(
        value = form.title,
        onValueChange = { edit(FormEdit.Title(it)) },
        label = t.titleLabel,
        invalid = titleMissing,
        error = if (titleMissing) t.titleRequired else null,
    )
    MdToggleRow(strings.calendar.allDay, form.allDay, onCheckedChange = { edit(FormEdit.AllDay(it)) })

    val startDate: @Composable (Modifier) -> Unit = { modifier ->
        MdDateField(
            value = DateFormats.numericDate(strings.common, form.startDate),
            label = t.startDate,
            onClick = { onAction(CalendarAction.OpenDatePicker(DateField.START)) },
            modifier = modifier,
        )
    }
    val endBeforeStart = EditorError.EndBeforeStart in errors
    val endDate: @Composable (Modifier) -> Unit = { modifier ->
        MdDateField(
            value = DateFormats.numericDate(strings.common, form.endDate),
            label = t.endDate,
            onClick = { onAction(CalendarAction.OpenDatePicker(DateField.END)) },
            modifier = modifier,
            invalid = endBeforeStart,
            error = if (endBeforeStart) t.endBeforeStart else null,
        )
    }
    val startTime: @Composable (Modifier) -> Unit = { modifier ->
        val invalid = EditorError.InvalidStartTime in errors
        MdTextField(
            value = form.startTime,
            onValueChange = { edit(FormEdit.StartTime(it)) },
            label = t.startTime,
            modifier = modifier,
            keyboardType = KeyboardType.Number,
            invalid = invalid,
            error = if (invalid) t.invalidTime else null,
            onFocusLost = { edit(FormEdit.CommitStartTime) },
        )
    }
    val endTime: @Composable (Modifier) -> Unit = { modifier ->
        val invalid = EditorError.InvalidEndTime in errors
        MdTextField(
            value = form.endTime,
            onValueChange = { edit(FormEdit.EndTime(it)) },
            label = t.endTime,
            modifier = modifier,
            keyboardType = KeyboardType.Number,
            invalid = invalid || endBeforeStart,
            error = if (invalid) t.invalidTime else null,
            onFocusLost = { tidyTime(form.endTime)?.let { edit(FormEdit.EndTime(it)) } },
        )
    }
    val gap = if (compact) MdEditorDimens.phoneGridGap else MdEditorDimens.desktopGridGap
    when {
        form.allDay -> Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
            startDate(Modifier.weight(1f))
            endDate(Modifier.weight(1f))
        }
        compact -> {
            Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                startDate(Modifier.weight(DATE_WEIGHT))
                startTime(Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                endDate(Modifier.weight(DATE_WEIGHT))
                endTime(Modifier.weight(1f))
            }
        }
        else -> Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
            startDate(Modifier.weight(DATE_WEIGHT))
            startTime(Modifier.weight(1f))
            endDate(Modifier.weight(DATE_WEIGHT))
            endTime(Modifier.weight(1f))
        }
    }

    val calendar: @Composable (Modifier) -> Unit = { modifier -> CalendarSelect(form.category, modifier, closed = editor.confirmDiscard) { edit(FormEdit.Category(it)) } }
    val location: @Composable (Modifier) -> Unit = { modifier ->
        MdTextField(form.location, { edit(FormEdit.Location(it)) }, t.location, modifier)
    }
    if (compact) {
        calendar(Modifier)
        location(Modifier)
    } else {
        Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
            calendar(Modifier.weight(1f))
            location(Modifier.weight(1f))
        }
    }
    RepeatFields(editor, firstDayOfWeek, onAction)
    MdTextField(
        value = form.description,
        onValueChange = { edit(FormEdit.Description(it)) },
        label = t.description,
        singleLine = false,
        minHeight = MdEditorDimens.descriptionMinHeight,
        hint = t.descriptionHint,
    )
}

/** The date column is one and a half times as wide as the time column. */
private const val DATE_WEIGHT = 1.5f

/** The `HH:MM` form of a time the user typed, or null when it is not a time or already is in that form. */
private fun tidyTime(text: String): String? = parseTimeInput(text)?.let(::formatTime)?.takeIf { it != text }

/** The category field: "None" plus the four categories, each with its colour. */
@Composable
private fun CalendarSelect(selected: EventCategory?, modifier: Modifier, closed: Boolean, onSelect: (EventCategory?) -> Unit) {
    val none = MdSelectOption(strings.category.none, categoryColors(null).color)
    val options = listOf(none) + EventCategory.entries.map { MdSelectOption(strings.category.of(it), categoryColors(it).color) }
    MdSelectField(
        label = strings.editor.calendar,
        options = options,
        selectedIndex = selected?.let { EventCategory.entries.indexOf(it) + 1 } ?: 0,
        onSelect = { index -> onSelect(if (index == 0) null else EventCategory.entries[index - 1]) },
        modifier = modifier,
        forceClosed = closed,
    )
}

/**
 * The month-grid date picker, in the composition tree over the editor (a scrim, then the panel): the grid starts on
 * `firstDayOfWeek`, the day cells are [cell] high at least (44dp on the phone, 36dp with a mouse).
 */
@Composable
private fun EditorDatePicker(state: CalendarState, editor: EditorState, onAction: (CalendarAction) -> Unit, cell: Dp, panel: Modifier) {
    val field = editor.picker ?: return
    val c = MdTheme.colors
    val common = strings.common
    val selected = when (field) {
        DateField.START -> editor.form.startDate
        DateField.END -> editor.form.endDate
        DateField.UNTIL -> editor.form.until
    }
    var month by remember(field) { mutableStateOf(LocalDate(selected.year, selected.monthNumber, 1)) }
    val grid = buildMonthGrid(month, state.today, selected, state.firstDayOfWeek, emptyList())
    val shape = RoundedCornerShape(MdTheme.radii.md)
    val pickDate = strings.editor.pickDate
    val small = cell < MdEditorDimens.pickerCellPhone
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(c.scrim)
            .pointerInput(Unit) { detectTapGestures { onAction(CalendarAction.DismissDatePicker) } },
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = panel
                .shadow(MdElevation.e3, shape)
                .clip(shape)
                .background(c.surfaceElevated)
                .border(BorderStroke(MdTheme.borders.hairline, c.border), shape)
                .pointerInput(Unit) { detectTapGestures { } }
                .semantics { contentDescription = pickDate }
                .padding(MdTheme.spacing.s2),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    DateFormats.monthTitle(common, month.year, month.monthNumber),
                    style = MdTheme.type.h5,
                    color = c.text,
                    modifier = Modifier.weight(1f).padding(start = MdTheme.spacing.s2),
                )
                MdIconButton(MdIcons.ChevronLeft, strings.calendar.previousMonth, { month = month.minusMonths(1) }, small = small)
                MdIconButton(MdIcons.ChevronRight, strings.calendar.nextMonth, { month = month.plusMonths(1) }, small = small)
            }
            Row(modifier = Modifier.fillMaxWidth()) {
                for (day in weekdayOrder(state.firstDayOfWeek)) {
                    Text(
                        common.weekdaysNarrow[day.isoDayNumber - 1],
                        style = MdTheme.type.caption,
                        color = c.textMuted,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f).padding(vertical = MdTheme.spacing.s1),
                    )
                }
            }
            for (week in grid.weeks) {
                Row(modifier = Modifier.fillMaxWidth()) {
                    for (day in week) {
                        val dayShape = RoundedCornerShape(MdTheme.radii.sm)
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(cell)
                                .clip(dayShape)
                                .then(if (day.isSelected) Modifier.background(c.primary) else Modifier)
                                .clickable(role = Role.Button) { onAction(CalendarAction.PickDate(day.date)) },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                day.date.day.toString(),
                                style = MdTheme.type.body,
                                color = when {
                                    day.isSelected -> c.onPrimary
                                    day.inMonth -> c.text
                                    else -> c.textMuted
                                },
                            )
                            if (day.isToday) {
                                Box(
                                    Modifier
                                        .align(Alignment.BottomCenter)
                                        .padding(bottom = MdTheme.spacing.s1)
                                        .width(MdEditorDimens.todayRuleWidth)
                                        .height(MdEditorDimens.todayRule)
                                        .background(c.accent),
                                )
                            }
                        }
                    }
                }
            }
            Row(modifier = Modifier.fillMaxWidth().padding(top = MdTheme.spacing.s2), horizontalArrangement = Arrangement.End) {
                MdButton(
                    text = common.cancel,
                    onClick = { onAction(CalendarAction.DismissDatePicker) },
                    variant = MdButtonVariant.Tertiary,
                    size = if (small) MdButtonSize.Sm else MdButtonSize.Md,
                )
            }
        }
    }
}

/** "Discard changes?": asked when the editor closes with unsaved changes. A dialog window, so it sits above the editor. */
@Composable
fun DiscardConfirm(state: CalendarState, onAction: (CalendarAction) -> Unit) {
    if (state.editor?.confirmDiscard != true) return
    val c = MdTheme.colors
    val t = strings.editor
    AlertDialog(
        onDismissRequest = { onAction(CalendarAction.KeepEditing) },
        containerColor = c.surfaceElevated,
        title = { Text(t.discardTitle, style = MdTheme.type.h3, color = c.text) },
        text = { Text(t.discardBody, style = MdTheme.type.body, color = c.textMuted) },
        confirmButton = {
            MdButton(text = t.discard, onClick = { onAction(CalendarAction.DiscardChanges) }, variant = MdButtonVariant.Destructive)
        },
        dismissButton = {
            MdButton(text = t.keepEditing, onClick = { onAction(CalendarAction.KeepEditing) }, variant = MdButtonVariant.Secondary)
        },
    )
}
