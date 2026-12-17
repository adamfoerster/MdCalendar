package com.adamfoerster.mdcalendar.screens

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.InternalComposeUiApi
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.adamfoerster.mdcalendar.core.designsystem.MdCalendarTheme
import com.adamfoerster.mdcalendar.core.designsystem.MdTheme
import com.adamfoerster.mdcalendar.core.domain.EventCategory
import com.adamfoerster.mdcalendar.core.i18n.Lang
import com.adamfoerster.mdcalendar.core.i18n.LocalStrings
import com.adamfoerster.mdcalendar.core.i18n.stringsFor
import com.adamfoerster.mdcalendar.core.presentation.FormFactor
import com.adamfoerster.mdcalendar.feature.SearchFixtures
import com.adamfoerster.mdcalendar.feature.calendar.ViewMode
import com.adamfoerster.mdcalendar.feature.search.DesktopSearchPanel
import com.adamfoerster.mdcalendar.feature.search.PhoneSearchScreen
import com.adamfoerster.mdcalendar.feature.search.SearchAction
import com.adamfoerster.mdcalendar.feature.search.SearchPhase
import com.adamfoerster.mdcalendar.feature.search.SearchState
import com.adamfoerster.mdcalendar.feature.search.parseQuery
import com.adamfoerster.mdcalendar.feature.search.searchEvents
import com.adamfoerster.mdcalendar.shell.AppShell
import com.adamfoerster.mdcalendar.shell.ShellNav
import com.adamfoerster.mdcalendar.shell.ShellTab
import org.jetbrains.skia.Bitmap
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Taps and keys on the search screens (AC17-19, 26 and the "/" shortcut of AC16), through `ImageComposeScene`.
 * Assumed API: as in [SearchScreenshotTest], plus `AppShell(..., searchShortcutEnabled: Boolean = true)` (desktop root key handler for "/").
 * The clear button is checked 21dp left, above and below its icon centre (a 44dp target); to its right the field's own edge may end it.
 */
@OptIn(ExperimentalComposeUiApi::class, InternalComposeUiApi::class)
class SearchInteractionTest {
    private val lang = Lang.EN
    private val frameNanos = 100_000_000L

    private fun state(query: String = "reunião", active: Int = 0): SearchState {
        val names = SearchFixtures.enNames
        val results = searchEvents(SearchFixtures.all, parseQuery(query), names, SearchFixtures.now)
        return SearchState(query = query, filter = null, phase = SearchPhase.Results, results = results, activeIndex = active)
    }

    private class Live(val scene: ImageComposeScene, val widths: Map<String, Int>, val palette: InkPalette) {
        private var tick = 0L
        fun frames(n: Int = 6): InkPx {
            var image = scene.render(tick)
            repeat(n) { tick += 100_000_000L; image = scene.render(tick) }
            return InkPx(Bitmap.makeFromImage(image))
        }
        fun tap(x: Float, y: Float) {
            scene.sendPointerEvent(PointerEventType.Press, Offset(x, y))
            scene.sendPointerEvent(PointerEventType.Release, Offset(x, y))
            frames(3)
        }
        fun key(key: Key, codePoint: Int = 0, ctrl: Boolean = false, alt: Boolean = false) {
            scene.sendKeyEvent(KeyEvent(key, KeyEventType.KeyDown, codePoint, isCtrlPressed = ctrl, isAltPressed = alt))
            scene.sendKeyEvent(KeyEvent(key, KeyEventType.KeyUp, codePoint, isCtrlPressed = ctrl, isAltPressed = alt))
            frames(3)
        }
        fun close() = scene.close()
    }

    private fun live(wDp: Int, hDp: Int, texts: List<String> = emptyList(), content: @Composable () -> Unit): Live {
        val widths = HashMap<String, Int>()
        var palette = InkPalette()
        val scene = ImageComposeScene(width = wDp * 2, height = hDp * 2, density = Density(2f)) {
            CompositionLocalProvider(LocalStrings provides stringsFor(lang)) {
                MdCalendarTheme {
                    val c = MdTheme.colors
                    palette = InkPalette(c.text.toArgb(), c.textMuted.toArgb(), c.accentText.toArgb(), c.accent.toArgb(), c.primary.toArgb(), c.onPrimary.toArgb())
                    val tm = rememberTextMeasurer()
                    for (t in texts) widths[t] = tm.measure(t, styleOf(SKind.TITLE)).size.width
                    content()
                }
            }
        }
        return Live(scene, widths, palette)
    }

    private val none = WindowInsets(0.dp, 0.dp, 0.dp, 0.dp)

    @Composable
    private fun PhoneSearch(state: SearchState, onAction: (SearchAction) -> Unit) {
        val host = remember { SnackbarHostState() }
        AppShell(
            formFactor = FormFactor.PHONE, nav = ShellNav(searchOpen = true), viewMode = ViewMode.DAY, folderLabel = null,
            snackbarHostState = host, onSelectTab = {}, onNewEvent = {}, onImport = {}, onOpenSettings = {}, onCloseSearch = {},
            toolbarLeading = {}, calendarContent = {},
            searchContent = { PhoneSearchScreen(state, onAction, insets = none) },
            systemInsets = none, navigationInsets = none,
        )
    }

    @Composable
    private fun DesktopSearch(
        state: SearchState, searchOpen: Boolean, shortcut: Boolean, onAction: (SearchAction) -> Unit,
        onSelectTab: (ShellTab) -> Unit, onClose: () -> Unit,
    ) {
        val host = remember { SnackbarHostState() }
        AppShell(
            formFactor = FormFactor.DESKTOP, nav = ShellNav(searchOpen = searchOpen), viewMode = ViewMode.DAY, folderLabel = null,
            snackbarHostState = host, onSelectTab = onSelectTab, onNewEvent = {}, onImport = {}, onOpenSettings = {}, onCloseSearch = onClose,
            toolbarLeading = {}, calendarContent = {},
            searchContent = { DesktopSearchPanel(state, onAction) },
            searchShortcutEnabled = shortcut,
        )
    }

    // ---- phone ----

    @Test
    fun tapping_a_phone_row_opens_that_event_once() {
        val actions = mutableListOf<SearchAction>()
        val title = SearchFixtures.b.title
        val s = live(390, 844, listOf(title)) { PhoneSearch(state(), { actions += it }) }
        try {
            val px = s.frames()
            val measured = s.widths.getValue(title)
            val line = px.lines(2 * 60, px.w, 2 * 150, px.h, { x, y -> px.near(x, y, s.palette.text.inkRgb(), 30) })
                .firstOrNull { it.width in (measured * 88 / 100)..(measured * 112 / 100) }
            assertTrue(line != null, "the row title of b is on the page")
            s.tap(line.cx.toFloat(), line.cy.toFloat())
            assertEquals(listOf<SearchAction>(SearchAction.Open("b")), actions)
        } finally {
            s.close()
        }
    }

    @Test
    fun the_clear_button_is_a_44dp_target_and_clears_once_per_tap() {
        for (dx in listOf(0f, -21f)) for (dy in listOf(0f, -21f, 21f)) {
            val actions = mutableListOf<SearchAction>()
            val s = live(390, 844) { PhoneSearch(state(), { actions += it }) }
            try {
                val px = s.frames()
                val muted = s.palette.textMuted.inkRgb()
                val icons = px.blobs(2 * 390 - 2 * 80, 2 * 390, 0, 2 * 90) { x, y -> px.near(x, y, muted, 40) }
                val x = icons.filter { it.width in 8..60 }.maxByOrNull { it.cx }
                assertTrue(x != null, "the clear icon is drawn at the right end of the field (query is not empty)")
                s.tap(x.cx + dx * 2, x.cy + dy * 2)
                assertEquals(listOf<SearchAction>(SearchAction.Clear), actions, "tap at offset ($dx, $dy) dp from the icon centre")
            } finally {
                s.close()
            }
        }
    }

    @Test
    fun the_clear_button_is_hidden_while_the_query_is_empty() {
        val s = live(390, 844) { PhoneSearch(SearchState(), {}) }
        try {
            val px = s.frames()
            val muted = s.palette.textMuted.inkRgb()
            val icons = px.blobs(2 * 390 - 2 * 80, 2 * 390, 0, 2 * 90) { x, y -> px.near(x, y, muted, 40) }
            assertTrue(icons.none { it.width in 8..60 }, "no clear icon in an empty field: ${icons.map { "${it.width}x${it.height}" }}")
        } finally {
            s.close()
        }
    }

    @Test
    fun tapping_a_calendar_segment_filters_by_it() {
        val actions = mutableListOf<SearchAction>()
        val s = live(390, 844) { PhoneSearch(state(), { actions += it }) }
        try {
            val px = s.frames()
            val primary = s.palette.primary.inkRgb()
            val all = px.blobs(0, px.w, 2 * 56, 2 * 190) { x, y -> px.near(x, y, primary, 2) }.filter { it.width >= 2 * 40 }.maxByOrNull { it.width * it.height }
            assertTrue(all != null, "the 'All' segment is selected and drawn")
            s.tap((all.x1 + 2 * 30).toFloat(), all.cy.toFloat())
            assertEquals(listOf<SearchAction>(SearchAction.SetFilter(EventCategory.WORK)), actions, "the segment after All is the first calendar with hits")
        } finally {
            s.close()
        }
    }

    // ---- desktop ----

    @Test
    fun down_down_enter_in_the_field_moves_twice_then_opens_the_active_row() {
        val actions = mutableListOf<SearchAction>()
        val s = live(1280, 800) { DesktopSearch(state(), true, false, { actions += it }, {}, {}) }
        try {
            s.frames()
            s.key(Key.DirectionDown)
            s.key(Key.DirectionDown)
            s.key(Key.DirectionUp)
            s.key(Key.Enter)
            assertEquals(
                listOf<SearchAction>(SearchAction.MoveActive(1), SearchAction.MoveActive(1), SearchAction.MoveActive(-1), SearchAction.OpenActive),
                actions,
            )
        } finally {
            s.close()
        }
    }

    @Test
    fun escape_closes_the_search_once() {
        var closed = 0
        val s = live(1280, 800) { DesktopSearch(state(), true, false, {}, {}, { closed++ }) }
        try {
            s.frames()
            s.key(Key.Escape)
            assertEquals(1, closed)
        } finally {
            s.close()
        }
    }

    @Test
    fun clicking_a_desktop_row_opens_it() {
        val actions = mutableListOf<SearchAction>()
        val title = SearchFixtures.b.title
        val s = live(1280, 800, listOf(title)) { DesktopSearch(state(), true, false, { actions += it }, {}, {}) }
        try {
            val px = s.frames()
            val measured = s.widths.getValue(title)
            val line = px.lines(2 * 300, 2 * 1000, 2 * 150, 2 * 700, { x, y -> px.near(x, y, s.palette.text.inkRgb(), 30) })
                .firstOrNull { it.width in (measured * 88 / 100)..(measured * 112 / 100) }
            assertTrue(line != null, "the row title of b is on the page")
            s.tap(line.cx.toFloat(), line.cy.toFloat())
            assertEquals(listOf<SearchAction>(SearchAction.Open("b")), actions)
        } finally {
            s.close()
        }
    }

    @Test
    fun slash_opens_search_on_the_desktop_shell_once_and_altgr_slash_too() {
        for ((ctrl, alt) in listOf(false to false, true to true)) {
            val tabs = mutableListOf<ShellTab>()
            val s = live(1280, 800) { DesktopSearch(SearchState(), false, true, {}, { tabs += it }, {}) }
            try {
                s.frames()
                s.key(Key.Slash, '/'.code, ctrl = ctrl, alt = alt)
                assertEquals(listOf(ShellTab.SEARCH), tabs, "ctrl=$ctrl alt=$alt")
            } finally {
                s.close()
            }
        }
    }

    @Test
    fun slash_does_nothing_when_the_shell_does_not_accept_the_shortcut_or_with_a_plain_ctrl() {
        val tabs = mutableListOf<ShellTab>()
        val closed = live(1280, 800) { DesktopSearch(SearchState(), false, false, {}, { tabs += it }, {}) }
        val open = live(1280, 800) { DesktopSearch(state(), true, false, {}, { tabs += it }, {}) }
        val ctrl = live(1280, 800) { DesktopSearch(SearchState(), false, true, {}, { tabs += it }, {}) }
        try {
            closed.frames(); open.frames(); ctrl.frames()
            closed.key(Key.Slash, '/'.code)
            open.key(Key.Slash, '/'.code)
            ctrl.key(Key.Slash, '/'.code, ctrl = true)
            assertEquals(emptyList(), tabs)
        } finally {
            closed.close(); open.close(); ctrl.close()
        }
    }
}
