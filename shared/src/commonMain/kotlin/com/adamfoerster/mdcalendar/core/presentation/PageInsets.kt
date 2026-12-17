package com.adamfoerster.mdcalendar.core.presentation

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.max
import com.adamfoerster.mdcalendar.core.designsystem.MdDayDimens
import com.adamfoerster.mdcalendar.core.designsystem.MdShellDimens
import com.adamfoerster.mdcalendar.core.designsystem.MdSpacing
import com.adamfoerster.mdcalendar.core.designsystem.components.tabBarBottomPadding

/** The footer's bottom padding of a full-screen page: 16dp, or the navigation-bar inset when that is larger (as the tab bar does). */
fun eventFooterBottomPadding(inset: Dp): Dp = max(MdSpacing().s4, inset)

/** How far above the bottom a full-screen page's snackbar sits: it rises with the footer. */
fun eventSnackbarBottom(inset: Dp): Dp =
    MdDayDimens.eventSnackbarBottom + (eventFooterBottomPadding(inset) - MdSpacing().s4)

/**
 * How far the keyboard rises above the tab bar of the phone Search tab: the list keeps this much bottom padding so its last row
 * can be scrolled clear of the keyboard. [ime] and [nav] are the bottom keyboard and navigation-bar insets.
 */
fun searchImeOverlap(ime: Dp, nav: Dp): Dp =
    max(0.dp, ime - (MdShellDimens.tabBarMinHeight + tabBarBottomPadding(nav)))
