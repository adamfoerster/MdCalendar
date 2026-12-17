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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import com.adamfoerster.mdcalendar.core.designsystem.MdShellDimens
import com.adamfoerster.mdcalendar.core.designsystem.MdTheme

/**
 * `.am-seg`: a segmented control, [height] high (40dp by default); the selected segment is primary. [label] is the accessibility label.
 * [counts], when given, puts a number after each item's text; [small] is `.am-seg--sm` (smaller text).
 */
@Composable
fun MdSegmented(
    items: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    counts: List<Int>? = null,
    height: Dp = MdShellDimens.segmentedHeight,
    small: Boolean = false,
) {
    val c = MdTheme.colors
    val outer = RoundedCornerShape(MdTheme.radii.sm)
    val inner = RoundedCornerShape(MdTheme.radii.xs)
    Row(
        modifier = modifier
            .height(height)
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
                val color = if (selected) c.onPrimary else c.textMuted
                val style = if (small) MdTheme.type.caption.copy(fontWeight = FontWeight.W500) else MdTheme.type.label
                Row(horizontalArrangement = Arrangement.spacedBy(MdTheme.spacing.s1), verticalAlignment = Alignment.CenterVertically) {
                    Text(text, style = style, color = color, maxLines = 1)
                    if (counts != null) Text(counts[i].toString(), style = MdTheme.type.caption, color = color, maxLines = 1)
                }
            }
        }
    }
}
