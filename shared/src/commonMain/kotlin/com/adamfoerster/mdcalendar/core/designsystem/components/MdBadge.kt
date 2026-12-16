package com.adamfoerster.mdcalendar.core.designsystem.components

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import com.adamfoerster.mdcalendar.core.designsystem.MdTheme
import com.adamfoerster.mdcalendar.core.designsystem.MdBadgeDimens

/** `.badge`: a small label; [accent] draws it in the accent colour with a 1dp outline. */
@Composable
fun MdBadge(text: String, modifier: Modifier = Modifier, accent: Boolean = false) {
    val c = MdTheme.colors
    val shape = RoundedCornerShape(MdTheme.radii.xs)
    Box(
        modifier = modifier
            .height(MdBadgeDimens.height)
            .then(if (accent) Modifier.border(MdTheme.borders.hairline, c.accent, shape) else Modifier)
            .padding(horizontal = MdTheme.spacing.s2),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = MdTheme.type.caption, fontWeight = FontWeight.Medium, color = if (accent) c.accentText else c.textMuted, maxLines = 1)
    }
}
