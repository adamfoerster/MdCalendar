package com.adamfoerster.mdcalendar.core.designsystem.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Dp
import com.adamfoerster.mdcalendar.core.designsystem.MdEditorDimens
import com.adamfoerster.mdcalendar.core.designsystem.MdIcons
import com.adamfoerster.mdcalendar.core.designsystem.MdMonthDimens
import com.adamfoerster.mdcalendar.core.designsystem.MdShellDimens
import com.adamfoerster.mdcalendar.core.designsystem.MdTheme

/** `.am-field`: the label above, [content] (an input box) under it, then the error and the hint. The label wraps, never clips. */
@Composable
fun MdFieldFrame(
    label: String,
    modifier: Modifier = Modifier,
    error: String? = null,
    hint: String? = null,
    content: @Composable () -> Unit,
) {
    val c = MdTheme.colors
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(MdTheme.spacing.s2)) {
        Text(label, style = MdTheme.type.label, color = c.text)
        content()
        if (error != null) Text(error, style = MdTheme.type.caption, color = c.error)
        if (hint != null) Text(hint, style = MdTheme.type.caption, color = c.textMuted)
    }
}

/**
 * `.am-input`: 44dp high at least, elevated fill, strong hairline, radius `sm`. Focused = `focusRing` outline;
 * [invalid] = `error` outline plus a 2dp `error` bar inside it at the start.
 */
@Composable
fun MdInputBox(
    modifier: Modifier = Modifier,
    invalid: Boolean = false,
    focused: Boolean = false,
    minHeight: Dp = MdEditorDimens.inputMinHeight,
    onClick: (() -> Unit)? = null,
    role: Role? = null,
    content: @Composable RowScope.() -> Unit,
) {
    val c = MdTheme.colors
    val shape = RoundedCornerShape(MdTheme.radii.sm)
    val outline = when {
        invalid -> c.error
        focused -> c.focusRing
        else -> c.borderStrong
    }
    val width = if (focused) MdTheme.borders.rule else MdTheme.borders.hairline
    val hairline = MdTheme.borders.hairline
    val barColor = c.error
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = minHeight)
            .clip(shape)
            .background(c.surfaceElevated)
            .then(if (onClick != null) Modifier.clickable(role = role, onClick = onClick) else Modifier)
            .drawBehind {
                if (invalid) {
                    val inset = hairline.toPx()
                    drawRect(
                        color = barColor,
                        topLeft = Offset(inset, inset),
                        size = Size(MdEditorDimens.invalidBar.toPx(), size.height - 2 * inset),
                    )
                }
            }
            .border(BorderStroke(width, outline), shape)
            .padding(horizontal = MdTheme.spacing.s3),
        horizontalArrangement = Arrangement.spacedBy(MdTheme.spacing.s2),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}

/**
 * A text input with its label. [onFocusLost] runs once when the focus leaves the field (the time fields tidy their text
 * there); [keyboardType] picks the soft keyboard.
 */
@Composable
fun MdTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    singleLine: Boolean = true,
    minHeight: Dp = MdEditorDimens.inputMinHeight,
    keyboardType: KeyboardType = KeyboardType.Text,
    invalid: Boolean = false,
    error: String? = null,
    hint: String? = null,
    onFocusLost: () -> Unit = {},
) {
    val c = MdTheme.colors
    var focused by remember { mutableStateOf(false) }
    var hadFocus by remember { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }
    val pad = if (singleLine) MdTheme.spacing.s2 else MdTheme.spacing.s3
    val bringIntoView = remember { BringIntoViewRequester() }
    var height by remember { mutableIntStateOf(0) }
    val lineAndPad = with(LocalDensity.current) { (MdTheme.type.body.lineHeight.toPx() + pad.toPx()) }
    // A multi-line field that grows while it has focus keeps its last line (and the padding under it) on screen.
    LaunchedEffect(value, height, focused) {
        if (focused && !singleLine && height > 0) {
            bringIntoView.bringIntoView(Rect(0f, maxOf(0f, height - lineAndPad), 1f, height.toFloat()))
        }
    }
    MdFieldFrame(label, modifier, error = error, hint = hint) {
        MdInputBox(
            modifier = Modifier.pointerInput(Unit) { detectTapGestures { focusRequester.requestFocus() } },
            invalid = invalid,
            focused = focused,
            minHeight = minHeight,
        ) {
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = singleLine,
                textStyle = MdTheme.type.body.copy(color = c.text),
                cursorBrush = SolidColor(c.text),
                keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = pad)
                    .focusRequester(focusRequester)
                    .bringIntoViewRequester(bringIntoView)
                    .onSizeChanged { height = it.height }
                    .onFocusChanged { state ->
                        focused = state.isFocused
                        if (state.isFocused) {
                            hadFocus = true
                        } else if (hadFocus) {
                            hadFocus = false
                            onFocusLost()
                        }
                    },
            )
        }
    }
}

/** A field that shows a date and opens a picker when tapped; it is not typed into. */
@Composable
fun MdDateField(
    value: String,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    invalid: Boolean = false,
    error: String? = null,
) {
    val c = MdTheme.colors
    MdFieldFrame(label, modifier, error = error) {
        MdInputBox(invalid = invalid, onClick = onClick, role = Role.Button) {
            Text(value, style = MdTheme.type.body, color = c.text, modifier = Modifier.weight(1f))
            Icon(MdIcons.Calendar, contentDescription = null, tint = c.textMuted, modifier = Modifier.size(MdShellDimens.iconSmall))
        }
    }
}

/** One choice of an [MdSelectField]: its name and the colour of its swatch. */
data class MdSelectOption(val text: String, val swatch: Color? = null)

/** A select that opens its list right under the field (in the layout, so it also renders offscreen); each row is 44dp high. */
@Composable
fun MdSelectField(
    label: String,
    options: List<MdSelectOption>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    forceClosed: Boolean = false,
) {
    val c = MdTheme.colors
    var open by remember { mutableStateOf(false) }
    LaunchedEffect(forceClosed) { if (forceClosed) open = false }
    val current = options[selectedIndex]
    MdFieldFrame(label, modifier) {
        MdInputBox(focused = open, onClick = { open = !open }, role = Role.DropdownList) {
            current.swatch?.let { Swatch(it) }
            Text(current.text, style = MdTheme.type.body, color = c.text, modifier = Modifier.weight(1f))
            Icon(MdIcons.ChevronDown, contentDescription = null, tint = c.textMuted, modifier = Modifier.size(MdShellDimens.icon))
        }
        if (open) {
            val shape = RoundedCornerShape(MdTheme.radii.sm)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .background(c.surfaceElevated)
                    .border(BorderStroke(MdTheme.borders.hairline, c.borderStrong), shape),
            ) {
                options.forEachIndexed { index, option ->
                    val picked = index == selectedIndex
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = MdEditorDimens.inputMinHeight)
                            .background(if (picked) c.selected else Color.Transparent)
                            .clickable(role = Role.DropdownList) { open = false; onSelect(index) }
                            .padding(horizontal = MdTheme.spacing.s3),
                        horizontalArrangement = Arrangement.spacedBy(MdTheme.spacing.s2),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        option.swatch?.let { Swatch(it) }
                        Text(option.text, style = MdTheme.type.body, color = c.text, modifier = Modifier.weight(1f))
                        if (picked) {
                            Icon(MdIcons.Check, contentDescription = null, tint = c.text, modifier = Modifier.size(MdShellDimens.icon))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Swatch(color: Color) {
    Box(
        Modifier
            .size(MdMonthDimens.categorySquare)
            .background(color, RoundedCornerShape(MdTheme.radii.xs)),
    )
}

/** `.am-toggle-row`: the label and a switch; the whole row (at least 44dp high) is the touch target. */
@Composable
fun MdToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = MdEditorDimens.toggleRowMinHeight)
            .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange),
        horizontalArrangement = Arrangement.spacedBy(MdTheme.spacing.s5),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MdTheme.type.label, color = MdTheme.colors.text, modifier = Modifier.weight(1f))
        MdToggle(checked)
    }
}

/** `.am-toggle`: 44 x 24 pill with a 16dp thumb; it only draws, the row around it takes the touch. */
@Composable
fun MdToggle(checked: Boolean, modifier: Modifier = Modifier) {
    val c = MdTheme.colors
    val shape = RoundedCornerShape(percent = 50)
    Box(
        modifier = modifier
            .size(MdEditorDimens.toggleWidth, MdEditorDimens.toggleHeight)
            .clip(shape)
            .background(if (checked) c.primary else c.surfaceSunken)
            .border(BorderStroke(MdTheme.borders.hairline, if (checked) c.primary else c.borderStrong), shape),
        contentAlignment = Alignment.CenterStart,
    ) {
        val x = if (checked) MdEditorDimens.toggleThumbInset + MdEditorDimens.toggleTravel else MdEditorDimens.toggleThumbInset
        Box(
            Modifier
                .offset(x = x)
                .size(MdEditorDimens.toggleThumb)
                .background(if (checked) c.onPrimary else c.textMuted, RoundedCornerShape(percent = 50)),
        )
    }
}
