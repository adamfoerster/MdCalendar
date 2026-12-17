package com.adamfoerster.mdcalendar.core.presentation

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.max
import com.adamfoerster.mdcalendar.core.designsystem.MdDayDimens
import com.adamfoerster.mdcalendar.core.designsystem.MdSpacing

/** The footer's bottom padding of a full-screen page: 16dp, or the navigation-bar inset when that is larger (as the tab bar does). */
fun eventFooterBottomPadding(inset: Dp): Dp = max(MdSpacing().s4, inset)

/** How far above the bottom a full-screen page's snackbar sits: it rises with the footer. */
fun eventSnackbarBottom(inset: Dp): Dp =
    MdDayDimens.eventSnackbarBottom + (eventFooterBottomPadding(inset) - MdSpacing().s4)
