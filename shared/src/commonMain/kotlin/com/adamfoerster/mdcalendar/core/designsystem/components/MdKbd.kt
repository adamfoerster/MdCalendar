package com.adamfoerster.mdcalendar.core.designsystem.components

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.adamfoerster.mdcalendar.core.designsystem.MdTheme

/** `kbd`: a key cap (a hairline box with the key name in small mono text). */
@Composable
fun MdKbd(text: String, modifier: Modifier = Modifier) {
    val c = MdTheme.colors
    Box(
        modifier = modifier
            .border(MdTheme.borders.hairline, c.border, RoundedCornerShape(MdTheme.radii.xs))
            .padding(horizontal = MdTheme.spacing.s1 + MdTheme.spacing.s0_5),
    ) {
        Text(text, style = MdTheme.type.mono.copy(fontSize = MdTheme.type.caption.fontSize), color = c.textMuted)
    }
}
