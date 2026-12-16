package com.adamfoerster.mdcalendar.screens

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.adamfoerster.mdcalendar.core.i18n.Lang
import com.adamfoerster.mdcalendar.feature.calendar.CalendarBody
import com.adamfoerster.mdcalendar.feature.calendar.CalendarScreen
import com.adamfoerster.mdcalendar.feature.calendar.CalendarToolbarNav
import com.adamfoerster.mdcalendar.feature.calendar.ViewMode
import com.adamfoerster.mdcalendar.shell.AppShell
import com.adamfoerster.mdcalendar.core.presentation.FormFactor
import com.adamfoerster.mdcalendar.shell.SearchPlaceholder
import com.adamfoerster.mdcalendar.shell.ShellNav
import org.jetbrains.skia.Bitmap
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ShellScreenshotTest {
    @Composable
    private fun Shell(form: FormFactor, mode: ViewMode, search: Boolean) {
        val state = ScreenFixtures.state(mode)
        val host = remember { SnackbarHostState() }
        AppShell(
            formFactor = form,
            nav = ShellNav(searchOpen = search),
            viewMode = mode,
            folderLabel = state.folderLabel,
            snackbarHostState = host,
            onSelectTab = {}, onNewEvent = {}, onImport = {}, onOpenSettings = {}, onCloseSearch = {},
            toolbarLeading = { CalendarToolbarNav(state, onAction = {}) },
            calendarContent = {
                if (form == FormFactor.PHONE) {
                    CalendarScreen(state, onAction = {}, onImport = {}, onOpenSettings = {})
                } else {
                    CalendarBody(state, onAction = {})
                }
            },
            searchContent = { SearchPlaceholder(form) },
        )
    }

    private fun phone(name: String, mode: ViewMode, search: Boolean = false, lang: Lang = Lang.PT) =
        renderPng(name, 390, 844, lang = lang) { Shell(FormFactor.PHONE, mode, search) }

    private fun desktop(name: String, mode: ViewMode, search: Boolean = false) =
        renderPng(name, 1280, 800) { Shell(FormFactor.DESKTOP, mode, search) }

    private fun Bitmap.assertPixel(x: Int, y: Int, r: Int, g: Int, b: Int, what: String) {
        val p = getColor(x, y)
        val got = Triple((p shr 16) and 0xFF, (p shr 8) and 0xFF, p and 0xFF)
        assertTrue(
            abs(got.first - r) <= 2 && abs(got.second - g) <= 2 && abs(got.third - b) <= 2,
            "$what at ($x,$y): expected ($r,$g,$b) got $got",
        )
    }

    private fun Bitmap.assertSize(w: Int, h: Int) {
        assertEquals(w, width); assertEquals(h, height)
    }

    // Images are rendered at density 2: coordinates below are PIXELS (dp x 2).
    private fun Bitmap.isColor(x: Int, y: Int, r: Int, g: Int, b: Int): Boolean {
        val p = getColor(x, y)
        return abs(((p shr 16) and 0xFF) - r) <= 2 && abs(((p shr 8) and 0xFF) - g) <= 2 && abs((p and 0xFF) - b) <= 2
    }

    // Surface #F7F2E8 = (247, 242, 232); primary #1D4231 = (29, 66, 49).
    @Test
    fun phone_month_has_tab_bar_padding_and_fab() {
        val img = phone("shell-month-phone", ViewMode.MONTH)
        img.assertSize(780, 1688)
        img.assertPixel(390, 1680, 247, 242, 232, "tab bar bottom padding")
        img.assertPixel(650, 1430, 29, 66, 49, "FAB")
        img.assertPixel(390, 1000, 239, 232, 218, "month body background (control)")
    }

    @Test
    fun phone_week_and_day_render_with_shell() {
        phone("shell-week-phone", ViewMode.WEEK).assertSize(780, 1688)
        phone("shell-day-phone", ViewMode.DAY).assertSize(780, 1688)
    }

    @Test
    fun phone_search_has_no_fab() {
        val img = phone("shell-search-phone", ViewMode.MONTH, search = true)
        img.assertSize(780, 1688)
        val month = phone("shell-month-phone", ViewMode.MONTH)
        assertTrue(month.isColor(650, 1430, 29, 66, 49), "control: FAB is present on the month tab")
        assertTrue(!img.isColor(650, 1430, 29, 66, 49), "FAB must not show on the search tab")
        img.assertPixel(390, 1680, 247, 242, 232, "tab bar still shown on search")
    }

    @Test
    fun phone_month_in_english_and_spanish() {
        phone("shell-month-phone-en", ViewMode.MONTH, lang = Lang.EN).assertSize(780, 1688)
        phone("shell-month-phone-es", ViewMode.MONTH, lang = Lang.ES).assertSize(780, 1688)
    }

    @Test
    fun desktop_views_have_sidebar_and_toolbar() {
        for ((name, mode) in listOf("month" to ViewMode.MONTH, "week" to ViewMode.WEEK, "day" to ViewMode.DAY)) {
            val img = desktop("shell-$name-desktop", mode)
            img.assertSize(2560, 1600)
            img.assertPixel(100, 1000, 247, 242, 232, "$name sidebar")
            // WEEK is a time grid (hour lines, blocks, now-line): no point is guaranteed to be plain background.
            // Its layout is pinned in WeekScreenshotTest instead.
            if (mode != ViewMode.WEEK) img.assertPixel(1600, 1500, 239, 232, 218, "$name content background")
            img.assertPixel(2000, 10, 247, 242, 232, "$name toolbar")
        }
    }

    @Test
    fun desktop_search_modal_dims_everything_with_the_scrim() {
        val img = desktop("shell-search-desktop", ViewMode.MONTH, search = true)
        img.assertSize(2560, 1600)
        // surface * (1 - .52) + scrim(14,20,28) * .52, per channel.
        img.assertPixel(100, 1000, 126, 127, 126, "scrim over sidebar")
    }

    @Test
    fun editor_shows_the_category_chips() {
        val e = com.adamfoerster.mdcalendar.core.domain.CalendarEvent(
            id = "ev-1", title = "Dentista",
            start = kotlinx.datetime.LocalDateTime(2026, 12, 15, 9, 0), end = kotlinx.datetime.LocalDateTime(2026, 12, 15, 10, 0),
            category = com.adamfoerster.mdcalendar.core.domain.EventCategory.FAMILY,
        )
        fun Bitmap.count(r: Int, g: Int, b: Int): Int {
            var n = 0
            for (y in 0 until height) for (x in 0 until width) if (isColor(x, y, r, g, b)) n++
            return n
        }
        for (name in listOf("editor-category-phone" to (390 to 844), "editor-category-desktop" to (1280 to 800))) {
            val img = renderPng(name.first, name.second.first, name.second.second) {
                com.adamfoerster.mdcalendar.feature.calendar.EventEditorDialog(e, isNew = false, onDismiss = {}, onSave = {})
            }
            assertEquals(name.second.first * 2, img.width)
            assertTrue(img.count(226, 232, 222) > 300, "${name.first}: selected chip uses the design 'selected' fill")
            for ((r, g, b) in listOf(Triple(0x1D, 0x42, 0x31), Triple(0x97, 0x7A, 0x43), Triple(0x2B, 0x4A, 0x74), Triple(0x6A, 0x21, 0x31))) {
                assertTrue(img.count(r, g, b) > 10, "${name.first}: category dot ($r,$g,$b) is drawn")
            }
        }
    }
}
