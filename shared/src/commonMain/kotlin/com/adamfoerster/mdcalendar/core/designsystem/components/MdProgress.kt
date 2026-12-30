package com.adamfoerster.mdcalendar.core.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.Dp
import com.adamfoerster.mdcalendar.core.designsystem.MdOnboardingDimens
import com.adamfoerster.mdcalendar.core.designsystem.MdTheme

/** A line of text with a thin bar under it; a [total] of 0 means there is nothing to measure, so no bar. */
@Composable
fun MdProgress(
    text: String,
    done: Int,
    total: Int,
    modifier: Modifier = Modifier,
    horizontalPadding: Dp = MdTheme.spacing.s4,
) {
    Column(
        modifier = modifier.fillMaxWidth().padding(horizontal = horizontalPadding, vertical = MdTheme.spacing.s2),
        verticalArrangement = Arrangement.spacedBy(MdTheme.spacing.s1),
    ) {
        Text(text, style = MdTheme.type.caption, color = MdTheme.colors.text)
        if (total > 0) {
            val shape = RoundedCornerShape(MdTheme.radii.xs / 2)
            Box(Modifier.fillMaxWidth().height(MdOnboardingDimens.stepBarHeight).clip(shape).background(MdTheme.colors.border)) {
                Box(
                    Modifier.fillMaxWidth((done.toFloat() / total).coerceIn(0f, 1f)).fillMaxHeight()
                        .background(MdTheme.colors.accent),
                )
            }
        }
    }
}
