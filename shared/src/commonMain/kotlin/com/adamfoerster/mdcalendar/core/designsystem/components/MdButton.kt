package com.adamfoerster.mdcalendar.core.designsystem.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.adamfoerster.mdcalendar.core.designsystem.MdShellDimens
import com.adamfoerster.mdcalendar.core.designsystem.MdTheme

enum class MdButtonVariant { Primary, Secondary, Tertiary, Destructive }

enum class MdButtonSize { Sm, Md, Lg }

/** `.am-btn`: primary / secondary / tertiary / destructive; 32 / 40 / 48dp high. */
@Composable
fun MdButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: MdButtonVariant = MdButtonVariant.Primary,
    size: MdButtonSize = MdButtonSize.Md,
    block: Boolean = false,
    leadingIcon: ImageVector? = null,
    enabled: Boolean = true,
) {
    val c = MdTheme.colors
    val shape = RoundedCornerShape(MdTheme.radii.sm)
    val (background, content, borderColor) = when (variant) {
        MdButtonVariant.Primary -> Triple(c.primary, c.onPrimary, Color.Transparent)
        MdButtonVariant.Secondary -> Triple(Color.Transparent, c.text, c.borderStrong)
        MdButtonVariant.Tertiary -> Triple(Color.Transparent, c.text, Color.Transparent)
        MdButtonVariant.Destructive -> Triple(Color.Transparent, c.error, c.error)
    }
    val height = when (size) {
        MdButtonSize.Sm -> 32.dp
        MdButtonSize.Md -> 40.dp
        MdButtonSize.Lg -> 48.dp
    }
    val horizontal = when (size) {
        MdButtonSize.Sm -> MdTheme.spacing.s3
        MdButtonSize.Md -> MdTheme.spacing.s4
        MdButtonSize.Lg -> MdTheme.spacing.s5
    }
    val fontSize = when (size) {
        MdButtonSize.Sm -> 14.sp
        MdButtonSize.Md -> MdTheme.type.button.fontSize
        MdButtonSize.Lg -> 16.sp
    }
    Row(
        modifier = modifier
            .then(if (block) Modifier.fillMaxWidth() else Modifier)
            .alpha(if (enabled) 1f else 0.45f)
            .height(height)
            .clip(shape)
            .background(background)
            .border(BorderStroke(MdTheme.borders.hairline, borderColor), shape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = horizontal),
        horizontalArrangement = Arrangement.spacedBy(MdTheme.spacing.s2, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (leadingIcon != null) {
            Icon(leadingIcon, contentDescription = null, tint = content, modifier = Modifier.size(MdShellDimens.icon))
        }
        Text(text, style = MdTheme.type.button.copy(fontSize = fontSize), color = content, textAlign = TextAlign.Center)
    }
}
