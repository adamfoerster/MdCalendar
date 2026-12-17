package com.adamfoerster.mdcalendar.core.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import com.adamfoerster.mdcalendar.core.designsystem.MdImportDimens
import com.adamfoerster.mdcalendar.core.designsystem.MdTheme

/** `.am-radio`: a dot and a label that wraps; the whole row, at least [minHeight] high, is the touch target. */
@Composable
fun MdRadioRow(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    minHeight: Dp = MdImportDimens.radioRowPhone,
) {
    val c = MdTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = minHeight)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick),
        horizontalArrangement = Arrangement.spacedBy(MdTheme.spacing.s3),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(MdImportDimens.radioDot)
                .background(c.surfaceElevated, CircleShape)
                .border(MdTheme.borders.hairline, if (selected) c.primary else c.borderStrong, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            if (selected) {
                Box(Modifier.size(MdImportDimens.radioDotInner).background(c.primary, CircleShape))
            }
        }
        Text(label, style = MdTheme.type.label, color = c.text, modifier = Modifier.weight(1f))
    }
}
