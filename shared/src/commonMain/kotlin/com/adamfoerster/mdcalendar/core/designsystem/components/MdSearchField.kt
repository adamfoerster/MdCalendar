package com.adamfoerster.mdcalendar.core.designsystem.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import com.adamfoerster.mdcalendar.core.designsystem.MdEditorDimens
import com.adamfoerster.mdcalendar.core.designsystem.MdIcons
import com.adamfoerster.mdcalendar.core.designsystem.MdSearchDimens
import com.adamfoerster.mdcalendar.core.designsystem.MdShellDimens
import com.adamfoerster.mdcalendar.core.designsystem.MdTheme

/**
 * `.am-input.am-search`: a Search icon, the text (or [placeholder]) and, while there is text, a clear (X) button with a 44dp touch target.
 * [large] is the desktop modal's field (52dp, 18sp). [autofocus] focuses the field when it first appears, with the existing text
 * selected when [selectOnFocus]. Keys can be taken with `onPreviewKeyEvent` on [modifier].
 */
@Composable
fun MdSearchField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    clearLabel: String,
    onClear: () -> Unit,
    modifier: Modifier = Modifier,
    large: Boolean = false,
    autofocus: Boolean = false,
    selectOnFocus: Boolean = false,
) {
    val c = MdTheme.colors
    val focusRequester = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    var focused by remember { mutableStateOf(false) }
    var field by remember {
        mutableStateOf(TextFieldValue(value, if (selectOnFocus) TextRange(0, value.length) else TextRange(value.length)))
    }
    val shown = if (field.text == value) field else TextFieldValue(value, TextRange(value.length))
    LaunchedEffect(Unit) { if (autofocus) runCatching { focusRequester.requestFocus() } }

    val textStyle = (if (large) MdTheme.type.bodyLg else MdTheme.type.body).copy(color = c.text)
    MdInputBox(
        modifier = modifier.pointerInput(Unit) { detectTapGestures { focusRequester.requestFocus() } },
        focused = focused,
        minHeight = if (large) MdSearchDimens.desktopFieldMinHeight else MdEditorDimens.inputMinHeight,
    ) {
        Icon(MdIcons.Search, contentDescription = null, tint = c.textMuted, modifier = Modifier.size(MdShellDimens.icon))
        BasicTextField(
            value = shown,
            onValueChange = {
                field = it
                if (it.text != value) onValueChange(it.text)
            },
            singleLine = true,
            textStyle = textStyle,
            cursorBrush = SolidColor(c.text),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { keyboard?.hide() }),
            modifier = Modifier
                .weight(1f)
                .focusRequester(focusRequester)
                .onFocusChanged { focused = it.isFocused },
            decorationBox = { inner ->
                Box(contentAlignment = Alignment.CenterStart) {
                    if (value.isEmpty()) Text(placeholder, style = textStyle.copy(color = c.textMuted))
                    inner()
                }
            },
        )
        if (value.isNotEmpty()) {
            Box(
                modifier = Modifier
                    .size(MdShellDimens.iconButton)
                    .clickable(role = Role.Button, onClick = onClear)
                    .semantics { contentDescription = clearLabel },
                contentAlignment = Alignment.Center,
            ) {
                Icon(MdIcons.Close, contentDescription = null, tint = c.textMuted, modifier = Modifier.size(MdShellDimens.icon))
            }
        }
    }
}
