package com.adamfoerster.mdcalendar.core.designsystem.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import com.adamfoerster.mdcalendar.core.designsystem.MdShellDimens
import com.adamfoerster.mdcalendar.core.designsystem.MdTheme

/** A centred empty state. */
@Composable
fun MdPlaceholder(title: String, body: String, icon: ImageVector, modifier: Modifier = Modifier) {
    val c = MdTheme.colors
    Column(
        modifier = modifier.fillMaxSize().padding(MdTheme.spacing.s5),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(MdTheme.spacing.s2, Alignment.CenterVertically),
    ) {
        Icon(icon, contentDescription = null, tint = c.textMuted, modifier = Modifier.size(MdShellDimens.iconLarge))
        Text(title, style = MdTheme.type.h4, color = c.text, textAlign = TextAlign.Center)
        Text(body, style = MdTheme.type.bodySm, color = c.textMuted, textAlign = TextAlign.Center)
    }
}
