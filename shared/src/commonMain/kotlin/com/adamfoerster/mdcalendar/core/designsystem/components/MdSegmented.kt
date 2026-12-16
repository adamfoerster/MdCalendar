package com.adamfoerster.mdcalendar.core.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.adamfoerster.mdcalendar.core.designsystem.MdShellDimens
import com.adamfoerster.mdcalendar.core.designsystem.MdTheme

/** `.am-seg`: a segmented control, 40dp high; the selected segment is primary. [label] is the accessibility label. */
@Composable
fun MdSegmented(
    items: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
) {
    val c = MdTheme.colors
    val outer = RoundedCornerShape(MdTheme.radii.sm)
    val inner = RoundedCornerShape(MdTheme.radii.xs)
    Row(
        modifier = modifier
            .height(MdShellDimens.segmentedHeight)
            .clip(outer)
            .background(c.surfaceElevated)
            .border(MdTheme.borders.hairline, c.borderStrong, outer)
            .padding(MdTheme.spacing.s0_5)
            .then(if (label != null) Modifier.semantics { contentDescription = label } else Modifier),
        horizontalArrangement = Arrangement.spacedBy(MdTheme.spacing.s0_5),
    ) {
        items.forEachIndexed { i, text ->
            val selected = i == selectedIndex
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .clip(inner)
                    .background(if (selected) c.primary else Color.Transparent)
                    .clickable(role = Role.Tab) { onSelect(i) }
                    .padding(horizontal = MdTheme.spacing.s3),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text,
                    style = MdTheme.type.label,
                    color = if (selected) c.onPrimary else c.textMuted,
                    maxLines = 1,
                )
            }
        }
    }
}
