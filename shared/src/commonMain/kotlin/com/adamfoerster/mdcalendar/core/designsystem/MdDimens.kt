package com.adamfoerster.mdcalendar.core.designsystem

import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Immutable
data class MdSpacing(
    val s0_5: Dp = 2.dp,
    val s1: Dp = 4.dp,
    val s2: Dp = 8.dp,
    val s3: Dp = 12.dp,
    val s4: Dp = 16.dp,
    val s5: Dp = 24.dp,
    val s6: Dp = 32.dp,
    val s7: Dp = 48.dp,
    val s8: Dp = 64.dp,
)

@Immutable
data class MdRadii(val xs: Dp = 2.dp, val sm: Dp = 3.dp, val md: Dp = 4.dp)

@Immutable
data class MdBorders(val hairline: Dp = 1.dp, val rule: Dp = 2.dp)

/** Shadow elevations (`--elevation-1..3`). */
object MdElevation {
    val e1: Dp = 1.dp
    val e2: Dp = 8.dp
    val e3: Dp = 24.dp
}

/** Animation durations in ms (`--duration-fast/base/slow`). */
object MdDurations {
    const val FAST = 140
    const val BASE = 220
    const val SLOW = 320
}

/** Fixed measurements of the onboarding screens (m1 / d1). */
object MdOnboardingDimens {
    val splitLeftWidth: Dp = 520.dp
    val formWidth: Dp = 480.dp
    val ruleWidth: Dp = 72.dp
    val leftTextMaxWidth: Dp = 400.dp
    val stepBarHeight: Dp = 3.dp
    val stepBarGap: Dp = 6.dp
    val disabledAlpha: Float = 0.45f
    val cardPadV: Dp = 12.dp
    val phoneGap: Dp = 20.dp
    val displaySize: TextUnit = 52.sp
    val displayLine: TextUnit = 56.sp
    val titleSize: TextUnit = 40.sp
    val titleLine: TextUnit = 46.sp
    val codeSize: TextUnit = 12.sp
    val codeSizeInverse: TextUnit = 13.sp
    val codeLine: TextUnit = 19.sp
}

/** Fixed measurements of the app shell (phone tab bar + FAB, desktop sidebar + toolbar). */
object MdShellDimens {
    val tabBarMinHeight: Dp = 56.dp
    val tabBarBottomPad: Dp = 12.dp
    val fabSize: Dp = 56.dp
    val fabEnd: Dp = 16.dp
    val fabBottom: Dp = 84.dp
    val sidebarWidth: Dp = 264.dp
    val toolbarHeight: Dp = 72.dp
    val searchWidth: Dp = 210.dp
    val segmentedHeight: Dp = 40.dp
    val iconButton: Dp = 44.dp
    val iconButtonSmall: Dp = 36.dp
    val icon: Dp = 20.dp
    val iconSmall: Dp = 16.dp
    val iconLarge: Dp = 24.dp
    val searchModalWidth: Dp = 720.dp
    val searchModalTop: Dp = 72.dp
    val searchModalBodyHeight: Dp = 240.dp
}

/** Fixed measurements of the Month screen (m2 phone / d2 desktop). */
object MdMonthDimens {
    val phoneCellHeight: Dp = 52.dp
    val phoneDayCircle: Dp = 28.dp
    val phoneDayNumberSize: TextUnit = 15.sp
    val phoneSelectedRule: Dp = 2.dp
    val phoneSidePad: Dp = 16.dp
    val dot: Dp = 6.dp
    val dotGap: Dp = 3.dp
    val dotRadius: Dp = 1.dp
    val desktopDayCircle: Dp = 26.dp
    val cellPad: Dp = 6.dp
    val pillHeight: Dp = 22.dp
    val pillBar: Dp = 3.dp
    val pillPadH: Dp = 6.dp
    val agendaTimeWidth: Dp = 52.dp
    val agendaBar: Dp = 3.dp
    val agendaTitleSize: TextUnit = 16.sp
    val agendaTitleLine: TextUnit = 22.sp
    val agendaEndSize: TextUnit = 12.sp
    val agendaFabClearance: Dp = 96.dp
    val miniDayHeight: Dp = 30.dp
    val markDot: Dp = 4.dp
    val markInset: Dp = 5.dp
    val categorySquare: Dp = 10.dp
    val calItemMinHeight: Dp = 32.dp
    val outAlphaPhone: Float = 0.7f
    val outAlphaMini: Float = 0.6f
    val outBgAlphaDesktop: Float = 0.35f
}
