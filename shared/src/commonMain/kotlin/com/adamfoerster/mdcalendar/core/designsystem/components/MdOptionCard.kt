package com.adamfoerster.mdcalendar.core.designsystem.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import com.adamfoerster.mdcalendar.core.designsystem.MdOnboardingDimens
import com.adamfoerster.mdcalendar.core.designsystem.MdShellDimens
import com.adamfoerster.mdcalendar.core.designsystem.MdTheme

/** `.vcard`: a whole-row choice with an icon, a title and a muted description. */
@Composable
fun MdOptionCard(icon: ImageVector, title: String, description: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    val c = MdTheme.colors
    val shape = RoundedCornerShape(MdTheme.radii.md)
    Row(
        modifier = modifier
            .alpha(if (enabled) 1f else MdOnboardingDimens.disabledAlpha)
            .fillMaxWidth()
            .clip(shape)
            .background(c.surfaceElevated)
            .border(BorderStroke(MdTheme.borders.hairline, c.borderStrong), shape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = MdTheme.spacing.s4, vertical = MdOnboardingDimens.cardPadV),
        horizontalArrangement = Arrangement.spacedBy(MdTheme.spacing.s3),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = c.accentText, modifier = Modifier.size(MdShellDimens.iconLarge))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MdTheme.type.label, color = c.text)
            Text(description, style = MdTheme.type.caption, color = c.textMuted)
        }
    }
}
