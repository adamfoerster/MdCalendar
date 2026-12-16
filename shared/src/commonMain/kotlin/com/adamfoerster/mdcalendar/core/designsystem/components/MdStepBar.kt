package com.adamfoerster.mdcalendar.core.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import com.adamfoerster.mdcalendar.core.designsystem.MdOnboardingDimens
import com.adamfoerster.mdcalendar.core.designsystem.MdTheme

/** `.step`: [total] thin segments; the first [current] are accent, the rest border. */
@Composable
fun MdStepBar(current: Int, total: Int, modifier: Modifier = Modifier) {
    Row(modifier = modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(MdOnboardingDimens.stepBarGap)) {
        for (i in 1..total) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(MdOnboardingDimens.stepBarHeight)
                    .clip(RoundedCornerShape(MdTheme.radii.xs / 2))
                    .background(if (i <= current) MdTheme.colors.accent else MdTheme.colors.border),
            )
        }
    }
}
