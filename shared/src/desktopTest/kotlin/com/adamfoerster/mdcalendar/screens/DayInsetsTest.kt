package com.adamfoerster.mdcalendar.screens

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.adamfoerster.mdcalendar.core.designsystem.MdCalendarTheme
import com.adamfoerster.mdcalendar.core.designsystem.MdDayDimens
import com.adamfoerster.mdcalendar.core.designsystem.MdTheme
import com.adamfoerster.mdcalendar.core.i18n.Lang
import com.adamfoerster.mdcalendar.core.i18n.LocalStrings
import com.adamfoerster.mdcalendar.core.i18n.stringsFor
import com.adamfoerster.mdcalendar.core.presentation.FormFactor
import com.adamfoerster.mdcalendar.feature.calendar.CalendarAction
import com.adamfoerster.mdcalendar.feature.calendar.CalendarScreen
import com.adamfoerster.mdcalendar.feature.calendar.CalendarState
import com.adamfoerster.mdcalendar.feature.calendar.PhoneEventScreen
import com.adamfoerster.mdcalendar.feature.calendar.ViewMode
import com.adamfoerster.mdcalendar.core.presentation.eventFooterBottomPadding
import com.adamfoerster.mdcalendar.core.presentation.eventSnackbarBottom
import com.adamfoerster.mdcalendar.shell.AppShell
import com.adamfoerster.mdcalendar.shell.ShellNav
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import org.jetbrains.skia.Bitmap
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import com.adamfoerster.mdcalendar.core.domain.CalendarEvent
import com.adamfoerster.mdcalendar.core.domain.EventCategory

/**
 * System-bar insets on the phone (review r1): the Event footer clears the navigation bar, and every phone top bar starts below
 * the status bar. Insets are injected through the `insets` / `systemInsets` parameters, so no device is needed.
 */
class DayInsetsTest {
    private val primary = Triple(29, 66, 49)
    private val error = Triple(160, 45, 34)
    private val workSoft = Triple(0xE2, 0xE8, 0xDE)
    private var textArgb = 0
    private var accentTextArgb = 0
    private var surfaceArgb = 0
    private var mutedArgb = 0
    private var borderArgb = 0

    @Composable
    private fun capture() {
        val c = MdTheme.colors
        textArgb = c.text.toArgb(); accentTextArgb = c.accentText.toArgb(); surfaceArgb = c.surface.toArgb()
        mutedArgb = c.textMuted.toArgb(); borderArgb = c.border.toArgb()
    }

    private fun Int.rgb() = Triple((this shr 16) and 0xFF, (this shr 8) and 0xFF, this and 0xFF)

    private fun Bitmap.near(x: Int, y: Int, c: Triple<Int, Int, Int>, tol: Int = 2): Boolean {
        val p = getColor(x, y)
        return abs(((p shr 16) and 0xFF) - c.first) <= tol && abs(((p shr 8) and 0xFF) - c.second) <= tol && abs((p and 0xFF) - c.third) <= tol
    }

    /** The first row (from the top) with ink of any of [colors] in x < [xTo]; -1 when none. */
    private fun Bitmap.firstInkRow(colors: List<Int>, xTo: Int = width): Int {
        for (y in 0 until height) for (x in 0 until minOf(xTo, width)) if (colors.any { near(x, y, it.rgb(), 25) }) return y
        return -1
    }

    // ---- (1) Event footer clears the navigation bar ----

    @Test
    fun footer_bottom_padding_is_the_larger_of_16dp_and_the_navigation_inset() {
        assertEquals(16.dp, eventFooterBottomPadding(0.dp))
        assertEquals(16.dp, eventFooterBottomPadding(10.dp))
        assertEquals(34.dp, eventFooterBottomPadding(34.dp))
    }

    @Test
    fun snackbar_on_the_event_page_rises_by_the_same_amount_as_the_footer() {
        assertEquals(MdDayDimens.eventSnackbarBottom, eventSnackbarBottom(0.dp))
        assertEquals(MdDayDimens.eventSnackbarBottom, eventSnackbarBottom(10.dp))
        assertEquals(MdDayDimens.eventSnackbarBottom + 18.dp, eventSnackbarBottom(34.dp))
    }

    private fun event(name: String, lang: Lang, insets: WindowInsets, heightDp: Int = 844) =
        renderPng(name, 390, heightDp, lang = lang) {
            capture()
            PhoneEventScreen(ScreenFixtures.eventState(), onAction = {}, insets = insets)
        }

    @Test
    fun event_footer_buttons_end_above_the_navigation_bar_and_stay_48dp() {
        for (lang in listOf(Lang.EN, Lang.PT, Lang.ES)) {
            val name = "inset-event-bottom-${lang.name.lowercase()}"
            val img = event(name, lang, WindowInsets(bottom = 34.dp))
            val limit = (844 - 34) * 2
            val x = img.width - 40
            var run = 0; var best = 0; var last = -1
            for (y in 0 until img.height) {
                if (img.near(x, y, primary)) { run++; best = maxOf(best, run); last = y } else run = 0
            }
            assertTrue(best >= 96, "$name: Edit is $best px tall, expected >= 96")
            assertTrue(last in 0 until limit, "$name: Edit's bottom edge at $last px is not above the inset line at $limit px")
            val errYs = (0 until img.height).filter { y -> (0 until img.width).any { img.near(it, y, error, 25) } }
            assertTrue(errYs.max() - errYs.min() + 1 >= 96, "$name: Delete is still >= 48dp tall")
            assertTrue(errYs.max() < limit, "$name: Delete's bottom edge ${errYs.max()} px is not above the inset line at $limit px")
        }
    }

    // ---- (2) every phone top bar starts below the status bar ----

    @Test
    fun event_top_bar_text_starts_below_the_status_bar_and_the_band_reaches_the_edge() {
        for (lang in listOf(Lang.EN, Lang.PT, Lang.ES)) {
            val name = "inset-event-top-${lang.name.lowercase()}"
            val img = event(name, lang, WindowInsets(top = 24.dp))
            val first = img.firstInkRow(listOf(textArgb), xTo = img.width)
            assertTrue(first >= 24 * 2, "$name: first ink row $first px is under the 24dp status bar (48px)")
            assertTrue(img.near(2, 2, surfaceArgb.rgb()), "$name: the surface band still reaches the top edge")
        }
    }

    private fun phoneShell(name: String, lang: Lang, state: CalendarState, insets: WindowInsets) =
        renderPng(name, 390, 844, lang = lang) {
            capture()
            val host = remember { SnackbarHostState() }
            AppShell(
                formFactor = FormFactor.PHONE, nav = ShellNav(searchOpen = false), viewMode = state.viewMode,
                folderLabel = null, snackbarHostState = host,
                onSelectTab = {}, onNewEvent = {}, onImport = {}, onOpenSettings = {}, onCloseSearch = {},
                toolbarLeading = {},
                calendarContent = { CalendarScreen(state, onAction = {}, onImport = {}, onOpenSettings = {}) },
                searchContent = {},
                systemInsets = insets,
            )
        }

    @Test
    fun month_week_and_day_headers_start_below_the_status_bar() {
        for (mode in listOf(ViewMode.MONTH, ViewMode.WEEK, ViewMode.DAY)) for (lang in listOf(Lang.EN, Lang.PT, Lang.ES)) {
            val name = "inset-shell-${mode.name.lowercase()}-${lang.name.lowercase()}"
            val state = ScreenFixtures.dayState(events = emptyList()).copy(viewMode = mode)
            val img = phoneShell(name, lang, state, WindowInsets(top = 24.dp))
            val first = img.firstInkRow(listOf(textArgb, accentTextArgb), xTo = 300)
            assertTrue(first >= 24 * 2, "$name: first title ink row $first px is under the 24dp status bar (48px)")
            val without = phoneShell("$name-noinset", lang, state, WindowInsets(0.dp, 0.dp, 0.dp, 0.dp))
            val base = without.firstInkRow(listOf(textArgb, accentTextArgb), xTo = 300)
            assertTrue(first - base >= 40, "$name: the header moved down by the inset (24dp = 48px): $base -> $first")
        }
    }

    // ---- (5) Day: prev/next re-opens the grid at the day's start hour; all-day chips are touch-sized ----

    private fun scene(state: () -> CalendarState, onAction: (CalendarAction) -> Unit = {}) = ImageComposeScene(
        width = 780, height = 1688, density = Density(2f),
    ) {
        CompositionLocalProvider(LocalStrings provides stringsFor(Lang.EN)) {
            MdCalendarTheme { CalendarScreen(state(), onAction = onAction, onImport = {}, onOpenSettings = {}) }
        }
    }

    private fun ImageComposeScene.frames(): Bitmap {
        var image = render(0)
        for (i in 1..6) image = render(i * 100_000_000L)
        return Bitmap.makeFromImage(image)
    }

    @Test
    fun moving_to_another_day_reopens_the_timeline_at_that_days_start_hour() {
        fun timed(id: String, d: Int, h: Int, m: Int, cat: EventCategory?) =
            CalendarEvent(id, "E$id", LocalDateTime(2026, 12, d, h, m), LocalDateTime(2026, 12, d, h + 1, m), category = cat)
        // Dec 15 opens at 06:00 (event 06:30), Dec 16 at 07:00 (event 09:00, STUDY blue bar).
        val events = listOf(timed("1", 15, 6, 30, EventCategory.WORK), timed("2", 16, 9, 0, EventCategory.STUDY))
        var state by mutableStateOf(ScreenFixtures.dayState(day = LocalDate(2026, 12, 15), events = events))
        val moved = scene({ state })
        moved.frames()
        state = ScreenFixtures.dayState(day = LocalDate(2026, 12, 16), events = events)
        val afterMove = moved.frames()
        moved.close()
        val fresh = scene({ ScreenFixtures.dayState(day = LocalDate(2026, 12, 16), events = events) })
        val direct = fresh.frames()
        fresh.close()
        val blue = Triple(0x2B, 0x4A, 0x74)
        fun blockTop(img: Bitmap) = (0 until img.height).first { y -> (0 until img.width).any { img.near(it, y, blue) } }
        assertEquals(blockTop(direct), blockTop(afterMove), "the 09:00 block sits where a fresh open of that day puts it (grid re-keyed on the date)")
    }

    @OptIn(ExperimentalComposeUiApi::class)
    @Test
    fun an_all_day_chip_can_be_tapped_within_44dp_of_height() {
        val allDay = CalendarEvent(
            "ad", "Prazo", LocalDateTime(2026, 12, 15, 0, 0), LocalDateTime(2026, 12, 16, 0, 0), allDay = true,
            category = EventCategory.WORK,
        )
        val actions = mutableListOf<CalendarAction>()
        val s = scene({ ScreenFixtures.dayState(events = listOf(allDay)) }, { actions += it })
        val img = s.frames()
        var x0 = Int.MAX_VALUE; var x1 = -1; var y0 = Int.MAX_VALUE; var y1 = -1
        for (y in 0 until 400) for (x in 0 until img.width) if (img.near(x, y, workSoft)) {
            x0 = minOf(x0, x); x1 = maxOf(x1, x); y0 = minOf(y0, y); y1 = maxOf(y1, y)
        }
        assertTrue(x1 > 0, "the all-day chip is drawn")
        // The chip is 28dp tall to the eye; a 44dp target reaches 8dp (16px) past it. Tap 12px under its bottom edge.
        val point = Offset((x0 + x1) / 2f, y1 + 12f)
        s.sendPointerEvent(PointerEventType.Press, point)
        s.sendPointerEvent(PointerEventType.Release, point)
        s.frames()
        s.close()
        assertTrue(actions.any { it is CalendarAction.OpenEvent && it.event.id == "ad" }, "a tap just below the chip opens it: $actions")
    }
}
