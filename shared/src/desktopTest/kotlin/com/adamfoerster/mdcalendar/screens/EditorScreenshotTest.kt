package com.adamfoerster.mdcalendar.screens

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.InternalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.adamfoerster.mdcalendar.core.designsystem.MdCalendarTheme
import com.adamfoerster.mdcalendar.core.designsystem.MdTheme
import com.adamfoerster.mdcalendar.core.i18n.DateFormats
import com.adamfoerster.mdcalendar.core.i18n.Lang
import com.adamfoerster.mdcalendar.core.i18n.LocalStrings
import com.adamfoerster.mdcalendar.core.i18n.stringsFor
import com.adamfoerster.mdcalendar.feature.calendar.CalendarAction
import com.adamfoerster.mdcalendar.feature.calendar.CalendarState
import com.adamfoerster.mdcalendar.feature.calendar.DateField
import com.adamfoerster.mdcalendar.feature.calendar.DesktopEditorModal
import com.adamfoerster.mdcalendar.feature.calendar.EditorError
import com.adamfoerster.mdcalendar.feature.calendar.FormEdit
import com.adamfoerster.mdcalendar.feature.calendar.PhoneEditorScreen
import com.adamfoerster.mdcalendar.feature.calendar.editorFooterBottomPadding
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import org.jetbrains.skia.Bitmap
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The event editor, phone (m6) and desktop (d5). Density 2: px = dp x 2.
 *
 * "Whole" is measured per element: the text is laid out alone with [rememberTextMeasurer] at its own style, and the page must
 * contain a line of ink of that very width (a clipped, ellipsized or wrongly wrapped label is narrower). The ink lines are found
 * by their own rows and columns (words closer than 16px belong to one line), never from the whole screen.
 *
 * Assumed API (the plan names it): `PhoneEditorScreen(state, onAction, insets, ime)`, `DesktopEditorModal(state, onAction)`,
 * `editorFooterBottomPadding(nav: Dp, ime: Dp): Dp`, `strings.editor.*`, `strings.calendar.allDay` for the all-day row.
 */
class EditorScreenshotTest {
    private val langs = listOf(Lang.EN, Lang.PT, Lang.ES)
    private val none = WindowInsets(0.dp, 0.dp, 0.dp, 0.dp)

    private val primary = Triple(0x1D, 0x42, 0x31)
    private val errorRed = Triple(0xA0, 0x2D, 0x22)
    private val accent = Triple(0x97, 0x7A, 0x43)
    private val wine = Triple(0x6A, 0x21, 0x31)
    private val study = Triple(0x2B, 0x4A, 0x74)
    private val textRgb = Triple(0x1E, 0x1D, 0x1B)

    private enum class Kind { LABEL, BODY, H5, H3, BUTTON, MONO }

    @Composable
    private fun styleOf(kind: Kind): TextStyle = when (kind) {
        Kind.LABEL -> MdTheme.type.label
        Kind.BODY -> MdTheme.type.body
        Kind.H5 -> MdTheme.type.h5
        Kind.H3 -> MdTheme.type.h3
        Kind.BUTTON -> MdTheme.type.button
        Kind.MONO -> MdTheme.type.mono
    }

    private class Palette(
        val text: Int = 0, val textMuted: Int = 0, val accentText: Int = 0, val surface: Int = 0, val error: Int = 0,
        val surfaceElevated: Int = 0,
    )

    /** The bitmap read once into an array. */
    private class Px(bmp: Bitmap) {
        val w = bmp.width
        val h = bmp.height
        private val a = IntArray(w * h).also { for (y in 0 until h) for (x in 0 until w) it[y * w + x] = bmp.getColor(x, y) }
        fun rgb(x: Int, y: Int): Triple<Int, Int, Int> { val p = a[y * w + x]; return Triple((p shr 16) and 0xFF, (p shr 8) and 0xFF, p and 0xFF) }
        fun near(x: Int, y: Int, c: Triple<Int, Int, Int>, tol: Int = 3): Boolean {
            if (x !in 0 until w || y !in 0 until h) return false
            val p = a[y * w + x]
            return abs(((p shr 16) and 0xFF) - c.first) <= tol && abs(((p shr 8) and 0xFF) - c.second) <= tol && abs((p and 0xFF) - c.third) <= tol
        }
        fun count(c: Triple<Int, Int, Int>, x0: Int = 0, x1: Int = w, y0: Int = 0, y1: Int = h, tol: Int = 3): Int {
            var n = 0
            for (y in y0 until minOf(y1, h)) for (x in x0 until minOf(x1, w)) if (near(x, y, c, tol)) n++
            return n
        }
    }

    private class Box(val x0: Int, val x1: Int, val y0: Int, val y1: Int) {
        val width get() = x1 - x0 + 1
        val height get() = y1 - y0 + 1
        val cx get() = (x0 + x1) / 2
        val cy get() = (y0 + y1) / 2
    }

    private class Shot(val px: Px, val widths: Map<String, Int>, val pal: Palette) {
        fun textInk(x: Int, y: Int) = listOf(pal.text, pal.textMuted, pal.accentText).any { px.near(x, y, it.rgb(), 30) }
        fun inkOf(argb: Int, tol: Int = 30): (Int, Int) -> Boolean = { x, y -> px.near(x, y, argb.rgb(), tol) }
    }

    private fun shot(
        name: String, wDp: Int, hDp: Int, lang: Lang, texts: List<Pair<String, Kind>> = emptyList(),
        content: @Composable () -> Unit,
    ): Shot {
        val widths = HashMap<String, Int>()
        var pal = Palette()
        val bmp = renderPng(name, wDp, hDp, lang = lang) {
            val c = MdTheme.colors
            pal = Palette(c.text.toArgb(), c.textMuted.toArgb(), c.accentText.toArgb(), c.surface.toArgb(), c.error.toArgb(), c.surfaceElevated.toArgb())
            val tm = rememberTextMeasurer()
            for ((t, k) in texts) widths["$k|$t"] = tm.measure(t, styleOf(k)).size.width
            content()
        }
        return Shot(Px(bmp), widths, pal)
    }

    /** Lines of ink inside the region: rows grouped (a 3px gap joins accents), then split into words/lines by gaps >= 16px. */
    private fun Px.lines(x0: Int, x1: Int, y0: Int, y1: Int, ink: (Int, Int) -> Boolean, gap: Int = 16): List<Box> {
        val xa = maxOf(0, x0); val xb = minOf(w, x1); val ya = maxOf(0, y0); val yb = minOf(h, y1)
        val rowInk = BooleanArray(yb - ya) { r -> (xa until xb).any { x -> ink(x, ya + r) } }
        val out = mutableListOf<Box>()
        var r = 0
        while (r < rowInk.size) {
            if (!rowInk[r]) { r++; continue }
            var end = r; var misses = 0; var k = r
            while (k < rowInk.size && misses <= 3) { if (rowInk[k]) { end = k; misses = 0 } else misses++; k++ }
            val gy0 = ya + r; val gy1 = ya + end
            val colInk = BooleanArray(xb - xa) { c -> (gy0..gy1).any { y -> ink(xa + c, y) } }
            var c = 0
            while (c < colInk.size) {
                if (!colInk[c]) { c++; continue }
                var cEnd = c; var cm = 0; var j = c
                while (j < colInk.size && cm < gap) { if (colInk[j]) { cEnd = j; cm = 0 } else cm++; j++ }
                val cx0 = xa + c; val cx1 = xa + cEnd
                var ty0 = gy1; var ty1 = gy0
                for (y in gy0..gy1) if ((cx0..cx1).any { x -> ink(x, y) }) { ty0 = minOf(ty0, y); ty1 = maxOf(ty1, y) }
                out += Box(cx0, cx1, ty0, ty1)
                c = cEnd + 1
            }
            r = end + 1
        }
        return out
    }

    /** Connected blobs of [pred] inside the region (4-neighbours). */
    private fun Px.blobs(x0: Int, x1: Int, y0: Int, y1: Int, pred: (Int, Int) -> Boolean): List<Box> {
        val xa = maxOf(0, x0); val xb = minOf(w, x1); val ya = maxOf(0, y0); val yb = minOf(h, y1)
        val seen = BooleanArray(w * h)
        val out = mutableListOf<Box>()
        val stack = IntArray(w * h)
        for (y in ya until yb) for (x in xa until xb) {
            if (seen[y * w + x] || !pred(x, y)) continue
            var sp = 0
            stack[sp++] = y * w + x; seen[y * w + x] = true
            var bx0 = x; var bx1 = x; var by0 = y; var by1 = y
            while (sp > 0) {
                val p = stack[--sp]; val px = p % w; val py = p / w
                bx0 = minOf(bx0, px); bx1 = maxOf(bx1, px); by0 = minOf(by0, py); by1 = maxOf(by1, py)
                for ((dx, dy) in listOf(1 to 0, -1 to 0, 0 to 1, 0 to -1)) {
                    val nx = px + dx; val ny = py + dy
                    if (nx !in xa until xb || ny !in ya until yb) continue
                    val q = ny * w + nx
                    if (!seen[q] && pred(nx, ny)) { seen[q] = true; stack[sp++] = q }
                }
            }
            out += Box(bx0, bx1, by0, by1)
        }
        return out
    }

    private fun Shot.assertWhole(
        what: String, text: String, kind: Kind, x0: Int = 0, x1: Int = px.w, y0: Int = 0, y1: Int = px.h,
        rel: Double? = null, ink: ((Int, Int) -> Boolean)? = null,
    ) {
        val measured = requireNotNull(widths["$kind|$text"]) { "'$text' was not measured" }
        val lo = if (rel == null) measured - 6 else (measured * (1 - rel)).toInt()
        val hi = if (rel == null) measured + 8 else (measured * (1 + rel)).toInt() + 2
        val found = px.lines(x0, x1, y0, y1, ink ?: this::textInk).map { it.width }
        assertTrue(found.any { it in lo..hi }, "$what: no whole line of '$text' ($measured px measured, accepted $lo..$hi); lines were $found")
    }

    private fun Shot.saveFill(y0: Int = px.h / 2): Box =
        px.blobs(0, px.w, y0, px.h) { x, y -> px.near(x, y, primary, 2) }.filter { it.width >= 160 }.maxByOrNull { it.y1 }
            ?: throw IllegalStateException("the Save button fill (primary) is not drawn below y=$y0")

    // ---------------------------------------------------------------------------------------------------------------
    // Phone: texts
    // ---------------------------------------------------------------------------------------------------------------

    private fun phone(
        name: String, w: Int, h: Int, lang: Lang, state: CalendarState,
        insets: WindowInsets = none, ime: WindowInsets = none, texts: List<Pair<String, Kind>> = emptyList(),
    ) = shot(name, w, h, lang, texts) { PhoneEditorScreen(state, onAction = {}, insets = insets, ime = ime) }

    private fun fieldTexts(lang: Lang, date: LocalDate): List<Pair<String, Kind>> {
        val s = stringsFor(lang)
        val e = s.editor
        return listOf(
            e.titleLabel to Kind.LABEL, e.startDate to Kind.LABEL, e.startTime to Kind.LABEL, e.endDate to Kind.LABEL,
            e.endTime to Kind.LABEL, e.calendar to Kind.LABEL, e.location to Kind.LABEL, e.description to Kind.LABEL,
            e.editEvent to Kind.H5, e.newEvent to Kind.H5, e.editEvent to Kind.H3, e.newEvent to Kind.H3,
            DateFormats.numericDate(s.common, date) to Kind.BODY,
        )
    }

    @Test
    fun phone_editor_labels_heading_and_dates_are_whole_in_every_language_and_width() {
        val date = LocalDate(2026, 12, 15)
        for (w in listOf(360, 390)) for (lang in langs) {
            val e = stringsFor(lang).editor
            val numeric = DateFormats.numericDate(stringsFor(lang).common, date)
            for ((variant, state) in listOf("edit" to ScreenFixtures.editorState(), "new" to ScreenFixtures.editorState(isNew = true))) {
                val name = "editor-phone-$variant-$w-${lang.name.lowercase()}"
                val s = phone(name, w, 1100, lang, state, texts = fieldTexts(lang, date))
                s.assertWhole("$name heading", if (variant == "edit") e.editEvent else e.newEvent, Kind.H5)
                for (label in listOf(e.titleLabel, e.startDate, e.startTime, e.endDate, e.endTime, e.calendar, e.location, e.description)) {
                    s.assertWhole("$name label", label, Kind.LABEL)
                }
                s.assertWhole("$name date", numeric, Kind.BODY, rel = 0.12)
            }
        }
    }

    @Test
    fun phone_all_day_editor_has_start_and_end_date_labels_and_no_time_labels_row() {
        for (w in listOf(360, 390)) for (lang in langs) {
            val date = LocalDate(2026, 12, 15)
            val e = stringsFor(lang).editor
            val name = "editor-phone-allday-$w-${lang.name.lowercase()}"
            val on = phone(name, w, 1100, lang, ScreenFixtures.editorState(allDay = true), texts = fieldTexts(lang, date))
            on.assertWhole("$name start date", e.startDate, Kind.LABEL)
            on.assertWhole("$name end date", e.endDate, Kind.LABEL)
            val off = phone("$name-off", w, 1100, lang, ScreenFixtures.editorState(), texts = fieldTexts(lang, date))
            // One row less: the all-day form is shorter. The Calendar label is the lowest line of its width (Start date can match too, higher up).
            fun labelTop(s: Shot, text: String) = s.px.lines(0, s.px.w, 0, s.px.h, s::textInk)
                .filter { abs(it.width - s.widths["LABEL|$text"]!!) <= 8 }.maxOf { it.y0 }
            assertTrue(labelTop(on, e.calendar) < labelTop(off, e.calendar) - 60, "$name: the all-day form has a single date row")
        }
    }

    @Test
    fun phone_footer_buttons_are_whole_48dp_and_fill_the_row() {
        for (w in listOf(360, 390)) for (lang in langs) {
            val s0 = stringsFor(lang)
            val name = "editor-phone-footer-$w-${lang.name.lowercase()}"
            val s = phone(
                name, w, 844, lang, ScreenFixtures.editorState(),
                texts = listOf(s0.editor.saveEvent to Kind.BUTTON, s0.common.cancel to Kind.BUTTON),
            )
            val save = s.saveFill()
            assertTrue(save.height >= 96, "$name: Save fill is ${save.height}px tall, expected >= 96")
            assertTrue(save.height <= 120, "$name: Save fill is ${save.height}px tall, expected 48dp")
            assertTrue(save.x1 >= w * 2 - 2 * 16 - 4, "$name: Save fills the rest of the row to the 16dp padding (right edge ${save.x1})")
            val inner = s.px.lines(save.x0 + 10, save.x1 - 10, save.y0 + 8, save.y1 - 8, { x, y -> !s.px.near(x, y, primary, 12) })
            val label = s.widths["BUTTON|${s0.editor.saveEvent}"]!!
            assertTrue(inner.any { it.width in (label * 0.88).toInt()..(label * 1.12).toInt() + 2 }, "$name: Save label whole: ${inner.map { it.width }} vs $label")
            assertTrue(inner.all { it.x0 - save.x0 >= 8 && save.x1 - it.x1 >= 8 }, "$name: the Save label does not touch the button edge")
            s.assertWhole("$name cancel", s0.common.cancel, Kind.BUTTON, 0, save.x0, save.y0 - 24, save.y1 + 24, rel = 0.12)
        }
    }

    @Test
    fun phone_errors_show_a_start_bar_and_text_in_the_error_colour_and_nothing_without_errors() {
        val errors = setOf(EditorError.TitleRequired, EditorError.EndBeforeStart)
        for (w in listOf(360, 390)) for (lang in langs) {
            val name = "editor-phone-errors-$w-${lang.name.lowercase()}"
            val bad = phone(name, w, 1100, lang, ScreenFixtures.editorState(errors = errors))
            val ok = phone("$name-ok", w, 1100, lang, ScreenFixtures.editorState())
            assertEquals(0, ok.px.count(errorRed), "$name: no error colour without errors")
            assertTrue(bad.px.count(errorRed) > 300, "$name: error colour drawn")
            // The 2dp bar is x = 34..37 (input at 32, 1dp = 2px outline). x = 32/33 is the outline, which is tall too, so it is
            // not scanned; x = 40 must have no tall run (the bar is not wider than 3dp).
            fun tallRun(x: Int): Int {
                var run = 0; var best = 0
                for (y in 0 until 1100 * 2) { if (bad.px.near(x, y, errorRed, 3)) { run++; best = maxOf(best, run) } else run = 0 }
                return best
            }
            val bar = (34..37).any { tallRun(it) >= 72 }
            assertTrue(tallRun(40) < 40, "$name: the bar is at most 3dp wide (x=40 run ${tallRun(40)})")
            assertTrue(bar, "$name: an error bar (<= 3dp wide, >= 40dp tall) at the start of an invalid input")
            val text = bad.px.lines(0, w * 2, 0, 1100 * 2, bad.inkOf(bad.pal.error, 20)).filter { it.height in 8..60 }
            assertTrue(text.size >= 2, "$name: both error messages are drawn: ${text.map { it.width }}")
            assertTrue(text.all { it.x1 <= w * 2 - 30 }, "$name: error text wraps inside the 16dp padding")
        }
    }

    // ---------------------------------------------------------------------------------------------------------------
    // Phone: insets and taps
    // ---------------------------------------------------------------------------------------------------------------

    @Test
    fun the_footer_padding_is_the_larger_of_16dp_and_the_nav_inset_and_follows_the_keyboard() {
        assertEquals(16.dp, editorFooterBottomPadding(0.dp, 0.dp))
        assertEquals(24.dp, editorFooterBottomPadding(24.dp, 0.dp))
        assertEquals(48.dp, editorFooterBottomPadding(48.dp, 0.dp))
        assertEquals(312.dp, editorFooterBottomPadding(48.dp, 300.dp))
        assertEquals(312.dp, editorFooterBottomPadding(0.dp, 300.dp))
        assertEquals(48.dp, editorFooterBottomPadding(48.dp, 40.dp))
    }

    @Test
    fun the_top_bar_text_starts_below_the_status_bar_and_the_page_clears_the_side_insets() {
        for (lang in langs) {
            val name = "editor-inset-top-${lang.name.lowercase()}"
            val s = phone(name, 390, 844, lang, ScreenFixtures.editorState(), insets = WindowInsets(left = 30.dp, top = 24.dp, right = 30.dp, bottom = 0.dp))
            val ink = s.px.lines(0, s.px.w, 0, s.px.h, s::textInk)
            assertTrue(ink.isNotEmpty(), "$name: text is drawn")
            assertTrue(ink.minOf { it.y0 } >= 48, "$name: first ink row ${ink.minOf { it.y0 }} is under the 24dp status bar (48px)")
            assertTrue(s.px.near(2, 2, s.pal.surface.rgb(), 2), "$name: the surface band reaches the top edge")
            assertTrue(ink.minOf { it.x0 } >= 60, "$name: nothing starts inside the 30dp left inset (x=${ink.minOf { it.x0 }})")
            assertTrue(ink.maxOf { it.x1 } <= 780 - 60, "$name: nothing reaches into the 30dp right inset (x=${ink.maxOf { it.x1 }})")
        }
    }

    @Test
    fun the_save_button_ends_exactly_above_the_navigation_bar_and_above_the_keyboard() {
        for (lang in langs) {
            // (nav, ime) -> footer bottom padding: 16, 24, 48, 312 (dp).
            for ((nav, ime, pad) in listOf(Triple(0, 0, 16), Triple(24, 0, 24), Triple(48, 0, 48), Triple(48, 300, 312))) {
                val name = "editor-inset-bottom-$nav-$ime-${lang.name.lowercase()}"
                val s = phone(
                    name, 390, 844, lang, ScreenFixtures.editorState(),
                    insets = WindowInsets(bottom = nav.dp), ime = WindowInsets(bottom = ime.dp),
                )
                val save = s.saveFill()
                val expected = (844 - pad) * 2
                assertTrue(abs(save.y1 + 1 - expected) <= 3, "$name: Save bottom at ${save.y1 + 1}px, expected $expected px")
                assertTrue(save.height >= 96, "$name: Save stays 48dp tall (${save.height}px)")
                if (ime > 0) assertTrue(save.y1 < (844 - ime) * 2, "$name: Save is above the keyboard")
            }
        }
    }

    private class Taps {
        val actions = mutableListOf<CalendarAction>()
    }

    private fun frames(scene: ImageComposeScene, n: Int = 6): Bitmap {
        var image = scene.render(0)
        for (i in 1..n) image = scene.render(i * 100_000_000L)
        return Bitmap.makeFromImage(image)
    }

    @OptIn(ExperimentalComposeUiApi::class)
    private fun ImageComposeScene.tap(x: Int, y: Int) {
        val p = Offset(x.toFloat(), y.toFloat())
        sendPointerEvent(PointerEventType.Press, p)
        sendPointerEvent(PointerEventType.Release, p)
    }

    private fun phoneScene(state: CalendarState, taps: Taps, insets: WindowInsets, wDp: Int = 390, hDp: Int = 844, lang: Lang = Lang.EN) =
        ImageComposeScene(width = wDp * 2, height = hDp * 2, density = Density(2f)) {
            CompositionLocalProvider(LocalStrings provides stringsFor(lang)) {
                MdCalendarTheme { PhoneEditorScreen(state, onAction = { taps.actions += it }, insets = insets, ime = none) }
            }
        }

    @Test
    fun with_a_48dp_navigation_bar_the_footer_and_the_close_button_are_tappable_exactly_once() {
        val insets = WindowInsets(top = 24.dp, bottom = 48.dp)
        val taps = Taps()
        val scene = phoneScene(ScreenFixtures.editorState(), taps, insets)
        val px = Px(frames(scene))
        val c = textRgb
        val save = px.blobs(0, px.w, px.h / 2, px.h) { x, y -> px.near(x, y, primary, 2) }.filter { it.width >= 160 }.maxByOrNull { it.y1 }!!
        scene.tap(save.cx, save.cy)
        frames(scene, 3)
        assertEquals(listOf<CalendarAction>(CalendarAction.SaveEditor), taps.actions, "tapping the Save centre")
        taps.actions.clear()
        // The Close button: the icon ink in the top-left corner under the status bar.
        val icon = px.lines(0, 140, 48, 200, { x, y -> px.near(x, y, c, 60) }).first()
        scene.tap(icon.cx + 40, icon.cy)
        frames(scene, 3)
        assertEquals(listOf<CalendarAction>(CalendarAction.RequestCloseEditor), taps.actions, "tapping 20dp from the Close icon (44dp target)")
        scene.close()
    }

    @Test
    fun cancel_has_a_48dp_target_and_the_all_day_row_a_44dp_one_that_toggles() {
        val taps = Taps()
        val scene = phoneScene(ScreenFixtures.editorState(), taps, none)
        val px = Px(frames(scene))
        val text = textRgb
        val save = px.blobs(0, px.w, px.h / 2, px.h) { x, y -> px.near(x, y, primary, 2) }.filter { it.width >= 160 }.maxByOrNull { it.y1 }!!
        // Cancel: the text ink left of the Save fill, within the footer.
        val cancel = px.lines(0, save.x0, save.y0 - 24, save.y1 + 24, { x, y -> px.near(x, y, text, 60) }).first()
        scene.tap(cancel.cx, cancel.cy + 47)
        frames(scene, 3)
        assertEquals(listOf<CalendarAction>(CalendarAction.RequestCloseEditor), taps.actions, "23.5dp below the Cancel text")
        taps.actions.clear()
        // The all-day row: its label is the "All day" text; 20dp above and below it must still toggle.
        val label = stringsFor(Lang.EN).calendar.allDay
        val s = shot("editor-phone-allday-row", 390, 844, Lang.EN, listOf(label to Kind.BODY)) {
            PhoneEditorScreen(ScreenFixtures.editorState(), onAction = {}, insets = none, ime = none)
        }
        val m = s.widths["BODY|$label"]!!
        val row = s.px.lines(0, 400, 0, s.px.h, s::textInk).firstOrNull { abs(it.width - m) <= (m * 0.15).toInt() + 3 }
        assertTrue(row != null, "the 'All day' label is drawn in the body")
        for (dy in listOf(-40, 0, 40)) {
            taps.actions.clear()
            scene.tap(row!!.cx, row.cy + dy)
            frames(scene, 3)
            assertEquals(listOf<CalendarAction>(CalendarAction.EditorEdit(FormEdit.AllDay(true))), taps.actions, "tap ${dy}px from the All day label")
        }
        scene.close()
    }

    // ---------------------------------------------------------------------------------------------------------------
    // Phone: the calendar select and the date picker
    // ---------------------------------------------------------------------------------------------------------------

    private fun squares(px: Px, yFrom: Int): List<Box> {
        val colours = listOf(primary, accent, study, wine)
        return colours.flatMap { c ->
            px.blobs(0, 150, yFrom, px.h) { x, y -> px.near(x, y, c, 2) }.filter { it.width in 16..64 && it.height in 16..64 }
        }.sortedBy { it.cy }
    }

    @Test
    fun the_calendar_select_opens_from_a_44dp_trigger_and_lists_items_at_least_44dp_apart() {
        for (lang in langs) {
            val name = "editor-phone-select-${lang.name.lowercase()}"
            val taps = Taps()
            val scene = phoneScene(ScreenFixtures.editorState(), taps, none, 360, 800, lang)
            val closed = Px(frames(scene))
            val trigger = squares(closed, 0).single { closed.near(it.cx, it.cy, wine, 2) }
            // 20dp (40px) above the square is still inside a 44dp trigger.
            scene.tap(trigger.cx + 60, trigger.cy - 40)
            val open = Px(frames(scene))
            scene.close()
            val items = squares(open, trigger.cy + 20)
            assertTrue(items.size >= 4, "$name: the menu shows the four calendars with their colour squares: ${items.map { it.cy }}")
            val pitch = items.zipWithNext { a, b -> b.cy - a.cy }
            assertTrue(pitch.all { it >= 88 }, "$name: every item is at least 44dp (88px) tall: pitch $pitch")
        }
    }

    private fun pickerScene(state: CalendarState, taps: Taps, wDp: Int, hDp: Int, desktop: Boolean) =
        ImageComposeScene(width = wDp * 2, height = hDp * 2, density = Density(2f)) {
            CompositionLocalProvider(LocalStrings provides stringsFor(Lang.EN)) {
                MdCalendarTheme {
                    if (desktop) DesktopEditorModal(state, onAction = { taps.actions += it })
                    else PhoneEditorScreen(state, onAction = { taps.actions += it }, insets = none, ime = none)
                }
            }
        }

    private val saturday = ScreenFixtures.editorEvent.copy(
        start = LocalDateTime(2026, 12, 19, 19, 0), end = LocalDateTime(2026, 12, 19, 20, 30), category = null,
    )

    /** The selected day cell of an open picker: the only primary blob of cell size. */
    private fun selectedCell(px: Px): Box = px.blobs(0, px.w, 0, px.h) { x, y -> px.near(x, y, primary, 2) }
        .filter { it.width in 40..140 && it.height in 40..140 }.minByOrNull { it.y0 }
        ?: throw IllegalStateException("no selected day cell in the picker")

    @Test
    fun the_phone_picker_fits_360dp_and_each_day_cell_is_at_least_44dp() {
        for ((first, tag) in listOf(DayOfWeek.SUNDAY to "sunday", DayOfWeek.MONDAY to "monday")) {
            val state = ScreenFixtures.editorState(saturday, picker = DateField.START, firstDayOfWeek = first)
            val taps = Taps()
            val scene = pickerScene(state, taps, 360, 800, desktop = false)
            val img = frames(scene)
            val px = Px(img)
            renderPng("editor-phone-picker-$tag", 360, 800) { PhoneEditorScreen(state, onAction = {}, insets = none, ime = none) }
            val cell = selectedCell(px)
            assertTrue(cell.x1 <= 720 - 16, "$tag: the 19th is inside the screen (right edge ${cell.x1})")
            // Saturday is the last column with a Sunday start and the 6th column with a Monday start.
            if (first == DayOfWeek.SUNDAY) assertTrue(cell.cx > 720 - 2 * 16 - 2 * 44, "$tag: Saturday is in the last column (cx ${cell.cx})")
            for ((dx, dy) in listOf(-42 to 0, 42 to 0, 0 to -42, 0 to 42)) {
                taps.actions.clear()
                scene.tap(cell.cx + dx, cell.cy + dy)
                frames(scene, 3)
                assertEquals(
                    listOf<CalendarAction>(CalendarAction.PickDate(LocalDate(2026, 12, 19))), taps.actions,
                    "$tag: 21dp from the centre of the 19th is still its 44dp cell (dx=$dx dy=$dy)",
                )
            }
            scene.close()
        }
    }

    // ---------------------------------------------------------------------------------------------------------------
    // Desktop
    // ---------------------------------------------------------------------------------------------------------------

    private fun desktop(name: String, w: Int, h: Int, lang: Lang, state: CalendarState, texts: List<Pair<String, Kind>> = emptyList()) =
        shot(name, w, h, lang, texts) { DesktopEditorModal(state, onAction = {}) }

    private val longFile = ScreenFixtures.editorEvent.copy(
        id = "ev-0123456789abcdef-0123456789abcdef",
        title = "Reunião de pais na escola com a coordenação pedagógica e a direção geral",
    )

    @Test
    fun desktop_modal_is_560dp_wide_with_an_accent_top_border() {
        for (lang in langs) for ((variant, state) in listOf("edit" to ScreenFixtures.editorState(), "new" to ScreenFixtures.editorState(isNew = true))) {
            val name = "editor-desktop-$variant-${lang.name.lowercase()}"
            val s = desktop(name, 1280, 800, lang, state)
            var best = 0
            for (y in 30..70) {
                var run = 0
                for (x in 0 until s.px.w) { if (s.px.near(x, y, accent, 3)) { run++; best = maxOf(best, run) } else run = 0 }
            }
            assertTrue(best in 1114..1126, "$name: the accent band is $best px wide, expected 1120 (560dp)")
        }
    }

    @Test
    fun desktop_labels_dates_and_footer_buttons_are_whole_in_every_language() {
        val date = LocalDate(2026, 12, 15)
        for (lang in langs) for ((variant, state) in listOf("edit" to ScreenFixtures.editorState(), "new" to ScreenFixtures.editorState(isNew = true))) {
            val s0 = stringsFor(lang)
            val e = s0.editor
            val name = "editor-desktop-whole-$variant-${lang.name.lowercase()}"
            val texts = fieldTexts(lang, date) +
                listOf(e.saveEvent to Kind.BUTTON, s0.common.cancel to Kind.BUTTON, e.deleteEvent to Kind.BUTTON)
            val s = desktop(name, 1280, 800, lang, state, texts)
            val x0 = 720; val x1 = 1840
            s.assertWhole("$name heading", if (variant == "edit") e.editEvent else e.newEvent, Kind.H3, x0, x1)
            for (label in listOf(e.titleLabel, e.startDate, e.startTime, e.endDate, e.endTime, e.calendar, e.location, e.description)) {
                s.assertWhole("$name label", label, Kind.LABEL, x0, x1)
            }
            s.assertWhole("$name date", DateFormats.numericDate(s0.common, date), Kind.BODY, x0, x1, rel = 0.12)

            val save = s.saveFill(y0 = 0)
            assertTrue(save.height >= 56, "$name: Save is a Md button (>= 28dp), ${save.height}px")
            val inner = s.px.lines(save.x0 + 10, save.x1 - 10, save.y0 + 6, save.y1 - 6, { x, y -> !s.px.near(x, y, primary, 12) })
            val label = s.widths["BUTTON|${e.saveEvent}"]!!
            assertTrue(inner.any { it.width in (label * 0.88).toInt()..(label * 1.12).toInt() + 2 }, "$name: Save label whole ${inner.map { it.width }} vs $label")
            s.assertWhole("$name cancel", s0.common.cancel, Kind.BUTTON, x0, save.x0, save.y0 - 20, save.y1 + 20, rel = 0.12)

            val errorFill = s.px.count(errorRed, x0, x1, save.y0 - 20, save.y1 + 20)
            if (variant == "edit") {
                assertTrue(errorFill > 100, "$name: Delete (error colour) is in the footer")
                val m = s.widths["BUTTON|${e.deleteEvent}"]!!
                // The destructive button is an outline: find its box from the outline, then measure inside it, past the border.
                val bl = s.px.blobs(x0, save.x0, save.y0 - 20, save.y1 + 20) { x, y -> s.px.near(x, y, errorRed, 30) }
                val box = Box(bl.minOf { it.x0 }, bl.maxOf { it.x1 }, bl.minOf { it.y0 }, bl.maxOf { it.y1 })
                val outlined = box.width > m * 1.2
                val ok = (if (outlined) s.px.lines(box.x0 + 6, box.x1 - 5, box.y0 + 6, box.y1 - 5, s.inkOf(s.pal.error, 30))
                else s.px.lines(x0, save.x0, save.y0 - 20, save.y1 + 20, s.inkOf(s.pal.error, 30))).any {
                    it.width in (m * 0.88).toInt()..(m * 1.12).toInt() + 2
                }
                assertTrue(ok, "$name: the Delete label is whole (${e.deleteEvent}, $m px)")
            } else {
                assertEquals(0, errorFill, "$name: a new event has no Delete")
            }
        }
    }

    @Test
    fun desktop_eyebrow_with_a_long_file_name_wraps_left_of_the_close_button() {
        for (lang in langs) {
            val name = "editor-desktop-eyebrow-${lang.name.lowercase()}"
            val s = desktop(name, 1280, 800, lang, ScreenFixtures.editorState(longFile))
            val eyebrow = s.px.lines(720, 1840, 40, 330, s.inkOf(s.pal.accentText, 30)).filter { it.height in 8..40 }
            assertTrue(eyebrow.size >= 2, "$name: the long file name wraps onto at least two lines: ${eyebrow.map { it.width }}")
            val limit = 1840 - 2 * (36 + 16)
            assertTrue(eyebrow.all { it.x1 <= limit }, "$name: the eyebrow stays left of the 36dp Close button (max x ${eyebrow.maxOf { it.x1 }}, limit $limit)")
            val fresh = desktop("$name-new", 1280, 800, lang, ScreenFixtures.editorState(longFile, isNew = true))
            assertTrue(fresh.px.lines(720, 1840, 40, 330, fresh.inkOf(fresh.pal.accentText, 30)).none { it.height in 8..40 && it.width > 200 }, "$name: a new event has no file name eyebrow")
        }
    }

    @Test
    fun desktop_header_and_footer_stay_visible_when_the_window_is_short() {
        for (lang in langs) {
            val name = "editor-desktop-short-${lang.name.lowercase()}"
            val s0 = stringsFor(lang)
            val s = desktop(name, 840, 480, lang, ScreenFixtures.editorState(), listOf(s0.editor.editEvent to Kind.H3))
            val save = s.saveFill(y0 = 0)
            assertTrue(save.y1 < 480 * 2, "$name: Save (bottom ${save.y1}px) is inside the window")
            assertTrue(save.height >= 56, "$name: Save is not squeezed (${save.height}px)")
            s.assertWhole("$name heading", s0.editor.editEvent, Kind.H3, 280, 1400, 0, 400)
            val modalRight = 700 * 2
            val close = s.px.lines(modalRight - 140, modalRight, 40, 200, s::textInk)
            assertTrue(close.isNotEmpty(), "$name: the Close button is visible at the header's right edge")
        }
    }

    @Test
    fun the_desktop_picker_cells_are_at_least_36dp() {
        val state = ScreenFixtures.editorState(saturday, picker = DateField.START, firstDayOfWeek = DayOfWeek.MONDAY)
        val taps = Taps()
        val scene = pickerScene(state, taps, 1280, 800, desktop = true)
        val px = Px(frames(scene))
        renderPng("editor-desktop-picker-monday", 1280, 800) { DesktopEditorModal(state, onAction = {}) }
        val cell = selectedCell(px)
        for ((dx, dy) in listOf(-34 to 0, 34 to 0, 0 to -34, 0 to 34)) {
            taps.actions.clear()
            scene.tap(cell.cx + dx, cell.cy + dy)
            frames(scene, 3)
            assertEquals(
                listOf<CalendarAction>(CalendarAction.PickDate(LocalDate(2026, 12, 19))), taps.actions,
                "17dp from the centre of the 19th is still its 36dp cell (dx=$dx dy=$dy)",
            )
        }
        scene.close()
    }

    @Test
    fun an_open_calendar_menu_closes_when_the_discard_confirmation_appears() {
        var state by mutableStateOf(ScreenFixtures.editorState())
        val scene = ImageComposeScene(width = 720, height = 1600, density = Density(2f)) {
            CompositionLocalProvider(LocalStrings provides stringsFor(Lang.EN)) {
                MdCalendarTheme { PhoneEditorScreen(state, onAction = {}, insets = none, ime = none) }
            }
        }
        val closed = Px(frames(scene))
        val trigger = squares(closed, 0).single { closed.near(it.cx, it.cy, wine, 2) }
        scene.tap(trigger.cx + 60, trigger.cy)
        val open = Px(frames(scene))
        assertTrue(squares(open, trigger.cy + 20).size >= 4, "control: the menu is open")
        val editor = state.editor!!
        state = state.copy(editor = editor.copy(confirmDiscard = true))
        val after = Px(frames(scene))
        scene.close()
        assertTrue(squares(after, trigger.cy + 20).size < 4, "the menu is gone while the discard dialog is shown")
    }

    // ---------------------------------------------------------------------------------------------------------------
    // Review r2 (AC21): a growing multi-line Description stays above the footer with the keyboard open
    // ---------------------------------------------------------------------------------------------------------------

    @OptIn(InternalComposeUiApi::class)
    private fun ImageComposeScene.typeChar(ch: Char) {
        sendKeyEvent(KeyEvent(Key.X, KeyEventType.KeyDown, codePoint = ch.code))
        sendKeyEvent(KeyEvent(Key.X, KeyEventType.KeyUp, codePoint = ch.code))
    }

    @OptIn(InternalComposeUiApi::class)
    private fun ImageComposeScene.pressEnter() {
        sendKeyEvent(KeyEvent(Key.Enter, KeyEventType.KeyDown))
        sendKeyEvent(KeyEvent(Key.Enter, KeyEventType.KeyUp))
    }

    @OptIn(ExperimentalComposeUiApi::class)
    @Test
    fun a_growing_multi_line_description_is_brought_above_the_footer_with_the_keyboard_open() {
        // Observable assumption (no hook needed): the page scrolls so the caret line stays visible. After typing many lines the
        // Title label (top of the page body) has scrolled out of view, and the last typed line is whole and above the Save fill.
        val lang = Lang.EN
        val e = stringsFor(lang).editor
        var state by mutableStateOf(ScreenFixtures.editorState(ScreenFixtures.editorEvent.copy(description = null, category = null)))
        val ime = WindowInsets(bottom = 300.dp)
        var measuredTitle = 0
        var measuredDescription = 0
        val scene = ImageComposeScene(width = 780, height = 1688, density = Density(2f)) {
            CompositionLocalProvider(LocalStrings provides stringsFor(lang)) {
                MdCalendarTheme {
                    val tm = rememberTextMeasurer()
                    measuredTitle = tm.measure(e.titleLabel, MdTheme.type.label).size.width
                    measuredDescription = tm.measure(e.description, MdTheme.type.label).size.width
                    PhoneEditorScreen(
                        state,
                        onAction = { a ->
                            if (a is CalendarAction.EditorEdit) {
                                val ed = state.editor!!
                                state = state.copy(editor = ed.copy(form = ed.form.apply(a.edit)))
                            }
                        },
                        insets = none, ime = ime,
                    )
                }
            }
        }
        fun px() = Px(frames(scene, 3))
        fun labelBox(p: Px, width: Int): Box? = p.lines(0, p.w, 0, p.h, { x, y -> listOf(p.near(x, y, textRgb, 40)).single() })
            .filter { abs(it.width - width) <= 6 }.maxByOrNull { it.y0 }
        px()
        // Bring the Description into view with the wheel, then focus it.
        scene.sendPointerEvent(PointerEventType.Scroll, Offset(300f, 600f), scrollDelta = Offset(0f, 3000f))
        var p = px()
        val label = requireNotNull(labelBox(p, measuredDescription)) { "the Description label is reachable by scrolling" }
        scene.tap(200, label.y1 + 60)
        frames(scene, 3)
        fun typeLines(n: Int) {
            repeat(n) { scene.pressEnter() }
        }
        fun checkCaretLineVisible(what: String) {
            p = px()
            val save = p.blobs(0, p.w, p.h / 2, p.h) { x, y -> p.near(x, y, primary, 2) }.filter { it.width >= 160 }.maxByOrNull { it.y1 }
                ?: throw IllegalStateException("$what: Save is drawn")
            val footerTop = save.y0 - 24
            assertTrue(save.y1 < (844 - 300) * 2, "$what: the footer is above the 300dp keyboard")
            assertTrue(labelBox(p, measuredTitle) == null, "$what: the page scrolled (the Title label is out of view)")
            // The focused field is outlined with focusRing (= primary). Its bottom edge is a long horizontal run of that colour;
            // it is only visible (above the footer) when the page followed the caret to the last line.
            var edge = -1
            for (y in 112 until footerTop) {
                var run = 0; var best = 0
                for (x in 0 until p.w) { if (p.near(x, y, primary, 2)) { run++; best = maxOf(best, run) } else run = 0 }
                if (best >= 600) edge = y
            }
            val fill = Triple(0xFC, 0xFA, 0xF5)
            assertTrue(edge < 0 || p.near(300, edge - 12, fill, 3), "$what: the lowest focus-coloured edge on screen (y=$edge) is the field's TOP border, so its last line is below the footer")
            assertTrue(edge >= 0, "$what: the bottom edge of the focused Description is above the footer (the caret line is on screen)")
            assertTrue(footerTop - edge < 160, "$what: and within 80dp of the footer (gap ${footerTop - edge})")
        }
        // The scroll that follows the caret lands some frames after the keys, and not always after the same number of them
        // (recomposition is scheduled off the test thread), so render until it has landed or the time is up.
        fun assertCaretLineVisible(what: String) {
            val deadline = System.nanoTime() + 5_000_000_000
            while (true) {
                try {
                    return checkCaretLineVisible(what)
                } catch (notYet: AssertionError) {
                    if (System.nanoTime() > deadline) throw notYet
                    Thread.sleep(10)
                }
            }
        }
        typeLines(25)
        assertCaretLineVisible("after 25 new lines")
        typeLines(6)
        assertCaretLineVisible("after 31 new lines")
        scene.close()
    }
}

private fun Int.rgb() = Triple((this shr 16) and 0xFF, (this shr 8) and 0xFF, this and 0xFF)
