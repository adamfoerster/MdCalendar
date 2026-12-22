package com.adamfoerster.mdcalendar.feature.calendar

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import com.adamfoerster.mdcalendar.core.designsystem.MdEditorDimens
import com.adamfoerster.mdcalendar.core.designsystem.MdTheme
import com.adamfoerster.mdcalendar.core.designsystem.components.MdButton
import com.adamfoerster.mdcalendar.core.designsystem.components.MdButtonVariant
import com.adamfoerster.mdcalendar.core.designsystem.components.MdDateField
import com.adamfoerster.mdcalendar.core.designsystem.components.MdFieldFrame
import com.adamfoerster.mdcalendar.core.designsystem.components.MdSelectField
import com.adamfoerster.mdcalendar.core.designsystem.components.MdSelectOption
import com.adamfoerster.mdcalendar.core.designsystem.components.MdTextField
import com.adamfoerster.mdcalendar.core.domain.EditScope
import com.adamfoerster.mdcalendar.core.domain.Frequency
import com.adamfoerster.mdcalendar.core.i18n.DateFormats
import com.adamfoerster.mdcalendar.core.i18n.fill
import com.adamfoerster.mdcalendar.core.i18n.strings
import kotlinx.datetime.isoDayNumber

/** The repeat fields of the editor; they go into the caller's Column. Hidden when editing one occurrence alone. */
@Composable
internal fun RepeatFields(editor: EditorState, firstDayOfWeek: kotlinx.datetime.DayOfWeek, onAction: (CalendarAction) -> Unit) {
    if (editor.scope == EditScope.THIS) return
    val t = strings.repeat
    val all = strings
    val form = editor.form
    val errors = editor.errors
    val closed = editor.confirmDiscard
    fun edit(change: FormEdit) = onAction(CalendarAction.EditorEdit(change))

    if (form.repeatLocked) {
        MdFieldFrame(t.label) { Text(t.unsupported, style = MdTheme.type.body, color = MdTheme.colors.textMuted) }
        return
    }
    val frequencies = listOf(null) + Frequency.entries
    MdSelectField(
        label = t.label,
        options = listOf(t.none, t.daily, t.weekly, t.monthly, t.yearly).map { MdSelectOption(it) },
        selectedIndex = frequencies.indexOf(form.repeat),
        onSelect = { edit(FormEdit.Repeat(frequencies[it])) },
        forceClosed = closed,
    )
    val frequency = form.repeat ?: return
    val unit = when (frequency) {
        Frequency.DAILY -> t.days
        Frequency.WEEKLY -> t.weeks
        Frequency.MONTHLY -> t.months
        Frequency.YEARLY -> t.years
    }
    val badInterval = EditorError.InvalidInterval in errors
    MdTextField(
        value = form.interval,
        onValueChange = { edit(FormEdit.Interval(it)) },
        label = t.intervalLabel.fill("unit" to unit),
        keyboardType = KeyboardType.Number,
        invalid = badInterval,
        error = if (badInterval) t.invalidNumber else null,
    )
    if (frequency == Frequency.WEEKLY) {
        MdFieldFrame(t.weekdaysLabel) {
            Row(horizontalArrangement = Arrangement.spacedBy(MdTheme.spacing.s1)) {
                val c = MdTheme.colors
                val shape = RoundedCornerShape(MdTheme.radii.sm)
                for (day in weekdayOrder(firstDayOfWeek)) {
                    val on = day in form.weekdays
                    val name = t.weekdayNames[day.isoDayNumber - 1]
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(MdEditorDimens.inputMinHeight)
                            .clip(shape)
                            .background(if (on) c.primary else c.surfaceElevated)
                            .border(BorderStroke(MdTheme.borders.hairline, if (on) c.primary else c.borderStrong), shape)
                            .toggleable(value = on, role = Role.Checkbox) { edit(FormEdit.ToggleWeekday(day)) }
                            .semantics { contentDescription = name },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            all.common.weekdaysNarrow[day.isoDayNumber - 1],
                            style = MdTheme.type.label,
                            color = if (on) c.onPrimary else c.textMuted,
                        )
                    }
                }
            }
        }
    }
    if (frequency == Frequency.MONTHLY) {
        // A note may hold a choice the date would not offer (a 5th weekday): keep it listed.
        val choices = monthlyChoices(form.startDate).let { if (form.monthlyBy in it) it else it + form.monthlyBy }
        val options = choices.map { week ->
            val text = if (week == null) {
                t.onDay.fill("day" to form.startDate.day)
            } else {
                val weekday = form.weekdays.singleOrNull()?.takeIf { week == form.monthlyBy } ?: form.startDate.dayOfWeek
                monthlyWeekdayText(week, weekday, all)
            }
            MdSelectOption(text.replaceFirstChar { it.uppercase() })
        }
        MdSelectField(
            label = t.monthlyByLabel,
            options = options,
            selectedIndex = choices.indexOf(form.monthlyBy),
            onSelect = { edit(FormEdit.MonthlyBy(choices[it])) },
            forceClosed = closed,
        )
    }
    val kinds = EndKind.entries
    MdSelectField(
        label = t.endLabel,
        options = listOf(t.endNever, t.endOnDate, t.endAfter).map { MdSelectOption(it) },
        selectedIndex = kinds.indexOf(form.endKind),
        onSelect = { edit(FormEdit.End(kinds[it])) },
        forceClosed = closed,
    )
    when (form.endKind) {
        EndKind.NEVER -> Unit
        EndKind.ON_DATE -> {
            val early = EditorError.UntilBeforeStart in errors
            MdDateField(
                value = DateFormats.numericDate(all.common, form.until),
                label = t.untilLabel,
                onClick = { onAction(CalendarAction.OpenDatePicker(DateField.UNTIL)) },
                invalid = early,
                error = if (early) t.untilBeforeStart else null,
            )
        }
        EndKind.AFTER -> {
            val bad = EditorError.InvalidCount in errors
            MdTextField(
                value = form.count,
                onValueChange = { edit(FormEdit.Count(it)) },
                label = t.countLabel,
                keyboardType = KeyboardType.Number,
                invalid = bad,
                error = if (bad) t.invalidNumber else null,
            )
        }
    }
}

/** "What should this apply to?": this one, this and the following ones (when some come before), or all. */
@Composable
internal fun ScopeDialog(
    title: String,
    body: String?,
    offersFollowing: Boolean,
    variant: MdButtonVariant,
    onPick: (EditScope) -> Unit,
    onDismiss: () -> Unit,
) {
    val c = MdTheme.colors
    val t = strings.repeat
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = c.surfaceElevated,
        title = { Text(title, style = MdTheme.type.h3, color = c.text) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(MdTheme.spacing.s2)) {
                if (body != null) Text(body, style = MdTheme.type.body, color = c.textMuted)
                val options = listOfNotNull(
                    EditScope.THIS to t.scopeThis,
                    (EditScope.FOLLOWING to t.scopeFollowing).takeIf { offersFollowing },
                    EditScope.ALL to t.scopeAll,
                )
                for ((scope, text) in options) {
                    MdButton(text = text, onClick = { onPick(scope) }, modifier = Modifier.fillMaxWidth(), variant = variant)
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            MdButton(text = strings.common.cancel, onClick = onDismiss, variant = MdButtonVariant.Tertiary)
        },
    )
}

/** The question asked before editing an occurrence of a series. */
@Composable
fun EditScopeDialog(state: CalendarState, onAction: (CalendarAction) -> Unit) {
    val event = state.pendingEdit ?: return
    ScopeDialog(
        title = strings.repeat.editScopeTitle,
        body = null,
        offersFollowing = state.offersFollowing(event),
        variant = MdButtonVariant.Secondary,
        onPick = { onAction(CalendarAction.EditEvent(event, it)) },
        onDismiss = { onAction(CalendarAction.DismissEdit) },
    )
}
