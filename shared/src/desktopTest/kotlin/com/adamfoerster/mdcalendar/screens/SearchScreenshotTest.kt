package com.adamfoerster.mdcalendar.screens

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.adamfoerster.mdcalendar.core.designsystem.CategoryTone
import com.adamfoerster.mdcalendar.core.designsystem.MdCalendarTheme
import com.adamfoerster.mdcalendar.core.designsystem.MdTheme
import com.adamfoerster.mdcalendar.core.designsystem.MdShellDimens
import com.adamfoerster.mdcalendar.core.designsystem.components.tabBarBottomPadding
import com.adamfoerster.mdcalendar.core.domain.CalendarEvent
import com.adamfoerster.mdcalendar.core.domain.EventCategory
import com.adamfoerster.mdcalendar.core.i18n.Lang
import com.adamfoerster.mdcalendar.core.i18n.LocalStrings
import com.adamfoerster.mdcalendar.core.i18n.fill
import com.adamfoerster.mdcalendar.core.i18n.stringsFor
import com.adamfoerster.mdcalendar.core.presentation.FormFactor
import com.adamfoerster.mdcalendar.feature.SearchFixtures
import com.adamfoerster.mdcalendar.feature.calendar.ViewMode
import com.adamfoerster.mdcalendar.feature.search.DesktopSearchPanel
import com.adamfoerster.mdcalendar.feature.search.PhoneSearchScreen
import com.adamfoerster.mdcalendar.feature.search.SearchHit
import com.adamfoerster.mdcalendar.feature.search.SearchPhase
import com.adamfoerster.mdcalendar.feature.search.SearchState
import com.adamfoerster.mdcalendar.feature.search.desktopSubtitle
import com.adamfoerster.mdcalendar.feature.search.parseQuery
import com.adamfoerster.mdcalendar.feature.search.phoneSubtitle
import com.adamfoerster.mdcalendar.feature.search.resultCaption
import com.adamfoerster.mdcalendar.feature.search.searchEvents
import com.adamfoerster.mdcalendar.shell.AppShell
import com.adamfoerster.mdcalendar.shell.ShellNav
import kotlinx.datetime.LocalDateTime
import org.jetbrains.skia.Bitmap
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The search screens, phone (m8) and desktop (d7). Density 2: px = dp x 2. AC17-26 and AC29 of plan.md.
 *
 * Assumed API (feature.search): `PhoneSearchScreen(state: SearchState, onAction: (SearchAction) -> Unit, insets: WindowInsets)`,
 * `DesktopSearchPanel(state, onAction)`, `SearchState(query, filter, phase, results, activeIndex)`, `SearchPhase.Idle/NoResults/Results`;
 * `AppShell` renders them through `searchContent` (the desktop one inside the production modal frame, 720dp wide, 72dp from the top).
 * Measuring: see [InkShot] (each text alone, its own ink, +-12%). A snippet row is measured as "<prefix> <text>" in one line of text.
 */
class SearchScreenshotTest {
    private val langs = listOf(Lang.EN, Lang.PT, Lang.ES)
    private val noInsets = WindowInsets(0.dp, 0.dp, 0.dp, 0.dp)

    private val longTitle = "Reunião extraordinária do conselho de pais e mestres sobre o calendário escolar de 2027"
    private val longPlace = "Auditório principal do Centro de Convenções e Eventos da Prefeitura Municipal, Rua das Acácias 1234, sala dos conselhos"
    private val longEvent = CalendarEvent(
        "long", longTitle, LocalDateTime(2026, 12, 16, 18, 30), LocalDateTime(2026, 12, 16, 20, 0),
        location = longPlace, category = EventCategory.FAMILY,
    )

    private fun stateOf(
        lang: Lang, query: String, filter: EventCategory? = null, withLong: Boolean = false, active: Int = 0,
        only: List<CalendarEvent>? = null,
    ): SearchState {
        val names = EventCategory.entries.associateWith { stringsFor(lang).category.of(it) }
        val events = only ?: (SearchFixtures.all + if (withLong) listOf(longEvent) else emptyList())
        val terms = parseQuery(query)
        val results = searchEvents(events, terms, names, SearchFixtures.now)
        val phase = when {
            terms.isEmpty() -> SearchPhase.Idle
            results.total == 0 -> SearchPhase.NoResults
            else -> SearchPhase.Results
        }
        return SearchState(query = query, filter = filter, phase = phase, results = results, activeIndex = active)
    }

    private fun SearchState.rows(): List<SearchHit> =
        (results.upcoming + results.past).filter { filter == null || it.event.category == filter }

    /** Every text of the page that the checks need, with the kind that measures it. */
    private fun textsOf(state: SearchState, lang: Lang, desktop: Boolean): List<Pair<String, SKind>> {
        val s = stringsFor(lang)
        val out = mutableListOf<Pair<String, SKind>>()
        out += s.search.placeholder to (if (desktop) SKind.FIELD_LG else SKind.FIELD)
        if (state.query.isNotBlank()) out += state.query to (if (desktop) SKind.FIELD_LG else SKind.FIELD)
        out += s.search.emptyTitle to SKind.PLACEHOLDER_TITLE
        out += s.search.emptyBody to SKind.PLACEHOLDER_BODY
        out += s.search.noResultsTitle to SKind.PLACEHOLDER_TITLE
        out += s.search.noResultsBody.fill("query" to state.query) to SKind.PLACEHOLDER_BODY
        out += s.search.hintNavigate to SKind.HINT
        out += s.search.hintOpen to SKind.HINT
        out += s.search.hintClose to SKind.HINT
        val rows = state.rows()
        out += resultCaption(rows.size, s) to SKind.CAPTION
        for (hit in rows) {
            out += hit.event.title to SKind.TITLE
            out += (if (desktop) desktopSubtitle(hit, SearchFixtures.today, s) else phoneSubtitle(hit.event, SearchFixtures.today, s)) to SKind.SUB
            hit.snippet?.let { sn ->
                val prefix = if (sn.field.name == "NOTE") s.search.notePrefix else s.search.placePrefix
                out += "$prefix ${sn.text}" to SKind.SNIPPET
            }
        }
        return out
    }

    @Composable
    private fun PhoneShellWith(state: SearchState, navDp: Int) {
        val host = remember { SnackbarHostState() }
        val nav = WindowInsets(0.dp, 0.dp, 0.dp, navDp.dp)
        AppShell(
            formFactor = FormFactor.PHONE, nav = ShellNav(searchOpen = true), viewMode = ViewMode.DAY, folderLabel = null,
            snackbarHostState = host, onSelectTab = {}, onNewEvent = {}, onImport = {}, onOpenSettings = {}, onCloseSearch = {},
            toolbarLeading = {}, calendarContent = {},
            searchContent = { PhoneSearchScreen(state, onAction = {}, insets = nav) },
            systemInsets = noInsets, navigationInsets = nav,
        )
    }

    private fun phone(name: String, w: Int, h: Int, lang: Lang, state: SearchState, navDp: Int = 0): InkShot =
        inkShot(name, w, h, lang, textsOf(state, lang, desktop = false)) { PhoneShellWith(state, navDp) }

    private fun desktop(name: String, w: Int, h: Int, lang: Lang, state: SearchState): InkShot =
        inkShot(name, w, h, lang, textsOf(state, lang, desktop = true)) {
            val host = remember { SnackbarHostState() }
            AppShell(
                formFactor = FormFactor.DESKTOP, nav = ShellNav(searchOpen = true), viewMode = ViewMode.DAY, folderLabel = null,
                snackbarHostState = host, onSelectTab = {}, onNewEvent = {}, onImport = {}, onOpenSettings = {}, onCloseSearch = {},
                toolbarLeading = {}, calendarContent = {},
                searchContent = { DesktopSearchPanel(state, onAction = {}) },
            )
        }

    private fun tag(lang: Lang) = lang.name.lowercase()

    // ---- phone (m8) ----

    @Test
    fun every_phone_state_renders_with_text_at_360_and_390_in_three_languages() {
        for (w in listOf(360, 390)) for (lang in langs) {
            val h = if (w == 360) 800 else 844
            val variants = mapOf(
                "results" to stateOf(lang, "reunião"),
                "filter" to stateOf(lang, "reunião", filter = EventCategory.WORK),
                "idle" to stateOf(lang, ""),
                "noresults" to stateOf(lang, "xyz"),
                "long" to stateOf(lang, "reuniao", withLong = true),
            )
            for ((variant, state) in variants) {
                val name = "search-phone-$variant-$w-${tag(lang)}"
                val s = phone(name, w, h, lang, state)
                assertTrue(s.lines().size > 4, "$name: the page draws text (${s.lines().size} lines)")
            }
        }
    }

    @Test
    fun the_field_the_caption_and_the_first_rows_are_whole() {
        for (w in listOf(360, 390)) for (lang in langs) {
            val state = stateOf(lang, "reunião")
            val s = stringsFor(lang)
            val name = "search-phone-whole-$w-${tag(lang)}"
            val shot = phone(name, w, 1400, lang, state)
            shot.assertWhole("$name query in the field", "reunião", SKind.FIELD, y1 = 160)
            shot.assertWhole("$name caption", resultCaption(6, s), SKind.CAPTION)
            for (hit in state.rows().take(3)) {
                shot.assertWhole("$name title ${hit.event.id}", hit.event.title, SKind.TITLE, x0 = 2 * 60)
                shot.assertWhole("$name subtitle ${hit.event.id}", phoneSubtitle(hit.event, SearchFixtures.today, s), SKind.SUB, x0 = 2 * 60)
            }
            val note = requireNotNull(state.rows().first { it.event.id == "c" }.snippet)
            shot.assertWhole("$name snippet c", "${s.search.notePrefix} ${note.text}", SKind.SNIPPET, x0 = 2 * 60)
        }
    }

    @Test
    fun the_empty_field_shows_its_placeholder_and_the_idle_page_its_hint() {
        for (w in listOf(360, 390)) for (lang in langs) {
            val s = stringsFor(lang)
            val name = "search-phone-idle-whole-$w-${tag(lang)}"
            val shot = phone(name, w, 844, lang, stateOf(lang, ""))
            shot.assertWhole("$name placeholder", s.search.placeholder, SKind.FIELD, y1 = 160)
            shot.assertWhole("$name empty title", s.search.emptyTitle, SKind.PLACEHOLDER_TITLE, y0 = 160)
            shot.assertWhole("$name empty body", s.search.emptyBody, SKind.PLACEHOLDER_BODY, y0 = 160)
        }
    }

    @Test
    fun the_no_results_page_names_the_query() {
        for (w in listOf(360, 390)) for (lang in langs) {
            val s = stringsFor(lang)
            val name = "search-phone-noresults-whole-$w-${tag(lang)}"
            val shot = phone(name, w, 844, lang, stateOf(lang, "xyz"))
            shot.assertWhole("$name title", s.search.noResultsTitle, SKind.PLACEHOLDER_TITLE, y0 = 160)
            shot.assertWhole("$name body", s.search.noResultsBody.fill("query" to "xyz"), SKind.PLACEHOLDER_BODY, y0 = 160)
        }
    }

    @Test
    fun a_long_title_and_a_long_place_wrap_and_stay_whole() {
        for (w in listOf(360, 390)) for (lang in langs) {
            val s = stringsFor(lang)
            val state = stateOf(lang, "reuniao auditorio", withLong = true)
            val hit = state.rows().single()
            assertEquals("long", hit.event.id)
            val sn = requireNotNull(hit.snippet)
            assertEquals("LOCATION", sn.field.name)
            val name = "search-phone-long-whole-$w-${tag(lang)}"
            val shot = phone(name, w, 1400, lang, state)
            shot.assertWhole("$name long title", longTitle, SKind.TITLE, x0 = 2 * 60)
            shot.assertWhole("$name long subtitle", phoneSubtitle(longEvent, SearchFixtures.today, s), SKind.SUB, x0 = 2 * 60)
            shot.assertWhole("$name long place", "${s.search.placePrefix} ${sn.text}", SKind.SNIPPET, x0 = 2 * 60)
            val ink = shot.lines(y1 = 1400 * 2 - 140)
            assertTrue(ink.minOf { it.x0 } >= 2 * 16 - 4, "$name: text starts inside the 16dp padding")
            assertTrue(ink.maxOf { it.x1 } <= w * 2 - 2 * 16 + 4, "$name: text ends inside the 16dp padding (${ink.maxOf { it.x1 }})")
        }
    }

    @Test
    fun the_filter_row_shows_only_with_results_that_have_a_calendar_and_its_segments_are_44dp_tall() {
        for (w in listOf(360, 390)) for (lang in langs) {
            val name = "search-phone-filter-$w-${tag(lang)}"
            val shot = phone(name, w, 844, lang, stateOf(lang, "reunião"))
            val primary = shot.pal.primary.inkRgb()
            val fills = shot.px.blobs(0, shot.px.w, 2 * 56, 2 * 190) { x, y -> shot.px.near(x, y, primary, 2) }
            val all = fills.filter { it.width >= 2 * 40 }.maxByOrNull { it.width * it.height }
            assertTrue(all != null, "$name: the selected 'All' segment is drawn in the filter row")
            assertTrue(all.height >= 2 * 44, "$name: the segment is at least 44dp tall (${all.height / 2f}dp)")
            for ((variant, st) in mapOf("idle" to stateOf(lang, ""), "noresults" to stateOf(lang, "xyz"), "uncategorised" to stateOf(lang, "remoto"))) {
                val bare = phone("search-phone-nofilter-$variant-$w-${tag(lang)}", w, 844, lang, st)
                val none = bare.px.blobs(0, bare.px.w, 2 * 56, 2 * 190) { x, y -> bare.px.near(x, y, primary, 2) }.filter { it.width >= 2 * 40 }
                assertTrue(none.isEmpty(), "$name $variant: no filter row when no result has a calendar: ${none.map { "${it.width}x${it.height}" }}")
            }
        }
    }

    @Test
    fun the_filtered_page_lists_only_that_calendar() {
        for (lang in langs) {
            val state = stateOf(lang, "reunião", filter = EventCategory.WORK)
            val s = stringsFor(lang)
            assertEquals(listOf("b", "d", "e"), state.rows().map { it.event.id })
            val shot = phone("search-phone-filtered-whole-${tag(lang)}", 390, 1400, lang, state)
            shot.assertWhole("filtered caption ${tag(lang)}", resultCaption(3, s), SKind.CAPTION)
            shot.assertWhole("filtered title b", SearchFixtures.b.title, SKind.TITLE, x0 = 2 * 60)
        }
    }

    @Test
    fun result_rows_are_at_least_48dp_apart() {
        for (lang in langs) {
            val shot = phone("search-phone-rows-${tag(lang)}", 390, 1400, lang, stateOf(lang, "reunião"))
            val border = shot.pal.border.inkRgb()
            val ys = (0 until shot.px.h).filter { y -> shot.px.count(border, y0 = y, y1 = y + 1, tol = 4) >= shot.px.w * 6 / 10 }
            val separators = ys.fold(mutableListOf<Int>()) { acc, y -> if (acc.isEmpty() || y - acc.last() > 2) acc += y; acc }
            assertTrue(separators.size >= 5, "${tag(lang)}: hairlines between the rows are drawn: $separators")
            val gaps = separators.zipWithNext { a, b -> b - a }.filter { it < 2 * 200 }
            assertTrue(gaps.isNotEmpty() && gaps.all { it >= 2 * 48 - 2 }, "${tag(lang)}: rows at least 48dp tall: ${gaps.map { it / 2f }}")
        }
    }

    @OptIn(ExperimentalComposeUiApi::class)
    @Test
    fun the_last_result_scrolls_fully_above_the_tab_bar_whatever_the_navigation_inset() {
        for (navDp in listOf(0, 24, 48)) for (lang in langs) {
            val state = stateOf(lang, "reunião")
            val s = stringsFor(lang)
            val last = state.rows().last()
            assertEquals("f", last.event.id)
            val name = "search-phone-scrolled-nav$navDp-${tag(lang)}"
            val widths = HashMap<String, Int>()
            var pal = InkPalette()
            val scene = ImageComposeScene(width = 390 * 2, height = 420 * 2, density = Density(2f)) {
                CompositionLocalProvider(LocalStrings provides s) {
                    MdCalendarTheme {
                        val c = MdTheme.colors
                        pal = InkPalette(c.text.toArgb(), c.textMuted.toArgb(), c.accentText.toArgb())
                        val tm = rememberTextMeasurer()
                        widths["${SKind.TITLE}|${last.event.title}"] = tm.measure(last.event.title, styleOf(SKind.TITLE)).size.width
                        PhoneShellWith(state, navDp)
                    }
                }
            }
            val bmp = try {
                scene.render(0)
                val at = Offset(390f, 400f)
                repeat(4) { scene.sendPointerEvent(PointerEventType.Scroll, at, scrollDelta = Offset(0f, 4000f)); scene.render(it * 100_000_000L + 1) }
                Bitmap.makeFromImage(scene.render(900_000_000L))
            } finally {
                scene.close()
            }
            val shot = InkShot(InkPx(bmp), widths, pal)
            val tabTop = (420.dp - (MdShellDimens.tabBarMinHeight + tabBarBottomPadding(navDp.dp))).value.toInt() * 2
            shot.assertWhole("$name last title above the tab bar", last.event.title, SKind.TITLE, x0 = 2 * 60, y1 = tabTop)
            val inkBottom = shot.lines(x0 = 2 * 60, y1 = tabTop).maxOf { it.y1 }
            assertTrue(inkBottom <= tabTop - 2 * 4, "$name: the last ink ($inkBottom px) leaves 4dp above the tab bar top ($tabTop px)")
        }
    }

    // ---- desktop (d7) ----

    private val desktopSizes = listOf(1280 to 800, 840 to 480)

    @Test
    fun the_desktop_modal_is_720dp_wide_with_an_accent_top_band_and_no_title_row() {
        for ((w, h) in desktopSizes) for (lang in langs) {
            val name = "search-desktop-frame-${w}x$h-${tag(lang)}"
            val shot = desktop(name, w, h, lang, stateOf(lang, "reunião"))
            val accent = shot.pal.accent.inkRgb()
            val bands = shot.px.blobs(0, shot.px.w, 2 * 66, 2 * 90) { x, y -> shot.px.near(x, y, accent, 3) }.filter { it.height in 2..8 }
            val band = bands.maxByOrNull { it.width }
            assertTrue(band != null, "$name: the accent top border is drawn at the modal's top")
            assertTrue(abs(band.width - 720 * 2) <= 8, "$name: the modal is 720dp wide (${band.width / 2f}dp)")
            assertTrue(abs(band.y0 - 72 * 2) <= 6, "$name: 72dp from the top (${band.y0 / 2f}dp)")
            assertTrue(abs((band.x0 + band.x1) / 2 - w) <= 6, "$name: centred")
        }
    }

    @Test
    fun the_desktop_field_caption_rows_and_hints_are_whole_and_the_footer_stays_inside_the_window() {
        for ((w, h) in desktopSizes) for (lang in langs) {
            val state = stateOf(lang, "reunião")
            val s = stringsFor(lang)
            val name = "search-desktop-whole-${w}x$h-${tag(lang)}"
            val shot = desktop(name, w, h, lang, state)
            val mx0 = (w - 720) * 2 / 2
            val mx1 = mx0 + 720 * 2
            val modalBottom = (h - 24) * 2
            shot.assertWhole("$name query", "reunião", SKind.FIELD_LG, x0 = mx0, x1 = mx1, y0 = 2 * 72, y1 = 2 * 160)
            shot.assertWhole("$name caption", resultCaption(6, s), SKind.CAPTION, x0 = mx0, x1 = mx1, y0 = 2 * 72, y1 = 2 * 200)
            for (hit in state.rows().take(if (h >= 800) 3 else 1)) {
                shot.assertWhole("$name title ${hit.event.id}", hit.event.title, SKind.TITLE, x0 = mx0, x1 = mx1, y0 = 2 * 72, y1 = modalBottom)
                shot.assertWhole(
                    "$name subtitle ${hit.event.id}", desktopSubtitle(hit, SearchFixtures.today, s), SKind.SUB,
                    x0 = mx0, x1 = mx1, y0 = 2 * 72, y1 = modalBottom,
                )
            }
            for (hint in listOf(s.search.hintNavigate, s.search.hintOpen, s.search.hintClose)) {
                shot.assertWhole("$name footer hint '$hint'", hint, SKind.HINT, x0 = mx0, x1 = mx1, y0 = 2 * 72, y1 = modalBottom)
            }
        }
    }

    @Test
    fun the_active_desktop_row_has_the_selected_background_and_a_3dp_accent_bar() {
        for ((w, h) in desktopSizes) for (lang in langs) {
            val name = "search-desktop-active-${w}x$h-${tag(lang)}"
            val shot = desktop(name, w, h, lang, stateOf(lang, "reunião", active = 0))
            val mx0 = (w - 720) * 2 / 2
            val selected = shot.px.count(shot.pal.selected.inkRgb(), mx0, mx0 + 720 * 2, 2 * 72, (h - 24) * 2, tol = 2)
            assertTrue(selected > 2 * 640 * 2 * 40, "$name: the active row fills a band of the selected colour ($selected px)")
            val accent = shot.pal.accent.inkRgb()
            val bars = shot.px.blobs(mx0, mx0 + 24, 2 * 72 + 40, (h - 24) * 2) { x, y -> shot.px.near(x, y, accent, 3) }
            val bar = bars.maxByOrNull { it.height }
            assertTrue(bar != null && bar.height >= 2 * 40, "$name: a tall accent bar at the active row's start (${bar?.height})")
            assertTrue(abs(bar.width - 3 * 2) <= 2, "$name: the bar is 3dp wide (${bar.width / 2f}dp)")
        }
    }

    @Test
    fun the_desktop_rows_carry_a_category_chip_on_the_right() {
        for (lang in langs) {
            var soft = 0
            val shot = inkShot("search-desktop-chip-${tag(lang)}", 1280, 800, lang) {
                soft = MdTheme.categories[CategoryTone.WORK].soft.toArgb()
                val host = remember { SnackbarHostState() }
                AppShell(
                    formFactor = FormFactor.DESKTOP, nav = ShellNav(searchOpen = true), viewMode = ViewMode.DAY, folderLabel = null,
                    snackbarHostState = host, onSelectTab = {}, onNewEvent = {}, onImport = {}, onOpenSettings = {}, onCloseSearch = {},
                    toolbarLeading = {}, calendarContent = {},
                    searchContent = { DesktopSearchPanel(stateOf(lang, "reunião", filter = EventCategory.WORK), onAction = {}) },
                )
            }
            val mx1 = (1280 - 720) / 2 * 2 + 720 * 2
            val chips = shot.px.blobs(mx1 - 2 * 170, mx1, 2 * 72 + 2 * 100, 2 * 770) { x, y -> shot.px.near(x, y, soft.inkRgb(), 2) }
                .filter { it.width >= 2 * 40 && it.height >= 2 * 18 }
            assertTrue(chips.size >= 3, "${tag(lang)}: one WORK chip per result (b, d, e) in the right 170dp: ${chips.map { "${it.width}x${it.height}" }}")
        }
    }

    @Test
    fun the_desktop_idle_and_no_results_states_are_drawn_inside_the_body() {
        for ((w, h) in desktopSizes) for (lang in langs) {
            val s = stringsFor(lang)
            val mx0 = (w - 720) * 2 / 2
            val idle = desktop("search-desktop-idle-${w}x$h-${tag(lang)}", w, h, lang, stateOf(lang, ""))
            idle.assertWhole("idle title", s.search.emptyTitle, SKind.PLACEHOLDER_TITLE, x0 = mx0, x1 = mx0 + 1440, y0 = 2 * 140, y1 = (h - 24) * 2)
            idle.assertWhole("idle body", s.search.emptyBody, SKind.PLACEHOLDER_BODY, x0 = mx0, x1 = mx0 + 1440, y0 = 2 * 140, y1 = (h - 24) * 2)
            val none = desktop("search-desktop-noresults-${w}x$h-${tag(lang)}", w, h, lang, stateOf(lang, "xyz"))
            none.assertWhole("no-results title", s.search.noResultsTitle, SKind.PLACEHOLDER_TITLE, x0 = mx0, x1 = mx0 + 1440, y0 = 2 * 140, y1 = (h - 24) * 2)
            none.assertWhole(
                "no-results body", s.search.noResultsBody.fill("query" to "xyz"), SKind.PLACEHOLDER_BODY,
                x0 = mx0, x1 = mx0 + 1440, y0 = 2 * 140, y1 = (h - 24) * 2,
            )
        }
    }

    // ---- review r1: duplicate ids must not crash the lists; d7 puts the filter left and the count right ----

    @Test
    fun two_results_with_the_same_id_render_on_phone_and_desktop() {
        val one = SearchFixtures.event("dup", "Duplicado original", SearchFixtures.at(12, 22, 9, 0), SearchFixtures.at(12, 22, 10, 0), EventCategory.WORK)
        val two = SearchFixtures.event("dup", "Duplicado cópia", SearchFixtures.at(12, 23, 9, 0), SearchFixtures.at(12, 23, 10, 0), EventCategory.WORK)
        for (lang in langs) {
            val state = stateOf(lang, "duplicado", only = listOf(one, two))
            assertEquals(2, state.rows().size)
            val p = phone("search-phone-dupid-${tag(lang)}", 390, 844, lang, state)
            p.assertWhole("phone dup 1", one.title, SKind.TITLE, x0 = 2 * 60)
            p.assertWhole("phone dup 2", two.title, SKind.TITLE, x0 = 2 * 60)
            val d = desktop("search-desktop-dupid-${tag(lang)}", 1280, 800, lang, state)
            d.assertWhole("desktop dup 1", one.title, SKind.TITLE, x0 = 2 * 280, x1 = 2 * 1000, y0 = 2 * 72)
            d.assertWhole("desktop dup 2", two.title, SKind.TITLE, x0 = 2 * 280, x1 = 2 * 1000, y0 = 2 * 72)
        }
    }

    @Test
    fun the_desktop_filter_sits_at_the_left_edge_and_the_count_at_the_right_edge_of_the_field() {
        for (lang in langs) {
            val state = stateOf(lang, "reunião")
            val s = stringsFor(lang)
            val name = "search-desktop-header-${tag(lang)}"
            val shot = desktop(name, 1280, 800, lang, state)
            val mx0 = (1280 - 720) * 2 / 2
            val mx1 = mx0 + 720 * 2
            val primary = shot.pal.primary.inkRgb()
            val all = shot.px.blobs(mx0, mx1, 2 * 142, 2 * 200) { x, y -> shot.px.near(x, y, primary, 2) }.filter { it.width in (2 * 30)..(2 * 300) }.maxByOrNull { it.width * it.height }
            assertTrue(all != null, "$name: the selected 'All' segment is drawn")
            assertTrue(abs(all.x0 - (mx0 + 2 * 20)) <= 2 * 6, "$name: the filter starts at the field's left edge (20dp padding), x0=${(all.x0 - mx0) / 2f}dp")
            val text = resultCaption(6, s)
            val measured = shot.widths.getValue("${SKind.CAPTION}|$text")
            val caption = shot.lines(mx0, mx1, 2 * 110, 2 * 200).filter { it.width in (measured * 88 / 100)..(measured * 112 / 100) }.maxByOrNull { it.x1 }
            assertTrue(caption != null, "$name: the caption is drawn in the header row")
            assertTrue(abs(caption.x1 - (mx1 - 2 * 20)) <= 2 * 6, "$name: the count ends at the field's right edge, x1=${(mx1 - caption.x1) / 2f}dp from the modal edge")
            assertTrue(caption.x0 > all.x1 + 2 * 24, "$name: they are two elements, count right of the filter")
        }
    }
}
