package com.adamfoerster.mdcalendar.core.presentation

import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals

/** AC21 (plan.md). Assumed API: `searchImeOverlap(ime: Dp, nav: Dp): Dp` = max(0, ime - (tab bar min height + its bottom padding for `nav`)). */
class PageInsetsTest {
    @Test
    fun the_keyboard_only_overlaps_what_the_tab_bar_does_not_already_cover() {
        assertEquals(0.dp, searchImeOverlap(0.dp, 48.dp), "no keyboard")
        assertEquals(196.dp, searchImeOverlap(300.dp, 48.dp))
        assertEquals(232.dp, searchImeOverlap(300.dp, 0.dp))
        assertEquals(0.dp, searchImeOverlap(50.dp, 24.dp), "a keyboard lower than the tab bar is never negative")
    }
}
