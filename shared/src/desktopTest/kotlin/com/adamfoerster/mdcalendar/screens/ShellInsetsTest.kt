package com.adamfoerster.mdcalendar.screens

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.adamfoerster.mdcalendar.core.designsystem.MdCalendarTheme
import com.adamfoerster.mdcalendar.core.designsystem.MdTheme
import com.adamfoerster.mdcalendar.core.designsystem.components.tabBarBottomPadding
import com.adamfoerster.mdcalendar.core.i18n.Lang
import com.adamfoerster.mdcalendar.core.i18n.LocalStrings
import com.adamfoerster.mdcalendar.core.i18n.stringsFor
import com.adamfoerster.mdcalendar.core.presentation.FormFactor
import com.adamfoerster.mdcalendar.feature.calendar.CalendarScreen
import com.adamfoerster.mdcalendar.feature.calendar.ViewMode
import com.adamfoerster.mdcalendar.shell.AppShell
import com.adamfoerster.mdcalendar.shell.ShellNav
import com.adamfoerster.mdcalendar.shell.ShellTab
import org.jetbrains.skia.Bitmap
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Phone shell vs the navigation-bar inset (fix 1.4.1): the FAB sits exactly 16dp above the tab bar for any inset, and a 48dp
 * (3-button) inset leaves the Search tab tappable. Density 2: px = dp x 2; the phone is 390x844dp.
 */
class ShellInsetsTest {
    private val primary = Triple(29, 66, 49)
    private var borderArgb = 0

    @Composable
    private fun capture() { borderArgb = MdTheme.colors.border.toArgb() }

    private fun Int.rgb() = Triple((this shr 16) and 0xFF, (this shr 8) and 0xFF, this and 0xFF)

    private fun Bitmap.near(x: Int, y: Int, c: Triple<Int, Int, Int>, tol: Int = 2): Boolean {
        val p = getColor(x, y)
        return abs(((p shr 16) and 0xFF) - c.first) <= tol && abs(((p shr 8) and 0xFF) - c.second) <= tol && abs((p and 0xFF) - c.third) <= tol
    }

    @Composable
    private fun Shell(
        insets: WindowInsets,
        onSelectTab: (ShellTab) -> Unit = {},
        onNewEvent: () -> Unit = {},
    ) {
        val state = ScreenFixtures.state(ViewMode.MONTH)
        val host = remember { SnackbarHostState() }
        AppShell(
            formFactor = FormFactor.PHONE, nav = ShellNav(searchOpen = false), viewMode = ViewMode.MONTH,
            folderLabel = null, snackbarHostState = host,
            onSelectTab = onSelectTab, onNewEvent = onNewEvent, onImport = {}, onOpenSettings = {}, onCloseSearch = {},
            toolbarLeading = {},
            calendarContent = { CalendarScreen(state, onAction = {}, onImport = {}, onOpenSettings = {}) },
            searchContent = {},
            navigationInsets = insets,
        )
    }

    // ---- AC5: one pure function ----

    @Test
    fun tab_bar_bottom_padding_is_the_larger_of_12dp_and_the_navigation_inset() {
        assertEquals(12.dp, tabBarBottomPadding(0.dp))
        assertEquals(12.dp, tabBarBottomPadding(10.dp))
        assertEquals(24.dp, tabBarBottomPadding(24.dp))
        assertEquals(48.dp, tabBarBottomPadding(48.dp))
    }

    // ---- AC2: FAB bottom edge = tab bar top - 16dp ----

    private fun check(lang: Lang, insetDp: Int, expectedFabBottomPx: Int, expectedTabTopPx: Int) {
        val name = "inset-fab-$insetDp-${lang.name.lowercase()}"
        val img = renderPng(name, 390, 844, lang = lang) { capture(); Shell(WindowInsets(bottom = insetDp.dp)) }
        // FAB: lowest primary pixel in the right-hand, lower part of the screen (the tab labels are not primary-filled blocks
        // at this x/y band above the tab bar; the FAB is the only large fill).
        var fabBottom = -1
        for (y in 1200 until img.height) for (x in 600 until img.width) if (img.near(x, y, primary)) fabBottom = maxOf(fabBottom, y)
        assertTrue(fabBottom >= 0, "$name: the FAB is drawn")
        // Tab bar top: scan up from the bottom at several columns (x = 300/500/700px); a column that holds selected-tab ink may
        // miss the hairline, so require two columns to agree on the row.
        val tops = listOf(300, 500, 700).map { x ->
            (img.height - 1 downTo 0).firstOrNull { y -> img.near(x, y, borderArgb.rgb(), 4) } ?: -1
        }
        val tabTop = tops.firstOrNull { t -> t >= 0 && tops.count { abs(it - t) <= 1 } >= 2 } ?: -1
        assertTrue(tabTop >= 0, "$name: the tab bar hairline is found")
        assertTrue(abs(tabTop - expectedTabTopPx) <= 2, "$name: tab bar top at $tabTop px, expected $expectedTabTopPx px")
        assertTrue(fabBottom + 1 < tabTop, "$name: FAB bottom ${fabBottom + 1} px must be above the tab bar top $tabTop px")
        assertTrue(
            abs(fabBottom + 1 - expectedFabBottomPx) <= 2,
            "$name: FAB bottom edge at ${fabBottom + 1} px, expected $expectedFabBottomPx px (16dp above the tab bar)",
        )
    }

    @Test
    fun fab_is_16dp_above_the_tab_bar_for_every_navigation_inset_in_every_language() {
        for (lang in listOf(Lang.EN, Lang.PT, Lang.ES)) {
            // tab bar height = 56 + max(12, inset) = 68 / 80 / 104dp; top = 844 - height; FAB bottom = top - 16.
            check(lang, 0, expectedFabBottomPx = 1520, expectedTabTopPx = 1552)
            check(lang, 24, expectedFabBottomPx = 1496, expectedTabTopPx = 1528)
            check(lang, 48, expectedFabBottomPx = 1448, expectedTabTopPx = 1480)
        }
    }

    // ---- AC3: taps (ImageComposeScene.sendPointerEvent works, as in DayInsetsTest) ----

    @OptIn(ExperimentalComposeUiApi::class)
    private fun tap(insets: WindowInsets, at: Offset): Pair<List<ShellTab>, Int> {
        val tabs = mutableListOf<ShellTab>()
        var newEvents = 0
        val s = ImageComposeScene(width = 780, height = 1688, density = Density(2f)) {
            CompositionLocalProvider(LocalStrings provides stringsFor(Lang.EN)) {
                MdCalendarTheme { Shell(insets, onSelectTab = { tabs += it }, onNewEvent = { newEvents++ }) }
            }
        }
        s.render(0)
        s.render(100_000_000L)
        s.sendPointerEvent(PointerEventType.Press, at)
        s.sendPointerEvent(PointerEventType.Release, at)
        s.render(200_000_000L)
        s.render(300_000_000L)
        s.close()
        return tabs to newEvents
    }

    @Test
    fun tapping_the_search_tab_centre_with_a_48dp_inset_selects_search_and_not_new_event() {
        // x = 390 - 48.75 = 341.25dp -> 682px; y = 1500px = 750dp: inside the Search tab (starts 740dp) and under the old fixed-84dp FAB (704..760dp).
        val (tabs, newEvents) = tap(WindowInsets(bottom = 48.dp), Offset(682f, 1500f))
        assertEquals(listOf(ShellTab.SEARCH), tabs, "Search selected")
        assertEquals(0, newEvents, "New event must not fire")
    }

    @Test
    fun tapping_the_fab_centre_with_a_48dp_inset_fires_new_event_once() {
        // x = 390 - 16 - 28 = 346dp -> 692px; y = 724 - 28 = 696dp -> 1392px.
        val (tabs, newEvents) = tap(WindowInsets(bottom = 48.dp), Offset(692f, 1392f))
        assertEquals(1, newEvents, "New event fires once")
        assertTrue(tabs.isEmpty(), "no tab selected: $tabs")
    }
}
