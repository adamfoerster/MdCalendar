package com.adamfoerster.mdcalendar.shell

import com.adamfoerster.mdcalendar.feature.SearchFixtures
import com.adamfoerster.mdcalendar.feature.calendar.CalendarAction
import com.adamfoerster.mdcalendar.feature.calendar.ViewMode
import com.adamfoerster.mdcalendar.core.presentation.FormFactor
import com.adamfoerster.mdcalendar.core.presentation.formFactorFor
import kotlinx.datetime.LocalDate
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

    // ---- search routing (AC15) ----

    @Test
    fun a_phone_result_opens_the_event_page_over_search_and_leaves_the_shell_alone() {
        val route = routeSearchResult(FormFactor.PHONE, SearchFixtures.c)
        assertNull(route.app, "Search stays open below the event page, so Back returns to it")
        assertEquals(CalendarAction.OpenEvent(SearchFixtures.c), route.calendar)
        assertNull((route.calendar as CalendarAction.OpenEvent).day, "the calendar's day is not moved")
    }

    @Test
    fun a_desktop_result_closes_the_modal_and_opens_the_day_view_of_its_date() {
        val route = routeSearchResult(FormFactor.DESKTOP, SearchFixtures.c)
        assertEquals(AppAction.CloseSearch, route.app)
        assertEquals(CalendarAction.OpenEvent(SearchFixtures.c, LocalDate(2026, 12, 18)), route.calendar)
    }

    // ---- the "/" shortcut (AC16) ----

    @Test
    fun a_plain_slash_is_the_search_shortcut_and_so_is_altgr_slash() {
        assertTrue(isSearchShortcut('/', ctrl = false, alt = false, meta = false))
        assertTrue(isSearchShortcut('/', ctrl = true, alt = true, meta = false), "AltGr reports Ctrl+Alt (ABNT2)")
    }

    @Test
    fun other_keys_and_modified_slashes_are_not_the_search_shortcut() {
        assertFalse(isSearchShortcut('/', ctrl = true, alt = false, meta = false))
        assertFalse(isSearchShortcut('/', ctrl = false, alt = true, meta = false))
        assertFalse(isSearchShortcut('/', ctrl = false, alt = false, meta = true))
        assertFalse(isSearchShortcut('?', ctrl = false, alt = false, meta = false))
        assertFalse(isSearchShortcut(null, ctrl = false, alt = false, meta = false))
    }

    @Test
    fun the_shortcut_is_accepted_only_when_nothing_else_has_the_keyboard() {
        assertTrue(acceptsSearchShortcut(ShellNav(), editorOpen = false, importOpen = false, deleteAsked = false))
        assertFalse(acceptsSearchShortcut(ShellNav(searchOpen = true), editorOpen = false, importOpen = false, deleteAsked = false))
        assertFalse(acceptsSearchShortcut(ShellNav(overlay = ShellOverlay.Settings), editorOpen = false, importOpen = false, deleteAsked = false))
        assertFalse(acceptsSearchShortcut(ShellNav(), editorOpen = true, importOpen = false, deleteAsked = false))
        assertFalse(acceptsSearchShortcut(ShellNav(), editorOpen = false, importOpen = true, deleteAsked = false))
        assertFalse(acceptsSearchShortcut(ShellNav(), editorOpen = false, importOpen = false, deleteAsked = true))
    }

    @Test
    fun the_search_shortcut_is_off_while_the_edit_scope_is_asked() {
        assertFalse(acceptsSearchShortcut(ShellNav(), editorOpen = false, importOpen = false, deleteAsked = false, editAsked = true))
    }
}
