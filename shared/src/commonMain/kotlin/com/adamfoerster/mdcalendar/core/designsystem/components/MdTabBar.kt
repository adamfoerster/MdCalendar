package com.adamfoerster.mdcalendar.core.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.max
import com.adamfoerster.mdcalendar.core.designsystem.MdShellDimens
import com.adamfoerster.mdcalendar.core.designsystem.MdTheme
import androidx.compose.foundation.layout.RowScope

/** The tab bar's bottom padding: at least [MdShellDimens.tabBarBottomPad], more when the navigation bar needs it. */
fun tabBarBottomPadding(inset: Dp): Dp = max(MdShellDimens.tabBarBottomPad, inset)

@Immutable
data class MdTab(val icon: ImageVector, val label: String)

/** `.m-tabs`: equal-width bottom tabs; the selected one is `text` with a 2dp accent top border. */
@Composable
fun MdTabBar(
    items: List<MdTab>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    bottomInsets: WindowInsets = WindowInsets.navigationBars,
) {
    val c = MdTheme.colors
    val bottom = tabBarBottomPadding(bottomInsets.asPaddingValues().calculateBottomPadding())
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(c.surface)
            .topBorder(MdTheme.borders.hairline, c.border)
            .padding(bottom = bottom)
            .then(if (label != null) Modifier.semantics { contentDescription = label } else Modifier),
    ) {
        items.forEachIndexed { i, tab -> Tab(tab, i == selectedIndex) { onSelect(i) } }
    }
}

@Composable
private fun RowScope.Tab(tab: MdTab, selected: Boolean, onClick: () -> Unit) {
    val c = MdTheme.colors
    val tint = if (selected) c.text else c.textMuted
    Column(
        modifier = Modifier
            .weight(1f)
            .defaultMinSize(minHeight = MdShellDimens.tabBarMinHeight)
            .topBorder(MdTheme.borders.rule, if (selected) c.accent else Color.Transparent)
            .clickable(role = Role.Tab, onClick = onClick)
            .semantics { this.selected = selected }
            .padding(top = MdTheme.spacing.s2, bottom = MdTheme.spacing.s1),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(MdTheme.spacing.s0_5, Alignment.CenterVertically),
    ) {
        Icon(tab.icon, contentDescription = null, tint = tint, modifier = Modifier.size(MdShellDimens.icon))
        Text(tab.label, style = MdTheme.type.caption.copy(fontWeight = FontWeight.W500), color = tint, maxLines = 1)
    }
}
