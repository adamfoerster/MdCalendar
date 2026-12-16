package com.adamfoerster.mdcalendar.screens

import com.adamfoerster.mdcalendar.core.domain.CalendarEvent
import com.adamfoerster.mdcalendar.core.domain.EventCategory
import com.adamfoerster.mdcalendar.core.i18n.Lang
import com.adamfoerster.mdcalendar.feature.calendar.CalendarBody
import com.adamfoerster.mdcalendar.feature.calendar.CalendarScreen
import com.adamfoerster.mdcalendar.feature.calendar.CalendarSidebar
import com.adamfoerster.mdcalendar.feature.calendar.CalendarToolbarNav
import com.adamfoerster.mdcalendar.feature.calendar.ViewMode
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import org.jetbrains.skia.Bitmap
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class MonthScreenshotTest {
    private fun Bitmap.count(r: Int, g: Int, b: Int, yFrom: Int = 0, yTo: Int = height): Int {
        var n = 0
        for (y in yFrom until yTo) for (x in 0 until width) {
            val p = getColor(x, y)
            if (abs(((p shr 16) and 0xFF) - r) <= 2 && abs(((p shr 8) and 0xFF) - g) <= 2 && abs((p and 0xFF) - b) <= 2) n++
        }
        return n
    }

    private fun phone(name: String, lang: Lang) =
        renderPng(name, 390, 844, lang = lang) {
            CalendarScreen(ScreenFixtures.state(ViewMode.MONTH), onAction = {}, onImport = {}, onOpenSettings = {})
        }

    private fun desktop(name: String, events: List<CalendarEvent> = ScreenFixtures.events) =
        renderPng(name, 1280, 800) { CalendarBody(ScreenFixtures.state(ViewMode.MONTH, events), onAction = {}) }

    @Test
    fun phone_month_highlights_today_and_the_selected_day_in_three_languages() {
        for ((name, lang) in listOf("month-phone" to Lang.PT, "month-phone-en" to Lang.EN, "month-phone-es" to Lang.ES)) {
            val img = phone(name, lang)
            assertEquals(780, img.width)
            // primary (29,66,49): the today circle (28dp circle, ~2400 px) sits in the top half.
            assertTrue(img.count(29, 66, 49, 0, img.height / 2) > 200, "$name: today circle in primary")
            // selected (226,232,222): the selected cell background (today is also the selected day).
            assertTrue(img.count(226, 232, 222) > 200, "$name: selected day background")
        }
    }

    private fun ev(id: String, title: String, d: Int, cat: EventCategory?) =
        CalendarEvent(id, title, LocalDateTime(2026, 12, d, 10, 0), LocalDateTime(2026, 12, d, 11, 0), category = cat)

    @Test
    fun desktop_month_draws_pills_in_every_category_colour_and_neutral_ink() {
        // Each day has <= 3 events, so every event is a pill. WORK is on 12-03, not the selected day (12-15).
        val events = listOf(
            ev("w", "W", 3, EventCategory.WORK), ev("f", "F", 4, EventCategory.FAMILY),
            ev("s", "S", 5, EventCategory.STUDY), ev("p", "P", 6, EventCategory.PERSONAL),
            ev("n", "N", 8, null),
        )
        val img = desktop("month-desktop-pills", events)
        // soft fills of the pills (WORK soft equals `selected`, so WORK is checked away from the selected day).
        for ((r, g, b) in listOf(Triple(0xE2, 0xE8, 0xDE), Triple(0xF3, 0xE6, 0xC9), Triple(0xE0, 0xE6, 0xEF), Triple(0xF0, 0xE1, 0xE1))) {
            val withEv = img.count(r, g, b)
            val without = desktop("month-desktop-pills-none", emptyList()).count(r, g, b)
            assertTrue(withEv - without > 200, "pill soft fill ($r,$g,$b) is drawn")
        }
        for ((r, g, b) in listOf(Triple(0x97, 0x7A, 0x43), Triple(0x2B, 0x4A, 0x74), Triple(0x6A, 0x21, 0x31))) {
            assertTrue(img.count(r, g, b) > 20, "category bar ($r,$g,$b) is drawn")
        }
        val without = desktop("month-desktop-no-neutral", events.filter { it.id != "n" })
        assertTrue(img.count(95, 87, 75) > without.count(95, 87, 75), "neutral pill bar uses textMuted")
    }

    @Test
    fun desktop_sidebar_shows_mini_calendar_and_category_counts() {
        fun side(name: String, events: List<CalendarEvent>) = renderPng(name, 280, 800) {
            androidx.compose.foundation.layout.Column {
                CalendarSidebar(ScreenFixtures.state(ViewMode.MONTH, events), onAction = {})
            }
        }
        val full = side("sidebar-desktop", ScreenFixtures.events)
        val noNeutral = side("sidebar-desktop-no-neutral", ScreenFixtures.events.filter { it.id != "i" })
        val none = side("sidebar-desktop-empty", emptyList())
        // selected day is a primary fill in the mini calendar
        assertTrue(full.count(29, 66, 49) > 100, "mini calendar selected day (primary)")
        // category squares, 10dp at density 2 = 400 px each
        for ((r, g, b) in listOf(Triple(0x97, 0x7A, 0x43), Triple(0x2B, 0x4A, 0x74), Triple(0x6A, 0x21, 0x31))) {
            assertTrue(full.count(r, g, b) >= 300, "category square ($r,$g,$b)")
        }
        // events add accent dots in the mini calendar, so the full sidebar differs from the empty one
        assertTrue(full.count(0x97, 0x7A, 0x43) > none.count(0x97, 0x7A, 0x43), "event marks / rows exist")
        // the "No category" row (square in textMuted) appears only when an uncategorised event exists
        assertTrue(full.count(95, 87, 75, 400, 1600) > noNeutral.count(95, 87, 75, 400, 1600), "No category row shown when needed")
    }

    @Test
    fun phone_title_with_a_long_month_name_does_not_clip() {
        val cases = listOf(
            Triple(Lang.EN, 9, "September"), Triple(Lang.ES, 9, "Septiembre"),
            Triple(Lang.PT, 9, "Setembro"), Triple(Lang.PT, 2, "Fevereiro"),
        )
        for (widthDp in listOf(390, 360)) for ((lang, month, word) in cases) {
            val name = "month-phone-title-$widthDp-${lang.name.lowercase()}-$month"
            var measured = 0
            val day = LocalDate(2026, month, 15)
            val img = renderPng(name, widthDp, 844, lang = lang) {
                val tm = androidx.compose.ui.text.rememberTextMeasurer()
                measured = tm.measure(word, com.adamfoerster.mdcalendar.core.designsystem.MdTheme.type.h2).size.width
                CalendarScreen(ScreenFixtures.state(ViewMode.MONTH).copy(cursor = day, selectedDay = day), onAction = {}, onImport = {}, onOpenSettings = {})
            }
            // The title's own ink: the first cluster of ink columns in the top bar, ending at the first gap of >= 12px
            // (the buttons are separated from the title by more than that; letters of one word are not).
            val cols = (0 until 500).map { x -> (0 until 120).any { y -> !img.isBg(x, y) } }
            val start = cols.indexOfFirst { it }
            var end = start
            var gap = 0
            for (x in start until cols.size) {
                if (cols[x]) { end = x; gap = 0 } else if (++gap >= 12) break
            }
            assertTrue(measured > 0 && start >= 0, "$name: measured/ink found")
            assertTrue(end - start + 1 >= measured - 6, "$name: title ink ${end - start + 1}px < full word '$word' ${measured}px (clipped or ellipsized)")
        }
    }

    @Test
    fun desktop_shell_shows_sidebar_and_board_together() {
        val state = ScreenFixtures.state(ViewMode.MONTH)
        val img = renderPng("month-shell-desktop", 1280, 800) {
            val host = androidx.compose.runtime.remember { androidx.compose.material3.SnackbarHostState() }
            com.adamfoerster.mdcalendar.shell.AppShell(
                formFactor = com.adamfoerster.mdcalendar.core.presentation.FormFactor.DESKTOP,
                nav = com.adamfoerster.mdcalendar.shell.ShellNav(searchOpen = false),
                viewMode = ViewMode.MONTH, folderLabel = state.folderLabel, snackbarHostState = host,
                onSelectTab = {}, onNewEvent = {}, onImport = {}, onOpenSettings = {}, onCloseSearch = {},
                toolbarLeading = { CalendarToolbarNav(state, onAction = {}) },
                sidebarContent = { CalendarSidebar(state, onAction = {}) },
                calendarContent = { CalendarBody(state, onAction = {}) },
                searchContent = {},
            )
        }
        assertEquals(2560, img.width)
        // sidebar (left 0-560px): mini calendar selected day in primary, category squares
        fun Bitmap.countIn(x0: Int, x1: Int, r: Int, g: Int, b: Int): Int {
            var n = 0
            for (y in 0 until height) for (x in x0 until x1) {
                val p = getColor(x, y)
                if (abs(((p shr 16) and 0xFF) - r) <= 2 && abs(((p shr 8) and 0xFF) - g) <= 2 && abs((p and 0xFF) - b) <= 2) n++
            }
            return n
        }
        assertTrue(img.countIn(0, 560, 29, 66, 49) > 100, "sidebar mini calendar selected day")
        assertTrue(img.countIn(0, 560, 0x97, 0x7A, 0x43) >= 300, "sidebar category square")
        // board (right of the sidebar): pills
        assertTrue(img.countIn(600, 2560, 0xF3, 0xE6, 0xC9) > 100, "board pills")
    }

    private fun Bitmap.isBg(x: Int, y: Int): Boolean {
        val p = getColor(x, y)
        return abs(((p shr 16) and 0xFF) - 247) <= 3 && abs(((p shr 8) and 0xFF) - 242) <= 3 && abs((p and 0xFF) - 232) <= 3
    }

    @Test
    fun all_day_event_does_not_spill_into_the_next_day_on_the_board() {
        fun ev(allDay: Boolean) = CalendarEvent(
            "x", "X",
            LocalDateTime(2026, 12, 15, if (allDay) 0 else 9, 0),
            if (allDay) LocalDateTime(2026, 12, 16, 0, 0) else LocalDateTime(2026, 12, 15, 10, 0),
            allDay = allDay, category = EventCategory.FAMILY,
        )
        val allDay = desktop("month-desktop-allday", listOf(ev(true)))
        val timed = desktop("month-desktop-timed", listOf(ev(false)))
        val one = timed.count(0xF3, 0xE6, 0xC9)
        assertTrue(one > 100, "control: one pill is drawn")
        // A spilled copy on 12-16 would double the soft fill; allow only the timed pill's time-text difference.
        assertTrue(abs(allDay.count(0xF3, 0xE6, 0xC9) - one) < one / 4, "all-day pill appears once, not on 12-16 too")
    }

    @Test
    fun five_events_on_one_day_show_two_pills_and_more() {
        fun e(i: Int) = CalendarEvent("m$i", "M$i", LocalDateTime(2026, 12, 15, 8 + i, 0), LocalDateTime(2026, 12, 15, 9 + i, 0), category = EventCategory.FAMILY)
        val five = desktop("month-desktop-more", (1..5).map(::e))
        val two = desktop("month-desktop-two", (1..2).map(::e))
        val f = 0xF3
        assertEquals(two.count(f, 0xE6, 0xC9) / 50, five.count(f, 0xE6, 0xC9) / 50, "five events draw the same two pills as two events (+3 more is text)")
    }
}
