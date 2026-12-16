package com.adamfoerster.mdcalendar.core.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import com.adamfoerster.mdcalendar.core.designsystem.MdIcons
import com.adamfoerster.mdcalendar.core.designsystem.MdShellDimens
import com.adamfoerster.mdcalendar.core.designsystem.MdTheme

/** Looks like `.am-input.am-search` but only opens search; it is not editable yet. */
@Composable
fun MdSearchTrigger(
    placeholder: String,
    kbdHint: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = MdTheme.colors
    val shape = RoundedCornerShape(MdTheme.radii.sm)
    Row(
        modifier = modifier
            .width(MdShellDimens.searchWidth)
            .height(MdShellDimens.segmentedHeight)
            .clip(shape)
            .background(c.surfaceElevated)
            .border(MdTheme.borders.hairline, c.borderStrong, shape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = MdTheme.spacing.s3),
        horizontalArrangement = Arrangement.spacedBy(MdTheme.spacing.s2),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(MdIcons.Search, contentDescription = null, tint = c.textMuted, modifier = Modifier.size(MdShellDimens.icon))
        Text(
            placeholder,
            style = MdTheme.type.bodySm,
            color = c.textMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Box(
            modifier = Modifier
                .border(MdTheme.borders.hairline, c.border, RoundedCornerShape(MdTheme.radii.xs))
                .padding(horizontal = MdTheme.spacing.s1 + MdTheme.spacing.s0_5),
        ) {
            Text(kbdHint, style = MdTheme.type.mono.copy(fontSize = MdTheme.type.caption.fontSize), color = c.textMuted)
        }
    }
}
