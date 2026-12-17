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
    val fabGap: Dp = 16.dp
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

/** Fixed measurements of the badge component. */
object MdBadgeDimens {
    val height: Dp = 22.dp
}

/** Fixed measurements of the Week screen (m3 phone / d3 desktop). */
object MdWeekDimens {
    val hourHeight: Dp = 44.dp
    val gutterWidth: Dp = 56.dp
    val hourLabelWidth: Dp = 52.dp
    val hourLabelPadEnd: Dp = 8.dp
    val hourLabelNudge: Dp = 8.dp
    val headerPadTop: Dp = 10.dp
    val headerPadH: Dp = 8.dp
    val headerPadBottom: Dp = 8.dp
    val allDayRowMinHeight: Dp = 36.dp
    val allDayLabelPadTop: Dp = 10.dp
    val allDayLabelPadEnd: Dp = 8.dp
    val allDayCellPadV: Dp = 4.dp
    val allDayCellPadH: Dp = 6.dp
    val allDayChipMinHeight: Dp = 24.dp
    val allDayChipPadV: Dp = 2.dp
    val allDayChipPadH: Dp = 8.dp
    val allDayChipTextSize: TextUnit = 12.sp
    val allDayChipTextLine: TextUnit = 16.sp
    val blockInsetStart: Dp = 3.dp
    val blockInsetEnd: Dp = 4.dp
    val blockGap: Dp = 1.dp
    val blockBar: Dp = 3.dp
    val blockPadV: Dp = 3.dp
    val blockPadH: Dp = 8.dp
    val compactPadV: Dp = 1.dp
    val compactPadH: Dp = 6.dp
    val blockTitleSize: TextUnit = 13.sp
    val blockTitleLine: TextUnit = 17.sp
    val compactTitleSize: TextUnit = 12.sp
    val compactTitleLine: TextUnit = 16.sp
    val blockTimeSize: TextUnit = 12.sp
    val blockTimeLine: TextUnit = 16.sp
    val nowLine: Dp = 2.dp
    val nowDot: Dp = 8.dp
    val phoneAgendaRowPadV: Dp = 10.dp
    val phoneAgendaTitleSize: TextUnit = 15.sp
    val phoneDayHeadingPadTop: Dp = 16.dp
    val phoneStripPadBottom: Dp = 4.dp
    /** A touch target of the "+N more" link in the all-day row. */
    val moreMinHeight: Dp = 24.dp
}

/** Fixed measurements of the Day screen (m4 / d4) and the Event screen (m5 / d4 panel). */
object MdDayDimens {
    val phoneHourHeight: Dp = 52.dp
    val panelWidth: Dp = 392.dp
    val allDayChipMinHeight: Dp = 28.dp
    val allDayChipPadV: Dp = 4.dp
    val allDayChipPadH: Dp = 10.dp
    val allDayChipTextSize: TextUnit = 13.sp
    val allDayChipTextLine: TextUnit = 18.sp
    val selectedRing: Dp = 2.dp
    val eventBodyPadTop: Dp = 20.dp
    /** Keeps the Event page's snackbar above its Delete / Edit footer. */
    val eventSnackbarBottom: Dp = 84.dp
    val eventTitleGap: Dp = 10.dp
    val kvPadV: Dp = 12.dp
    val kvIconGap: Dp = 12.dp
    val fileNameSize: TextUnit = 12.sp
    val fileNameLine: TextUnit = 18.sp
    val chipHeight: Dp = 24.dp
    val chipPadH: Dp = 10.dp
    val chipSquare: Dp = 8.dp
    val chipGap: Dp = 6.dp
    val panelHeadPadTop: Dp = 16.dp
    val panelHeadPadEnd: Dp = 16.dp
    val panelPadH: Dp = 24.dp
    val panelFootPadBottom: Dp = 24.dp
}

/** Fixed measurements of the event editor (m6 phone / d5 desktop modal) and its date picker. */
object MdEditorDimens {
    val inputMinHeight: Dp = 44.dp
    val descriptionMinHeight: Dp = 56.dp
    val toggleWidth: Dp = 44.dp
    val toggleHeight: Dp = 24.dp
    val toggleThumb: Dp = 16.dp
    val toggleThumbInset: Dp = 3.dp
    /** How far the thumb slides when the switch turns on. */
    val toggleTravel: Dp = 20.dp
    val toggleRowMinHeight: Dp = 44.dp
    val phoneBodyPadTop: Dp = 14.dp
    val phoneFieldGap: Dp = 14.dp
    val phoneGridGap: Dp = 12.dp
    val desktopFieldGap: Dp = 12.dp
    val desktopGridGap: Dp = 16.dp
    val modalWidth: Dp = 560.dp
    val modalTop: Dp = 20.dp
    /** The bar at the start of an invalid input. */
    val invalidBar: Dp = 2.dp
    val pickerCellPhone: Dp = 44.dp
    val pickerCellDesktop: Dp = 36.dp
    val pickerDesktopWidth: Dp = 320.dp
    val pickerPhoneMaxWidth: Dp = 360.dp
    val todayRule: Dp = 2.dp
    val todayRuleWidth: Dp = 16.dp
}

/** Fixed measurements of the import .ics screen (m7 phone / d6 desktop modal) and of the radio rows it uses. */
object MdImportDimens {
    val modalMaxWidth: Dp = 880.dp
    /** The space kept on each side of the modal when the window is narrow. */
    val modalMargin: Dp = 24.dp
    val modalTop: Dp = 64.dp
    val leftColumn: Dp = 300.dp
    val columnGap: Dp = 32.dp
    val leftColumnGap: Dp = 20.dp
    val dateColumn: Dp = 96.dp
    val dateBlock: Dp = 44.dp
    const val PREVIEW_ROWS_PHONE = 4
    const val PREVIEW_ROWS_DESKTOP = 5
    val phoneBodyPadTop: Dp = 20.dp
    val phoneGap: Dp = 16.dp
    val previewDaySize: TextUnit = 20.sp
    val previewDayLine: TextUnit = 22.sp
    val radioDot: Dp = 18.dp
    val radioDotInner: Dp = 10.dp
    /** Radio rows keep a 44dp touch target on the phone and 36dp with a mouse. */
    val radioRowPhone: Dp = 44.dp
    val radioRowDesktop: Dp = 36.dp
}

/** Fixed measurements of the search screens (m8 phone / d7 desktop modal). */
object MdSearchDimens {
    val dateBlockWidth: Dp = 48.dp
    val daySize: TextUnit = 24.sp
    val dayLine: TextUnit = 26.sp
    val phoneTitleSize: TextUnit = 15.sp
    val phoneTitleLine: TextUnit = 22.sp
    val phoneRowPadV: Dp = 10.dp
    val desktopRowPadV: Dp = 10.dp
    val desktopPadH: Dp = 20.dp
    val rowMinHeight: Dp = 48.dp
    val rowGap: Dp = 12.dp
    val desktopFieldMinHeight: Dp = 52.dp
    val desktopFieldTextSize: TextUnit = 18.sp
    /** The phone filter row: 48dp outside, so the selected segment inside the border is 44dp. */
    val phoneSegmentHeight: Dp = 48.dp
    val desktopSegmentHeight: Dp = 32.dp
    /** The space kept on each side of the modal when the window is narrow, and under it. */
    val modalSideMargin: Dp = 24.dp
    val modalBottomMargin: Dp = 24.dp
    /** The most the empty and no-results states of the desktop modal grow. */
    val desktopEmptyMaxHeight: Dp = 240.dp
    val activeBar: Dp = 3.dp
    val highlightUnderline: Dp = 2.dp
    val hintGap: Dp = 20.dp
}
