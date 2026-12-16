package com.adamfoerster.mdcalendar.shell

import com.adamfoerster.mdcalendar.feature.calendar.ViewMode
import com.adamfoerster.mdcalendar.core.presentation.FormFactor
import com.adamfoerster.mdcalendar.core.presentation.formFactorFor
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ShellNavigationTest {
    @Test
    fun picks_form_factor_from_window_size() {
        assertEquals(FormFactor.PHONE, formFactorFor(390, 844))
        assertEquals(FormFactor.PHONE, formFactorFor(844, 390))
        assertEquals(FormFactor.PHONE, formFactorFor(839, 1000))
        assertEquals(FormFactor.DESKTOP, formFactorFor(840, 480))
        assertEquals(FormFactor.DESKTOP, formFactorFor(1100, 800))
        assertEquals(FormFactor.DESKTOP, formFactorFor(1280, 800))
    }

    @Test
    fun highlights_the_current_view_tab() {
        assertEquals(ShellTab.MONTH, selectedTab(ShellNav(), ViewMode.MONTH))
        assertEquals(ShellTab.DAY, selectedTab(ShellNav(), ViewMode.DAY))
    }

    @Test
    fun highlights_search_when_search_is_open() {
        assertEquals(ShellTab.SEARCH, selectedTab(ShellNav(searchOpen = true), ViewMode.WEEK))
    }

    @Test
    fun tabs_map_to_view_modes() {
        assertEquals(ViewMode.WEEK, ShellTab.WEEK.viewMode)
        assertNull(ShellTab.SEARCH.viewMode)
    }

    @Test
    fun new_event_button_hides_on_search_only() {
        assertTrue(ShellTab.MONTH.showsNewEventButton)
        assertTrue(ShellTab.WEEK.showsNewEventButton)
        assertTrue(ShellTab.DAY.showsNewEventButton)
        assertFalse(ShellTab.SEARCH.showsNewEventButton)
    }
}
