package com.adamfoerster.mdcalendar.core.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.sp
import com.adamfoerster.mdcalendar.core.designsystem.MdOnboardingDimens
import com.adamfoerster.mdcalendar.core.designsystem.MdTheme

/** `.codebox`: monospace text on a sunken surface; [inverse] is the translucent-white variant used on the dark panel. */
@Composable
fun MdCodeBox(text: String, modifier: Modifier = Modifier, inverse: Boolean = false) {
    val c = MdTheme.colors
    val style: TextStyle = MdTheme.type.mono.copy(fontSize = if (inverse) MdOnboardingDimens.codeSizeInverse else MdOnboardingDimens.codeSize, lineHeight = MdOnboardingDimens.codeLine, letterSpacing = 0.sp)
    Text(
        text,
        style = style,
        color = if (inverse) c.textInverseMuted else c.text,
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(MdTheme.radii.sm))
            .background(if (inverse) c.textInverse.copy(alpha = 0.06f) else c.surfaceSunken)
            .padding(horizontal = MdTheme.spacing.s3, vertical = MdTheme.spacing.s3),
    )
}
