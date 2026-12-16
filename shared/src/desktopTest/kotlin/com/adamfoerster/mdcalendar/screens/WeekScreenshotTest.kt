package com.adamfoerster.mdcalendar.screens

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.toArgb
import com.adamfoerster.mdcalendar.core.designsystem.MdTheme
import com.adamfoerster.mdcalendar.core.i18n.DateFormats
import com.adamfoerster.mdcalendar.core.i18n.Lang
import com.adamfoerster.mdcalendar.core.i18n.fill
import com.adamfoerster.mdcalendar.core.i18n.stringsFor
import com.adamfoerster.mdcalendar.core.presentation.FormFactor
import com.adamfoerster.mdcalendar.feature.calendar.CalendarBody
import com.adamfoerster.mdcalendar.feature.calendar.CalendarScreen
import com.adamfoerster.mdcalendar.feature.calendar.CalendarSidebar
import com.adamfoerster.mdcalendar.feature.calendar.CalendarState
import com.adamfoerster.mdcalendar.feature.calendar.CalendarToolbarNav
import com.adamfoerster.mdcalendar.feature.calendar.ViewMode
import com.adamfoerster.mdcalendar.shell.AppShell
import com.adamfoerster.mdcalendar.shell.ShellNav
import kotlinx.datetime.LocalDate
import org.jetbrains.skia.Bitmap
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class WeekScreenshotTest {
    private fun Bitmap.count(r: Int, g: Int, b: Int, yFrom: Int = 0, yTo: Int = height): Int {
        var n = 0
        for (y in yFrom until yTo) for (x in 0 until width) {
            val p = getColor(x, y)
            if (abs(((p shr 16) and 0xFF) - r) <= 2 && abs(((p shr 8) and 0xFF) - g) <= 2 && abs((p and 0xFF) - b) <= 2) n++
        }
        return n
    }

    private fun Bitmap.isBg(x: Int, y: Int): Boolean {
        val p = getColor(x, y)
        return abs(((p shr 16) and 0xFF) - 247) <= 3 && abs(((p shr 8) and 0xFF) - 242) <= 3 && abs((p and 0xFF) - 232) <= 3
    }

    private fun phone(name: String, lang: Lang, widthDp: Int = 390, state: CalendarState = ScreenFixtures.weekState()) =
        renderPng(name, widthDp, 844, lang = lang) {
            CalendarScreen(state, onAction = {}, onImport = {}, onOpenSettings = {})
        }

    private fun desktop(name: String, state: CalendarState = ScreenFixtures.weekState()) =
        renderPng(name, 1280, 900) {
            val host = remember { SnackbarHostState() }
            AppShell(
                formFactor = FormFactor.DESKTOP, nav = ShellNav(searchOpen = false), viewMode = ViewMode.WEEK,
                folderLabel = state.folderLabel, snackbarHostState = host,
                onSelectTab = {}, onNewEvent = {}, onImport = {}, onOpenSettings = {}, onCloseSearch = {},
                toolbarLeading = { CalendarToolbarNav(state, onAction = {}) },
                sidebarContent = { CalendarSidebar(state, onAction = {}) },
                calendarContent = { CalendarBody(state, onAction = {}) },
                searchContent = {},
            )
        }

    @Test
    fun phone_week_highlights_today_and_the_selected_day_in_three_languages() {
        for ((name, lang) in listOf("week-phone" to Lang.PT, "week-phone-en" to Lang.EN, "week-phone-es" to Lang.ES)) {
            val img = phone(name, lang)
            assertEquals(780, img.width)
            assertTrue(img.count(29, 66, 49, 0, img.height / 4) > 200, "$name: today circle in primary in the day strip")
            assertTrue(img.count(226, 232, 222) > 200, "$name: selected day background")
        }
    }

    @Test
    fun desktop_week_draws_now_line_and_every_category_colour() {
        val img = desktop("week-desktop")
        assertTrue(img.count(160, 45, 34) > 100, "now-line and dot in error")
        for ((r, g, b) in listOf(Triple(0x97, 0x7A, 0x43), Triple(0x2B, 0x4A, 0x74), Triple(0x6A, 0x21, 0x31))) {
            assertTrue(img.count(r, g, b) > 0, "category colour ($r,$g,$b) is drawn")
        }
        val without = desktop("week-desktop-no-neutral", ScreenFixtures.weekState(events = ScreenFixtures.weekEvents.filter { it.id != "w15" }))
        assertTrue(img.count(95, 87, 75) > without.count(95, 87, 75), "uncategorised overlap block uses a textMuted bar")
    }

    @Test
    fun desktop_week_without_today_has_no_now_line() {
        val img = desktop("week-desktop-next", ScreenFixtures.weekState(cursor = LocalDate(2026, 12, 22)))
        assertEquals(0, img.count(160, 45, 34), "no error-coloured pixel when today is outside the week")
    }

    @Test
    fun desktop_week_without_a_clock_reading_has_no_now_line() {
        val img = desktop("week-desktop-no-now", ScreenFixtures.weekState().copy(now = null))
        assertEquals(0, img.count(160, 45, 34), "no error-coloured pixel when now is null")
    }

    @Test
    fun overlapping_blocks_share_the_column_instead_of_covering_each_other() {
        // The neutral block (15:30-16:30) is only visible if it sits beside the WORK block on 12-17.
        val both = desktop("week-desktop-overlap")
        val workOnly = desktop("week-desktop-overlap-work", ScreenFixtures.weekState(events = ScreenFixtures.weekEvents.filter { it.id != "w15" }))
        val neutralOnly = desktop("week-desktop-overlap-neutral", ScreenFixtures.weekState(events = ScreenFixtures.weekEvents.filter { it.id != "w14" }))
        val workSoft = Triple(0xE2, 0xE8, 0xDE)
        val dWork = both.count(workSoft.first, workSoft.second, workSoft.third) - neutralOnly.count(workSoft.first, workSoft.second, workSoft.third)
        val aloneWork = workOnly.count(workSoft.first, workSoft.second, workSoft.third) - neutralOnly.count(workSoft.first, workSoft.second, workSoft.third)
        // Sharing the column halves the WORK block's width, so it paints clearly less soft fill than when it is alone.
        assertTrue(aloneWork > 0 && dWork in 1 until (aloneWork * 3 / 4), "work block is narrowed by the overlap: alone=$aloneWork shared=$dWork")
    }

    @Test
    fun phone_week_title_does_not_clip_with_long_labels() {
        // Week Nov 29 - Dec 5 (week 49) crosses a month; Dec 27 - Jan 2 is week 53.
        data class Case(val lang: Lang, val day: LocalDate, val from: LocalDate, val to: LocalDate, val n: Int)
        val cases = listOf(
            Case(Lang.EN, LocalDate(2026, 12, 1), LocalDate(2026, 11, 29), LocalDate(2026, 12, 5), 49),
            Case(Lang.ES, LocalDate(2026, 12, 1), LocalDate(2026, 11, 29), LocalDate(2026, 12, 5), 49),
            Case(Lang.PT, LocalDate(2026, 12, 30), LocalDate(2026, 12, 27), LocalDate(2027, 1, 2), 53),
        )
        for (widthDp in listOf(390, 360)) for (c in cases) {
            val name = "week-phone-title-$widthDp-${c.lang.name.lowercase()}-${c.n}"
            val s = stringsFor(c.lang)
            var measured = 0
            val state = ScreenFixtures.weekState(cursor = c.day)
            val img = renderPng(name, widthDp, 844, lang = c.lang) {
                val tm = androidx.compose.ui.text.rememberTextMeasurer()
                val eyebrow = DateFormats.weekRange(s.common, c.from, c.to, false).uppercase()
                val title = s.calendar.weekNumber.fill("n" to c.n)
                measured = maxOf(
                    tm.measure(eyebrow, MdTheme.type.h6).size.width,
                    tm.measure(title, MdTheme.type.h2).size.width,
                )
                CalendarScreen(state, onAction = {}, onImport = {}, onOpenSettings = {})
            }
            // The title block's own ink: the first cluster of ink columns in the top bar, ended by the first gap >= 12px.
            val cols = (0 until 500).map { x -> (0 until 160).any { y -> !img.isBg(x, y) } }
            val start = cols.indexOfFirst { it }
            var end = start
            var gap = 0
            for (x in start until cols.size) {
                if (cols[x]) { end = x; gap = 0 } else if (++gap >= 12) break
            }
            assertTrue(measured > 0 && start >= 0, "$name: measured/ink found")
            assertTrue(end - start + 1 >= measured - 6, "$name: title ink ${end - start + 1}px < measured ${measured}px (clipped or ellipsized)")
        }
    }

    private fun body(name: String, lang: Lang, state: CalendarState = ScreenFixtures.weekState(events = emptyList())) =
        renderPng(name, 1280, 900, lang = lang) { CalendarBody(state, onAction = {}) }

    /** Row runs (y from, y to inclusive) with textMuted ink in the gutter (x < 112px), split by gaps > 4px. */
    private fun Bitmap.gutterRuns(): List<IntArray> {
        val runs = mutableListOf<IntArray>()
        for (y in 0 until height) {
            val ink = (0 until 112).any { x ->
                val p = getColor(x, y)
                abs(((p shr 16) and 0xFF) - 95) <= 2 && abs(((p shr 8) and 0xFF) - 87) <= 2 && abs((p and 0xFF) - 75) <= 2
            }
            if (!ink) continue
            val last = runs.lastOrNull()
            if (last != null && y - last[1] <= 4) last[1] = y else runs += intArrayOf(y, y)
        }
        return runs
    }

    private fun Bitmap.mutedXRange(yFrom: Int, yTo: Int, x0: Int, x1: Int): IntArray? {
        var lo = Int.MAX_VALUE; var hi = -1
        for (y in yFrom..yTo) for (x in x0 until x1) {
            val p = getColor(x, y)
            if (abs(((p shr 16) and 0xFF) - 95) <= 2 && abs(((p shr 8) and 0xFF) - 87) <= 2 && abs((p and 0xFF) - 75) <= 2) { lo = minOf(lo, x); hi = maxOf(hi, x) }
        }
        return if (hi < 0) null else intArrayOf(lo, hi)
    }

    @Test
    fun desktop_all_day_gutter_label_is_not_cut_in_any_language() {
        for (lang in listOf(Lang.PT, Lang.EN, Lang.ES)) {
            val name = "week-desktop-allday-label-${lang.name.lowercase()}"
            var measured = 0
            var head = 0
            var tail = 0
            val text = stringsFor(lang).calendar.allDayShort
            val img = renderPng(name, 1280, 900, lang = lang) {
                val tm = androidx.compose.ui.text.rememberTextMeasurer()
                measured = tm.measure(text, MdTheme.type.caption).size.width
                head = tm.measure(text.substringBeforeLast(' '), MdTheme.type.caption).size.width
                tail = tm.measure(text.substringAfterLast(' '), MdTheme.type.caption).size.width
                CalendarBody(ScreenFixtures.weekState(events = emptyList()), onAction = {})
            }
            // The first muted ink in the gutter is the all-day label (the header gutter is empty, hour labels come after).
            val runs = img.gutterRuns()
            val width = { r: IntArray -> img.mutedXRange(r[0], r[1], 0, 112)!!.let { it[1] - it[0] + 1 } }
            assertTrue(measured > 0, "$name: measured")
            if (measured <= 96) {
                // fits the 48dp text area (56dp gutter - 8dp end padding): one line, nothing cut
                assertTrue(width(runs[0]) >= measured - 6, "$name: label ink ${width(runs[0])}px < full text ${measured}px (cut)")
            } else {
                // too wide for one line: it may wrap on the space, but every word must be shown (two lines)
                assertTrue(runs[1][0] - runs[0][1] <= 30, "$name: second line of the label exists")
                assertTrue(width(runs[0]) >= head - 6, "$name: first line ${width(runs[0])}px < '${text.substringBeforeLast(' ')}' ${head}px")
                assertTrue(width(runs[1]) >= tail - 6, "$name: second line ${width(runs[1])}px < '${text.substringAfterLast(' ')}' ${tail}px")
            }
        }
    }

    @Test
    fun desktop_header_puts_weekday_and_day_number_on_one_row() {
        val img = body("week-desktop-header", Lang.PT)
        // Today (12-15) is column 2: x from (56 + 2 * 1224/7) dp = 811px to 1161px. Its circle is the primary fill.
        var top = Int.MAX_VALUE; var bottom = -1; var left = Int.MAX_VALUE
        for (y in 0 until 200) for (x in 811 until 1161) {
            val p = img.getColor(x, y)
            if (abs(((p shr 16) and 0xFF) - 29) <= 2 && abs(((p shr 8) and 0xFF) - 66) <= 2 && abs((p and 0xFF) - 49) <= 2) {
                top = minOf(top, y); bottom = maxOf(bottom, y); left = minOf(left, x)
            }
        }
        assertTrue(bottom > 0, "today circle found")
        // d3: padding 10 + 26 circle + 8 = 44dp = 88px; the circle ends by ~72px. Stacked would push it past 90px.
        assertTrue(bottom <= 80, "header is a single row: circle bottom at ${bottom}px")
        // The weekday label is muted ink in this column, left of the circle and vertically inside the circle's band.
        var wTop = Int.MAX_VALUE; var wBottom = -1; var wRight = -1
        for (y in 0..bottom + 40) for (x in 811 until left) {
            val p = img.getColor(x, y)
            if (abs(((p shr 16) and 0xFF) - 95) <= 2 && abs(((p shr 8) and 0xFF) - 87) <= 2 && abs((p and 0xFF) - 75) <= 2) {
                wTop = minOf(wTop, y); wBottom = maxOf(wBottom, y); wRight = maxOf(wRight, x)
            }
        }
        assertTrue(wBottom > 0, "weekday label found left of the circle")
        val center = (wTop + wBottom) / 2
        assertTrue(center in top..bottom, "weekday centre $center is inside the circle band $top..$bottom")
    }

    @Test
    fun first_hour_label_is_fully_visible_when_the_grid_opens() {
        val img = body("week-desktop-first-label", Lang.PT, ScreenFixtures.weekState())
        // Gutter runs: [all-day label, 07:00, 08:00, ...]. A clipped 07:00 is shorter than 08:00 and not one hour (88px) above it.
        val runs = img.gutterRuns()
        assertTrue(runs.size >= 4, "all-day label and several hour labels found: ${runs.size}")
        val first = runs[1]; val second = runs[2]
        assertEquals(second[1] - second[0], first[1] - first[0], "07:00 ink is as tall as 08:00 (not cut at the top)")
        assertEquals(88, second[0] - first[0], "07:00 sits exactly one hour (88px) above 08:00")
    }

    @Test
    fun phone_week_agenda_all_day_label_shows_every_word() {
        val allDay = com.adamfoerster.mdcalendar.core.domain.CalendarEvent(
            "ad1", "Feriado", kotlinx.datetime.LocalDateTime(2026, 12, 15, 0, 0), kotlinx.datetime.LocalDateTime(2026, 12, 16, 0, 0),
            allDay = true, category = com.adamfoerster.mdcalendar.core.domain.EventCategory.FAMILY,
        )
        val state = ScreenFixtures.weekState(events = listOf(allDay))
        for (widthDp in listOf(390, 360)) for (lang in listOf(Lang.PT, Lang.EN, Lang.ES)) {
            val name = "week-phone-allday-$widthDp-${lang.name.lowercase()}"
            val text = stringsFor(lang).calendar.allDayShort
            var full = 0; var head = 0; var tail = 0; var textArgb = 0
            val timeColPx = (com.adamfoerster.mdcalendar.core.designsystem.MdMonthDimens.agendaTimeWidth.value * 2).toInt()
            val img = renderPng(name, widthDp, 844, lang = lang) {
                val tm = androidx.compose.ui.text.rememberTextMeasurer()
                val st = MdTheme.type.bodySm.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Medium)
                full = tm.measure(text, st).size.width
                head = tm.measure(text.substringBeforeLast(' '), st).size.width
                tail = tm.measure(text.substringAfterLast(' '), st).size.width
                textArgb = MdTheme.colors.text.toArgb()
                CalendarScreen(state, onAction = {}, onImport = {}, onOpenSettings = {})
            }
            // The event row's own band: the FAMILY category bar (3dp) marks its left edge and height.
            // (the accent "Hoje" badge shares the colour, so take the column with the most such pixels: the 3dp bar)
            fun accent(x: Int, y: Int): Boolean {
                val p = img.getColor(x, y)
                return abs(((p shr 16) and 0xFF) - 0x97) <= 2 && abs(((p shr 8) and 0xFF) - 0x7A) <= 2 && abs((p and 0xFF) - 0x43) <= 2
            }
            val barX = (0 until img.width / 2).maxBy { x -> (img.height / 5 until img.height).count { accent(x, it) } }
            val barYs = (img.height / 5 until img.height).filter { accent(barX, it) }
            val barTop = barYs.minOrNull() ?: Int.MAX_VALUE
            val barBottom = barYs.maxOrNull() ?: -1
            assertTrue(barX > 0 && barBottom > barTop, "$name: the all-day event row is on screen")
            fun isText(x: Int, y: Int): Boolean {
                val p = img.getColor(x, y)
                return abs(((p shr 16) and 0xFF) - ((textArgb shr 16) and 0xFF)) <= 25 && abs(((p shr 8) and 0xFF) - ((textArgb shr 8) and 0xFF)) <= 25 &&
                    abs((p and 0xFF) - (textArgb and 0xFF)) <= 25
            }
            // Ink of the time column only: left of the bar, within the row band (+ a second line below the bar).
            val rows = (barTop - 4..barBottom + 8).filter { y -> (0 until barX - 8).any { x -> isText(x, y) } }
            assertTrue(rows.isNotEmpty(), "$name: label ink found")
            val runs = mutableListOf<IntArray>()
            for (y in rows) { val l = runs.lastOrNull(); if (l != null && y - l[1] <= 3) l[1] = y else runs += intArrayOf(y, y) }
            fun width(r: IntArray): Int {
                var lo = Int.MAX_VALUE; var hi = -1
                for (y in r[0]..r[1]) for (x in 0 until barX - 8) if (isText(x, y)) { lo = minOf(lo, x); hi = maxOf(hi, x) }
                return hi - lo + 1
            }
            if (full <= timeColPx) {
                assertEquals(1, runs.size, "$name: '$text' fits one line")
                assertTrue(width(runs[0]) >= full - 6, "$name: ink ${width(runs[0])}px < '$text' ${full}px (cut)")
            } else {
                assertEquals(2, runs.size, "$name: '$text' wraps on its space and shows both lines, but ink rows were ${runs.map { it.toList() }}")
                assertTrue(width(runs[0]) >= head - 6, "$name: first line ${width(runs[0])}px < '${text.substringBeforeLast(' ')}' ${head}px")
                assertTrue(width(runs[1]) >= tail - 6, "$name: second line ${width(runs[1])}px < '${text.substringAfterLast(' ')}' ${tail}px")
            }
        }
    }
}
