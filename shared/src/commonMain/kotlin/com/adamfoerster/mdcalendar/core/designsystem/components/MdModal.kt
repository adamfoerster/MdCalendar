package com.adamfoerster.mdcalendar.core.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import com.adamfoerster.mdcalendar.core.designsystem.MdDayDimens
import com.adamfoerster.mdcalendar.core.designsystem.MdElevation
import com.adamfoerster.mdcalendar.core.designsystem.MdIcons
import com.adamfoerster.mdcalendar.core.designsystem.MdTheme

/**
 * `.scrim` + `.modal` without a header: the scrim, Esc, the accent top border and the shadow around [content], drawn in the
 * composition tree (not a `Dialog` window, so it also renders offscreen). Clicking the scrim or pressing Esc calls [onDismiss].
 * The panel sits [top] from the top, centred; [modifier] sizes it.
 */
@Composable
fun MdModalFrame(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    top: Dp = MdTheme.spacing.s0_5,
    content: @Composable ColumnScope.() -> Unit,
) {
    val c = MdTheme.colors
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
    val shape = RoundedCornerShape(MdTheme.radii.md)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .focusRequester(focus)
            .focusable()
            .onPreviewKeyEvent {
                if (it.key == Key.Escape && it.type == KeyEventType.KeyDown) {
                    onDismiss()
                    true
                } else {
                    false
                }
            },
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(c.scrim)
                .pointerInput(onDismiss) { detectTapGestures { onDismiss() } },
        )
        Column(
            modifier = modifier
                .align(Alignment.TopCenter)
                .padding(top = top)
                .shadow(MdElevation.e3, shape)
                .clip(shape)
                .background(c.surfaceElevated)
                .topBorder(MdTheme.borders.rule, c.accent)
                .pointerInput(Unit) { detectTapGestures { } },
            content = content,
        )
    }
}

/**
 * A [MdModalFrame] with a title row (and an X) over the body.
 * [eyebrow] is a line of small text above the title (mono unless [eyebrowStyle] is given; it may wrap); with [scrollBody] the body scrolls when the window
 * is too short, while the header and the footer stay in view.
 */
@Composable
fun MdModal(
    title: String,
    closeLabel: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    top: Dp = MdTheme.spacing.s0_5,
    eyebrow: String? = null,
    eyebrowStyle: TextStyle? = null,
    scrollBody: Boolean = false,
    bodyGap: Dp = MdTheme.spacing.s4,
    footer: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val c = MdTheme.colors
    MdModalFrame(onDismiss = onDismiss, modifier = modifier, top = top) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = MdTheme.spacing.s5, end = MdTheme.spacing.s5,
                    top = MdTheme.spacing.s5, bottom = MdTheme.spacing.s3,
                ),
            horizontalArrangement = Arrangement.spacedBy(MdTheme.spacing.s4),
            verticalAlignment = if (eyebrow == null) Alignment.CenterVertically else Alignment.Top,
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(MdTheme.spacing.s1)) {
                if (eyebrow != null) {
                    Text(
                        eyebrow,
                        style = eyebrowStyle ?: MdTheme.type.mono.copy(fontSize = MdDayDimens.fileNameSize, lineHeight = MdDayDimens.fileNameLine),
                        color = c.accentText,
                    )
                }
                Text(title, style = MdTheme.type.h3, color = c.text)
            }
            MdIconButton(MdIcons.Close, closeLabel, onDismiss, small = true)
        }
        Column(
            modifier = (if (scrollBody) Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()) else Modifier)
                .fillMaxWidth()
                .padding(
                    start = MdTheme.spacing.s5, end = MdTheme.spacing.s5,
                    top = MdTheme.spacing.s3, bottom = MdTheme.spacing.s5,
                ),
            verticalArrangement = Arrangement.spacedBy(bodyGap),
        ) { content() }
        if (footer != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(c.surface)
                    .topBorder(MdTheme.borders.hairline, c.border)
                    .padding(horizontal = MdTheme.spacing.s5, vertical = MdTheme.spacing.s4),
                horizontalArrangement = Arrangement.spacedBy(MdTheme.spacing.s3, Alignment.End),
            ) { footer() }
        }
    }
}
