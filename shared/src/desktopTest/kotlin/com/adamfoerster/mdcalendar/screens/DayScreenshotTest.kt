package com.adamfoerster.mdcalendar.screens

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.rememberTextMeasurer
import com.adamfoerster.mdcalendar.core.designsystem.MdTheme
import com.adamfoerster.mdcalendar.core.i18n.Lang
import com.adamfoerster.mdcalendar.core.i18n.stringsFor
import com.adamfoerster.mdcalendar.core.presentation.FormFactor
import com.adamfoerster.mdcalendar.feature.calendar.CalendarBody
import com.adamfoerster.mdcalendar.feature.calendar.CalendarScreen
import com.adamfoerster.mdcalendar.feature.calendar.CalendarSidebar
import com.adamfoerster.mdcalendar.feature.calendar.CalendarState
import com.adamfoerster.mdcalendar.feature.calendar.CalendarToolbarNav
import com.adamfoerster.mdcalendar.feature.calendar.PhoneEventScreen
import com.adamfoerster.mdcalendar.feature.calendar.ViewMode
import com.adamfoerster.mdcalendar.shell.AppShell
import com.adamfoerster.mdcalendar.shell.ShellNav
import kotlinx.datetime.LocalDate
import org.jetbrains.skia.Bitmap
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Day (m4 / d4) and Event (m5 / d4 panel) screens.
 *
 * "Not clipped" is measured against the same element laid out with no width pressure: each element is drawn once at its real
 * width and once on a very wide canvas, and its own ink (its colour, its own region) must be the same. A wrapped label has the
 * same ink as a one-line label; a clipped or ellipsized one has less.
 */
class DayScreenshotTest {
    private data class Palette(
        val text: Int, val textMuted: Int, val accentText: Int, val border: Int, val borderStrong: Int,
        val onPrimary: Int,
    )

    private var palette = Palette(0, 0, 0, 0, 0, 0)

    @Composable
    private fun capture() {
        val c = MdTheme.colors
        palette = Palette(
            c.text.toArgb(), c.textMuted.toArgb(), c.accentText.toArgb(), c.border.toArgb(), c.borderStrong.toArgb(),
            c.onPrimary.toArgb(),
        )
    }

    private val primary = Triple(29, 66, 49)
    private val error = Triple(160, 45, 34)
    private val accent = Triple(0x97, 0x7A, 0x43)
    private val study = Triple(0x2B, 0x4A, 0x74)
    private val personal = Triple(0x6A, 0x21, 0x31)
    private val workSoft = Triple(0xE2, 0xE8, 0xDE)
    private val familyOnSoft = Triple(0x7A, 0x4F, 0x0E)
    private val surfaceElevated = Triple(252, 250, 245)

    private fun Int.rgb() = Triple((this shr 16) and 0xFF, (this shr 8) and 0xFF, this and 0xFF)

    private fun Bitmap.near(x: Int, y: Int, c: Triple<Int, Int, Int>, tol: Int = 2): Boolean {
        val p = getColor(x, y)
        return abs(((p shr 16) and 0xFF) - c.first) <= tol && abs(((p shr 8) and 0xFF) - c.second) <= tol && abs((p and 0xFF) - c.third) <= tol
    }

    private fun Bitmap.count(c: Triple<Int, Int, Int>, x0: Int = 0, x1: Int = width, y0: Int = 0, y1: Int = height, tol: Int = 2): Int {
        var n = 0
        for (y in y0 until minOf(y1, height)) for (x in x0 until minOf(x1, width)) if (near(x, y, c, tol)) n++
        return n
    }

    private fun Bitmap.count(argb: Int, x0: Int, x1: Int, y0: Int, y1: Int) = count(argb.rgb(), x0, x1, y0, y1, tol = 25)

    /** Same ink within a small tolerance: nothing was cut. */
    private fun assertSameInk(what: String, narrow: Int, wide: Int) {
        assertTrue(wide > 0, "$what: the reference drawing has ink")
        val slack = maxOf((wide * 0.06).toInt(), 30)
        assertTrue(abs(narrow - wide) <= slack, "$what: $narrow px of ink vs $wide px unconstrained (clipped, ellipsized or missing)")
    }

    // ---- phone Day header (AC11) ----

    private fun phoneDay(name: String, widthDp: Int, lang: Lang, state: CalendarState, heightDp: Int = 844) =
        renderPng(name, widthDp, heightDp, lang = lang) {
            capture()
            CalendarScreen(state, onAction = {}, onImport = {}, onOpenSettings = {})
        }

    @Test
    fun phone_day_header_eyebrow_and_title_wrap_instead_of_clipping() {
        val sep30 = LocalDate(2026, 9, 30)
        val state = ScreenFixtures.dayState(day = sep30, todayDate = sep30, events = emptyList())
        for (lang in listOf(Lang.EN, Lang.PT, Lang.ES)) {
            val wide = phoneDay("day-header-wide-${lang.name.lowercase()}", 1000, lang, state)
            val wideP = palette
            val wideEyebrow = wide.count(wideP.accentText, 0, 1200, 0, 400)
            val wideTitle = wide.count(wideP.text, 0, 1200, 0, 400)
            for (widthDp in listOf(360, 390)) {
                val name = "day-header-$widthDp-${lang.name.lowercase()}"
                val img = phoneDay(name, widthDp, lang, state)
                // The title column ends where the four 44dp buttons begin: 12dp end padding + 4 x 44dp.
                val titleRight = widthDp * 2 - (12 + 4 * 44) * 2
                assertSameInk("$name eyebrow", img.count(palette.accentText, 0, titleRight, 0, 400), wideEyebrow)
                assertSameInk("$name title", img.count(palette.text, 0, titleRight, 0, 400), wideTitle)
            }
        }
    }

    // ---- phone Day page (AC12, AC13) ----

    @Test
    fun phone_day_shows_the_all_day_strip_every_category_and_the_now_line_only_today() {
        for ((lang, tag) in listOf(Lang.PT to "pt", Lang.EN to "en", Lang.ES to "es")) {
            val img = phoneDay("day-phone-$tag", 390, lang, ScreenFixtures.dayState())
            val noStrip = phoneDay("day-phone-nostrip-$tag", 390, lang, ScreenFixtures.dayState(events = ScreenFixtures.dayEvents.filter { !it.allDay }))
            // The strip is the band right under the header (before the 09:00 block starts, about y = 450px).
            assertTrue(img.count(workSoft, y1 = 300) > 200, "$tag: the all-day chip (WORK soft) is in the top band")
            assertEquals(0, noStrip.count(workSoft, y1 = 300), "$tag: no all-day events, no strip")
            for ((name, c) in listOf("family" to accent, "study" to study, "personal" to personal)) {
                assertTrue(img.count(c) > 0, "$tag: category colour $name is drawn")
            }
            assertTrue(img.count(error) > 100, "$tag: now-line on today")

            val other = phoneDay("day-phone-$tag-dec16", 390, lang, ScreenFixtures.dayState(day = LocalDate(2026, 12, 16), events = ScreenFixtures.dayEvents))
            assertEquals(0, other.count(error), "$tag: no now-line on another day")
            assertEquals(0, other.count(study), "$tag: another day has no blocks")
            assertEquals(0, other.count(workSoft), "$tag: another day has no all-day chip")
        }
    }

    @Test
    fun phone_day_empty_day_has_no_blocks_but_shows_the_hour_grid() {
        val img = phoneDay("day-phone-empty", 390, Lang.EN, ScreenFixtures.dayState(day = LocalDate(2026, 12, 16), events = emptyList()))
        for (c in listOf(accent, study, personal, workSoft)) assertEquals(0, img.count(c), "no category colour on an empty day")
        val grid = img.count(palette.border.rgb(), 112, img.width, 250, img.height, tol = 2)
        assertTrue(grid > 500, "hour hairlines are drawn on an empty day: $grid")
    }

    @Test
    fun phone_day_first_hour_label_is_whole_when_the_timeline_opens() {
        val timedOnly = ScreenFixtures.dayEvents.filter { !it.allDay }
        val img = phoneDay("day-phone-first-label", 390, Lang.PT, ScreenFixtures.dayState(events = timedOnly))
        var headerBottom = (60 until 400).firstOrNull { img.near(3, it, palette.border.rgb()) }
        assertTrue(headerBottom != null, "header hairline found")
        headerBottom = headerBottom!!
        val runs = mutedRuns(img, 112, headerBottom + 1)
        assertTrue(runs.size >= 3, "several hour labels found: ${runs.map { it.toList() }}")
        val first = runs[0]; val second = runs[1]
        assertEquals(second[1] - second[0], first[1] - first[0], "07:00 ink is as tall as 08:00 (not cut)")
        assertEquals(104, second[0] - first[0], "07:00 sits one hour (52dp = 104px) above 08:00")
    }

    private fun mutedRuns(img: Bitmap, gutterPx: Int, yFrom: Int): List<IntArray> {
        val muted = palette.textMuted.rgb()
        val runs = mutableListOf<IntArray>()
        for (y in yFrom until img.height) {
            if (!(0 until gutterPx).any { img.near(it, y, muted) }) continue
            val last = runs.lastOrNull()
            if (last != null && y - last[1] <= 4) last[1] = y else runs += intArrayOf(y, y)
        }
        return runs
    }

    // ---- phone Event screen (AC15, AC19) ----

    private fun phoneEvent(name: String, widthDp: Int, lang: Lang, state: CalendarState = ScreenFixtures.eventState()) =
        renderPng(name, widthDp, 2400, lang = lang) {
            capture()
            PhoneEventScreen(state, onAction = {})
        }

    @Test
    fun phone_event_long_title_wraps_and_the_footer_buttons_are_whole_and_48dp() {
        for (lang in listOf(Lang.EN, Lang.PT, Lang.ES)) {
            val wide = phoneEvent("event-wide-${lang.name.lowercase()}", 800, lang)
            val p = palette
            val refs = mapOf(
                "text" to wide.count(p.text, 0, wide.width, 0, wide.height),
                "textMuted" to wide.count(p.textMuted, 0, wide.width, 0, wide.height),
                "editLabel" to editLabelInk(wide),
                "error" to wide.count(error, tol = 25),
                "chipLabel" to wide.count(familyOnSoft, tol = 25),
            )
            for (widthDp in listOf(360, 390)) {
                val name = "event-$widthDp-${lang.name.lowercase()}"
                val img = phoneEvent(name, widthDp, lang)
                val now = mapOf(
                    "text" to img.count(palette.text, 0, img.width, 0, img.height),
                    "textMuted" to img.count(palette.textMuted, 0, img.width, 0, img.height),
                    "editLabel" to editLabelInk(img),
                    "error" to img.count(error, tol = 25),
                    "chipLabel" to img.count(familyOnSoft, tol = 25),
                )
                for ((k, ref) in refs) assertSameInk("$name $k", now.getValue(k), ref)

                // Footer: Delete (error outline) and Edit (primary fill) are each >= 48dp = 96px tall.
                val errYs = (0 until img.height).filter { y -> (0 until img.width).any { x -> img.near(x, y, error, 25) } }
                val deleteBox = errYs.maxOrNull()!! - errYs.minOrNull()!! + 1
                assertTrue(deleteBox >= 96, "$name: Delete button is $deleteBox px tall, expected >= 96")
                val x = img.width - 40
                var run = 0; var best = 0
                for (y in 0 until img.height) { if (img.near(x, y, primary)) { run++; best = maxOf(best, run) } else run = 0 }
                assertTrue(best >= 96, "$name: Edit fill is $best px tall, expected >= 96")
            }
        }
    }

    /** onPrimary ink inside the Edit button's own bounds (the bounding box of the primary fill). */
    private fun editLabelInk(img: Bitmap): Int {
        var x0 = Int.MAX_VALUE; var x1 = -1; var y0 = Int.MAX_VALUE; var y1 = -1
        for (y in 0 until img.height) for (x in 0 until img.width) if (img.near(x, y, primary)) {
            x0 = minOf(x0, x); x1 = maxOf(x1, x); y0 = minOf(y0, y); y1 = maxOf(y1, y)
        }
        assertTrue(x1 >= 0, "Edit button fill found")
        return img.count(palette.onPrimary, x0, x1 + 1, y0, y1 + 1)
    }

    @Test
    fun phone_event_hides_the_location_and_description_rows_when_blank() {
        val full = phoneEvent("event-full", 390, Lang.EN)
        val bare = phoneEvent("event-bare", 390, Lang.EN, ScreenFixtures.eventState(ScreenFixtures.longEvent.copy(location = null, description = "  ")))
        val fullInk = full.count(palette.text, 0, full.width, 0, full.height)
        val bareInk = bare.count(palette.text, 0, bare.width, 0, bare.height)
        assertTrue(bareInk > 0 && bareInk < fullInk - 300, "location and description ink is gone: $bareInk vs $fullInk")
    }

    // ---- desktop (AC20 - AC22) ----

    private fun desktopShell(name: String, widthDp: Int, lang: Lang, state: CalendarState) =
        renderPng(name, widthDp, 800, lang = lang) {
            capture()
            val host = remember { SnackbarHostState() }
            AppShell(
                formFactor = FormFactor.DESKTOP, nav = ShellNav(searchOpen = false), viewMode = ViewMode.DAY,
                folderLabel = state.folderLabel, snackbarHostState = host,
                onSelectTab = {}, onNewEvent = {}, onImport = {}, onOpenSettings = {}, onCloseSearch = {},
                toolbarLeading = { CalendarToolbarNav(state, onAction = {}) },
                sidebarContent = { CalendarSidebar(state, onAction = {}) },
                calendarContent = { CalendarBody(state, onAction = {}) },
                searchContent = {},
            )
        }

    @Test
    fun desktop_day_toolbar_shows_every_element_whole_in_three_languages() {
        val sep30 = LocalDate(2026, 9, 30)
        val state = ScreenFixtures.dayState(day = sep30, todayDate = sep30, events = emptyList())
        for (lang in listOf(Lang.EN, Lang.PT, Lang.ES)) {
            val wide = desktopShell("day-desktop-toolbar-wide-${lang.name.lowercase()}", 2000, lang, state)
            val wp = palette
            val img = desktopShell("day-desktop-toolbar-${lang.name.lowercase()}", 1280, lang, state)
            val name = "toolbar-${lang.name.lowercase()}"
            // The toolbar band: right of the 264dp sidebar, above 72dp. Title (text), eyebrow (accentText), controls (textMuted, outlines).
            val x0 = 264 * 2
            val y1 = 72 * 2
            assertSameInk("$name eyebrow", img.count(palette.accentText, x0, img.width, 0, y1), wide.count(wp.accentText, x0, wide.width, 0, y1))
            assertSameInk("$name text", img.count(palette.text, x0, img.width, 0, y1), wide.count(wp.text, x0, wide.width, 0, y1))
            assertSameInk("$name outlines", img.count(palette.borderStrong, x0, img.width, 0, y1), wide.count(wp.borderStrong, x0, wide.width, 0, y1))
            assertSameInk("$name muted", img.count(palette.textMuted, x0, img.width, 0, y1), wide.count(wp.textMuted, x0, wide.width, 0, y1))
        }
    }

    private fun desktopBody(name: String, state: CalendarState, lang: Lang = Lang.PT) =
        renderPng(name, 1280, 900, lang = lang) { capture(); CalendarBody(state, onAction = {}) }

    @Test
    fun desktop_day_with_an_open_event_shows_the_392dp_panel_with_accent_edge_ring_and_footer() {
        val closed = desktopBody("day-desktop-closed", ScreenFixtures.dayState())
        val open = desktopBody("day-desktop-open", ScreenFixtures.dayState(openEventId = "e"))
        val panelX = (1280 - 392) * 2
        val h = open.height

        val edge = (0 until h).count { open.near(panelX + 1, it, accent) }
        assertTrue(edge >= h * 8 / 10, "the 2dp accent start border runs down the panel at x=$panelX: $edge of $h rows")
        assertTrue((0 until h).count { open.near(2000, it, surfaceElevated) } >= h * 6 / 10, "panel background is surfaceElevated")

        val ringOpen = open.count(primary, 112, panelX - 4, 0, h)
        val ringClosed = closed.count(primary, 112, panelX - 4, 0, h)
        assertTrue(ringOpen - ringClosed > 500, "the open event's block has a 2dp primary ring: +${ringOpen - ringClosed}px")

        assertTrue(open.count(primary, panelX, open.width, 0, h) > 10_000, "the panel footer Edit button is a primary fill")
    }

    @Test
    fun desktop_day_without_an_open_event_has_no_panel_and_the_timeline_reaches_the_right_edge() {
        val closed = desktopBody("day-desktop-closed-edge", ScreenFixtures.dayState())
        val h = closed.height
        assertTrue((0 until h).count { closed.near(2000, it, surfaceElevated) } < 20, "no surfaceElevated panel band")
        assertTrue((0 until h).count { closed.near(1777, it, accent) } < 100, "no accent start border")
        val rightEdge = (0 until h).count { closed.near(closed.width - 6, it, palette.border.rgb()) }
        assertTrue(rightEdge >= 8, "hour hairlines run to the right edge: $rightEdge rows")
    }

    @Test
    fun desktop_day_all_day_gutter_label_is_not_cut_in_any_language() {
        for (lang in listOf(Lang.PT, Lang.EN, Lang.ES)) {
            val name = "day-desktop-allday-label-${lang.name.lowercase()}"
            val text = stringsFor(lang).calendar.allDayShort
            var measured = 0; var head = 0; var tail = 0
            val img = renderPng(name, 1280, 900, lang = lang) {
                capture()
                val tm = rememberTextMeasurer()
                measured = tm.measure(text, MdTheme.type.caption).size.width
                head = tm.measure(text.substringBeforeLast(' '), MdTheme.type.caption).size.width
                tail = tm.measure(text.substringAfterLast(' '), MdTheme.type.caption).size.width
                CalendarBody(ScreenFixtures.dayState(), onAction = {})
            }
            val runs = mutedRuns(img, 112, 0)
            val width = { r: IntArray ->
                var lo = Int.MAX_VALUE; var hi = -1
                for (y in r[0]..r[1]) for (x in 0 until 112) if (img.near(x, y, palette.textMuted.rgb())) { lo = minOf(lo, x); hi = maxOf(hi, x) }
                hi - lo + 1
            }
            assertTrue(measured > 0 && runs.isNotEmpty(), "$name: measured and found")
            if (measured <= 96) {
                assertTrue(width(runs[0]) >= measured - 6, "$name: label ink ${width(runs[0])}px < ${measured}px (cut)")
            } else {
                assertTrue(runs[1][0] - runs[0][1] <= 30, "$name: second line of the label exists")
                assertTrue(width(runs[0]) >= head - 6, "$name: first line ${width(runs[0])}px < ${head}px")
                assertTrue(width(runs[1]) >= tail - 6, "$name: second line ${width(runs[1])}px < ${tail}px")
            }
        }
    }

    @Test
    fun desktop_day_first_hour_label_is_whole_when_the_grid_opens() {
        val img = desktopBody("day-desktop-first-label", ScreenFixtures.dayState())
        // Gutter runs: [all-day label, 07:00, 08:00, ...]; the grid is 44dp (88px) per hour.
        val runs = mutedRuns(img, 112, 0)
        assertTrue(runs.size >= 4, "all-day label and several hour labels found: ${runs.size}")
        assertEquals(runs[2][1] - runs[2][0], runs[1][1] - runs[1][0], "07:00 ink is as tall as 08:00")
        assertEquals(88, runs[2][0] - runs[1][0], "07:00 sits one hour (88px) above 08:00")
    }
}
