package com.adamfoerster.mdcalendar.core.designsystem.components

import androidx.compose.foundation.background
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
import androidx.compose.ui.draw.clip
import com.adamfoerster.mdcalendar.core.designsystem.MdIcons
import com.adamfoerster.mdcalendar.core.designsystem.MdShellDimens
import com.adamfoerster.mdcalendar.core.designsystem.MdTheme

enum class MdAlertKind { Success, Info, Warning, Error }

/** `.am-alert`: a soft-coloured block with an icon, an optional title (h5) and a body (body-sm). */
@Composable
fun MdAlert(kind: MdAlertKind, body: String, modifier: Modifier = Modifier, title: String? = null) {
    val c = MdTheme.colors
    val (background, tint) = when (kind) {
        MdAlertKind.Success -> c.successSoft to c.success
        MdAlertKind.Info -> c.infoSoft to c.info
        MdAlertKind.Warning -> c.warningSoft to c.warning
        MdAlertKind.Error -> c.errorSoft to c.error
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(MdTheme.radii.sm))
            .background(background)
            .padding(MdTheme.spacing.s4),
        horizontalArrangement = Arrangement.spacedBy(MdTheme.spacing.s3),
    ) {
        Icon(
            if (kind == MdAlertKind.Success) MdIcons.Check else MdIcons.Info,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.padding(top = MdTheme.spacing.s0_5).size(MdShellDimens.icon),
        )
        Column(verticalArrangement = Arrangement.spacedBy(MdTheme.spacing.s0_5), modifier = Modifier.weight(1f)) {
            if (title != null) Text(title, style = MdTheme.type.h5, color = MdTheme.colors.text)
            Text(body, style = MdTheme.type.bodySm, color = MdTheme.colors.text)
        }
    }
}
