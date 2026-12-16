package com.adamfoerster.mdcalendar.core.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import com.adamfoerster.mdcalendar.core.designsystem.MdDayDimens
import com.adamfoerster.mdcalendar.core.designsystem.MdTheme

/** `.chip`: a category label, a small coloured square and the name on the category's soft background. */
@Composable
fun MdChip(text: String, color: Color, soft: Color, onSoft: Color, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(MdTheme.radii.xs)
    Row(
        modifier = modifier
            .height(MdDayDimens.chipHeight)
            .background(soft, shape)
            .padding(horizontal = MdDayDimens.chipPadH),
        horizontalArrangement = Arrangement.spacedBy(MdDayDimens.chipGap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(MdDayDimens.chipSquare).background(color, shape))
        Text(text, style = MdTheme.type.caption, fontWeight = FontWeight.Medium, color = onSoft, maxLines = 1)
    }
}
