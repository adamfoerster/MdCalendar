package com.adamfoerster.mdcalendar.screens

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.adamfoerster.mdcalendar.core.data.markdown.DuplicatePolicy
import com.adamfoerster.mdcalendar.core.designsystem.MdCalendarTheme
import com.adamfoerster.mdcalendar.core.designsystem.MdTheme
import com.adamfoerster.mdcalendar.core.i18n.Lang
import com.adamfoerster.mdcalendar.core.i18n.LocalStrings
import com.adamfoerster.mdcalendar.core.i18n.fill
import com.adamfoerster.mdcalendar.core.i18n.stringsFor
import com.adamfoerster.mdcalendar.core.presentation.eventFooterBottomPadding
import com.adamfoerster.mdcalendar.feature.importics.DesktopImportModal
import com.adamfoerster.mdcalendar.feature.importics.ImportAction
import com.adamfoerster.mdcalendar.feature.importics.ImportState
import com.adamfoerster.mdcalendar.feature.importics.PhoneImportScreen
import org.jetbrains.skia.Bitmap
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The import screen, phone (m7) and desktop (d6). Density 2: px = dp x 2.
 *
 * Assumed API (plan.md steps 3-4), positional: `PhoneImportScreen(state: ImportState, folderLabel: String?, onAction: (ImportAction) -> Unit,
 * onChangeFile: () -> Unit, insets: WindowInsets)` and `DesktopImportModal(state, folderLabel, onAction, onChangeFile)`; `strings.importIcs.*`;
 * `eventFooterBottomPadding(nav)` (already exists) is the footer padding rule.
 *
 * "Whole" is measured per element without any production test tag: the text is laid out alone with [rememberTextMeasurer] at its own style,
 * then the page must hold a run of consecutive left-aligned ink lines whose widths add up to that text (a wrapped text loses at most
 * one space per break; a clipped or ellipsized one adds up to less). The source-level no-ellipsis rule is in [ImportSourceRulesTest].
 */
private fun Int.toRgb() = Triple((this shr 16) and 0xFF, (this shr 8) and 0xFF, this and 0xFF)

class ImportScreenshotTest {
    private val langs = listOf(Lang.EN, Lang.PT, Lang.ES)
    private val none = WindowInsets(0.dp, 0.dp, 0.dp, 0.dp)
    private val primary = Triple(0x1D, 0x42, 0x31)

    private enum class Kind { LABEL, H5, BUTTON, BUTTON_LG, BODY_SM, CAPTION }

    @Composable
    private fun styleOf(kind: Kind): TextStyle = when (kind) {
        Kind.LABEL -> MdTheme.type.label
        Kind.H5 -> MdTheme.type.h5
        Kind.BUTTON -> MdTheme.type.button
        Kind.BUTTON_LG -> MdTheme.type.button.copy(fontSize = 16.sp)
        Kind.BODY_SM -> MdTheme.type.bodySm
        Kind.CAPTION -> MdTheme.type.caption
    }

    private class Palette(val text: Int = 0, val textMuted: Int = 0, val accentText: Int = 0, val surface: Int = 0)

    private class Px(bmp: Bitmap) {
        val w = bmp.width
        val h = bmp.height
        private val a = IntArray(w * h).also { for (y in 0 until h) for (x in 0 until w) it[y * w + x] = bmp.getColor(x, y) }
        fun near(x: Int, y: Int, c: Triple<Int, Int, Int>, tol: Int = 3): Boolean {
            if (x !in 0 until w || y !in 0 until h) return false
            val p = a[y * w + x]
            return abs(((p shr 16) and 0xFF) - c.first) <= tol && abs(((p shr 8) and 0xFF) - c.second) <= tol && abs((p and 0xFF) - c.third) <= tol
        }
        fun luma(x: Int, y: Int): Int { val p = a[y * w + x]; return (((p shr 16) and 0xFF) * 3 + ((p shr 8) and 0xFF) * 6 + (p and 0xFF)) / 10 }
        fun count(c: Triple<Int, Int, Int>, tol: Int = 3): Int {
            var n = 0
            for (y in 0 until h) for (x in 0 until w) if (near(x, y, c, tol)) n++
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
        fun textInk(x: Int, y: Int) = listOf(pal.text, pal.textMuted, pal.accentText).any { px.near(x, y, it.toRgb(), 30) }
    }

    private fun shot(
        name: String, wDp: Int, hDp: Int, lang: Lang, texts: List<Pair<String, Kind>> = emptyList(), content: @Composable () -> Unit,
    ): Shot {
        val widths = HashMap<String, Int>()
        var pal = Palette()
        val bmp = renderPng(name, wDp, hDp, lang = lang) {
            val c = MdTheme.colors
            pal = Palette(c.text.toArgb(), c.textMuted.toArgb(), c.accentText.toArgb(), c.surface.toArgb())
            val tm = rememberTextMeasurer()
            for ((t, k) in texts) widths["$k|$t"] = tm.measure(t, styleOf(k)).size.width
            content()
        }
        return Shot(Px(bmp), widths, pal)
    }

    private fun Px.lines(x0: Int, x1: Int, y0: Int, y1: Int, ink: (Int, Int) -> Boolean, gap: Int = 16): List<Box> {
        val xa = maxOf(0, x0); val xb = minOf(w, x1); val ya = maxOf(0, y0); val yb = minOf(h, y1)
        val rowInk = BooleanArray(maxOf(0, yb - ya)) { r -> (xa until xb).any { x -> ink(x, ya + r) } }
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

    /** A run of consecutive left-aligned ink lines whose widths add up to [text] measured on one line. */
    private fun Shot.assertWhole(
        what: String, text: String, kind: Kind, x0: Int = 0, x1: Int = px.w, y0: Int = 0, y1: Int = px.h, maxLines: Int = 8,
    ) {
        val measured = requireNotNull(widths["$kind|$text"]) { "'$text' was not measured" }
        val all = px.lines(x0, x1, y0, y1, this::textInk)
        for (first in all) {
            // The element's own lines: left-aligned with the first, going down, other columns on the same rows are skipped.
            val column = all.filter { abs(it.x0 - first.x0) <= 6 && it.y0 >= first.y0 }.sortedBy { it.y0 }
            var lo = 0
            var hi = 0
            var count = 0
            for ((i, l) in column.withIndex()) {
                if (i + 1 > maxLines) break
                if (i > 0 && l.y0 - column[i - 1].y1 > 3 * l.height.coerceAtMost(first.height * 2)) break
                // Tightly set wrapped lines can touch and read as one box: it then stands for k lines, each at most as wide as the box.
                val k = Math.round(l.height.toDouble() / first.height).toInt().coerceAtLeast(1)
                lo += l.width
                hi += l.width * k
                count += k
                val exact = lo >= measured - 14 * (count - 1) - 8
                if (lo <= measured + 6 * count + 8 && hi >= measured - 14 * (count - 1) - 8 && (exact || k > 1 || hi > lo)) return
            }
        }
        val lines = all.sortedWith(compareBy({ it.y0 }, { it.x0 }))
        throw AssertionError("$what: no whole '$text' ($measured px measured over one line); lines were ${lines.take(12).map { "w${it.width}@${it.x0},${it.y0}-${it.y1}" }}")
    }

    private fun Shot.primaryFill(y0: Int = px.h / 2): Box =
        px.blobs(0, px.w, y0, px.h) { x, y -> px.near(x, y, primary, 2) }.filter { it.width >= 120 }.maxByOrNull { it.y1 }
            ?: throw IllegalStateException("the primary button fill is not drawn below y=$y0")

    private fun phone(
        name: String, w: Int, h: Int, lang: Lang, state: ImportState, insets: WindowInsets = none,
        folder: String? = "Documents/vault", texts: List<Pair<String, Kind>> = emptyList(),
    ) = shot(name, w, h, lang, texts) { PhoneImportScreen(state, folder, {}, {}, insets) }

    private fun desktop(name: String, w: Int, h: Int, lang: Lang, state: ImportState, texts: List<Pair<String, Kind>> = emptyList()) =
        shot(name, w, h, lang, texts) { DesktopImportModal(state, null, {}, {}) }

    private fun longTexts(lang: Lang): List<Pair<String, Kind>> {
        val g = stringsFor(lang).importIcs
        return listOf(
            g.title to Kind.H5,
            ScreenFixtures.IMPORT_LONG_FILE to Kind.LABEL,
            g.importN.fill("n" to 1234) to Kind.BUTTON_LG,
            stringsFor(lang).common.cancel to Kind.BUTTON_LG,
            "${ScreenFixtures.IMPORT_LONG_TITLE} 0" to Kind.BODY_SM,
            g.previewCount.fill("shown" to 4, "total" to 1234) to Kind.CAPTION,
        )
    }

    // ---- phone: every state renders in every language and width -------------------------------------------------------------------

    @Test
    fun every_phone_state_renders_with_ink_at_360_and_390_in_three_languages() {
        for (w in listOf(360, 390)) for (lang in langs) for (variant in listOf("normal", "long", "empty", "allDuplicates")) {
            val name = "import-phone-$variant-$w-${lang.name.lowercase()}"
            val s = phone(name, w, 844, lang, if (variant == "long") ScreenFixtures.importState("long", policy = DuplicatePolicy.UPDATE) else ScreenFixtures.importState(variant))
            assertTrue(s.px.lines(0, s.px.w, 0, s.px.h, s::textInk).size > 8, "$name: the page draws text")
        }
        for (w in listOf(360, 390)) for (lang in langs) {
            phone("import-phone-importing-$w-${lang.name.lowercase()}", w, 844, lang, ScreenFixtures.importState("normal", importing = true))
        }
    }

    @Test
    fun the_empty_file_page_still_shows_a_whole_cancel_button() {
        for (lang in langs) {
            val name = "import-phone-empty-fill-${lang.name.lowercase()}"
            val s = phone(name, 390, 844, lang, ScreenFixtures.importState("empty"), texts = listOf(stringsFor(lang).common.cancel to Kind.BUTTON_LG))
            s.assertWhole("$name Cancel", stringsFor(lang).common.cancel, Kind.BUTTON_LG, y0 = s.px.h - 200)
        }
    }

    // ---- phone: AC33 nothing clipped, long fixtures ----------------------------------------------------------------------------

    @Test
    fun the_long_fixtures_are_whole_at_360_and_390_in_every_language() {
        for (w in listOf(360, 390)) for (lang in langs) {
            val g = stringsFor(lang).importIcs
            val name = "import-phone-long-whole-$w-${lang.name.lowercase()}"
            val s = phone(name, w, 1600, lang, ScreenFixtures.importState("long", policy = DuplicatePolicy.UPDATE), texts = longTexts(lang))
            s.assertWhole("$name top-bar title", g.title, Kind.H5, y1 = 160)
            s.assertWhole("$name file name", ScreenFixtures.IMPORT_LONG_FILE, Kind.LABEL, y0 = 100)
            s.assertWhole("$name preview title", "${ScreenFixtures.IMPORT_LONG_TITLE} 0", Kind.BODY_SM, y0 = 200)
            s.assertWhole("$name preview caption", g.previewCount.fill("shown" to 4, "total" to 1234), Kind.CAPTION)
            nothingTouchesTheEdges(s, name, w)
        }
    }

    private fun nothingTouchesTheEdges(s: Shot, name: String, wDp: Int) {
        val ink = s.px.lines(0, s.px.w, 0, s.px.h, s::textInk)
        assertTrue(ink.minOf { it.x0 } >= 2 * 16 - 4, "$name: text starts inside the 16dp padding (x=${ink.minOf { it.x0 }})")
        assertTrue(ink.maxOf { it.x1 } <= wDp * 2 - 2 * 16 + 4, "$name: text ends inside the 16dp padding (x=${ink.maxOf { it.x1 }})")
    }

    @Test
    fun the_footer_buttons_are_48dp_whole_and_share_the_row_at_both_widths() {
        for (w in listOf(360, 390)) for (lang in langs) {
            val g = stringsFor(lang).importIcs
            val name = "import-phone-footer-$w-${lang.name.lowercase()}"
            val label = g.importN.fill("n" to 1234)
            val s = phone(
                name, w, 844, lang, ScreenFixtures.importState("long", policy = DuplicatePolicy.UPDATE),
                texts = listOf(label to Kind.BUTTON_LG, stringsFor(lang).common.cancel to Kind.BUTTON_LG),
            )
            val fill = s.primaryFill()
            assertTrue(fill.height in 96..120, "$name: the primary is ${fill.height}px tall, expected 48dp")
            assertTrue(fill.x1 >= w * 2 - 2 * 16 - 4, "$name: the primary reaches the 16dp padding (right edge ${fill.x1})")
            val inner = s.px.lines(fill.x0 + 6, fill.x1 - 6, fill.y0 + 6, fill.y1 - 6, { x, y -> !s.px.near(x, y, primary, 12) })
            val measured = s.widths["BUTTON_LG|$label"]!!
            assertTrue(inner.isNotEmpty() && inner.sumOf { it.width } >= measured - 14 * inner.size, "$name: the primary label is whole: ${inner.map { it.width }} vs $measured")
            s.assertWhole("$name Cancel", stringsFor(lang).common.cancel, Kind.BUTTON_LG, 0, fill.x0, fill.y0 - 16, fill.y1 + 16)
        }
    }

    @Test
    fun under_skip_the_button_counts_what_will_be_written_not_the_whole_file() {
        for (lang in langs) {
            val g = stringsFor(lang).importIcs
            val name = "import-phone-skip-count-${lang.name.lowercase()}"
            val label = g.importN.fill("n" to 34)
            val s = phone(name, 390, 844, lang, ScreenFixtures.importState("long"), texts = listOf(label to Kind.BUTTON_LG, g.importN.fill("n" to 1234) to Kind.BUTTON_LG))
            val fill = s.primaryFill()
            val inner = s.px.lines(fill.x0 + 6, fill.x1 - 6, fill.y0 + 6, fill.y1 - 6, { x, y -> !s.px.near(x, y, primary, 12) })
            val one = s.widths["BUTTON_LG|$label"]!!
            val big = s.widths["BUTTON_LG|${g.importN.fill("n" to 1234)}"]!!
            assertTrue(big > one + 10, "the two labels differ in width")
            // 1200 of the 1234 events exist, so 34 are written: the label is the 34 one (one line, its own width), not the 1234 one.
            assertTrue(inner.size == 1 && abs(inner.single().width - one) <= 12, "$name: the label reads '$label' (${inner.map { it.width }} vs $one, 1234 would be $big)")
        }
    }

    @Test
    fun the_default_folder_has_its_own_note_location_sentence() {
        for (lang in langs) {
            val g = stringsFor(lang).importIcs
            val name = "import-phone-default-folder-${lang.name.lowercase()}"
            val s = phone(name, 390, 1200, lang, ScreenFixtures.importState("normal"), folder = null, texts = listOf(g.whereInfoDefault to Kind.BODY_SM))
            s.assertWhole("$name where-info", g.whereInfoDefault, Kind.BODY_SM)
        }
    }

    // ---- phone: touch targets (taps 20dp off the visible control must still hit) ----------------------------------------------------

    private class Taps {
        val actions = mutableListOf<ImportAction>()
        var changes = 0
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

    private fun phoneScene(state: ImportState, taps: Taps, insets: WindowInsets, wDp: Int = 390, hDp: Int = 844, lang: Lang = Lang.EN) =
        ImageComposeScene(width = wDp * 2, height = hDp * 2, density = Density(2f)) {
            CompositionLocalProvider(LocalStrings provides stringsFor(lang)) {
                MdCalendarTheme { PhoneImportScreen(state, "Documents/vault", { taps.actions += it }, { taps.changes++ }, insets) }
            }
        }

    @Test
    fun with_a_48dp_navigation_bar_the_primary_and_close_fire_exactly_once() {
        val taps = Taps()
        val scene = phoneScene(ScreenFixtures.importState("normal"), taps, WindowInsets(top = 24.dp, bottom = 48.dp))
        val px = Px(frames(scene))
        val fill = px.blobs(0, px.w, px.h / 2, px.h) { x, y -> px.near(x, y, primary, 2) }.filter { it.width >= 120 }.maxByOrNull { it.y1 }!!
        scene.tap(fill.cx, fill.cy)
        frames(scene, 3)
        assertEquals(listOf<ImportAction>(ImportAction.Confirm), taps.actions, "tapping the primary centre")
        taps.actions.clear()
        val ink = { x: Int, y: Int -> px.near(x, y, Triple(0x1E, 0x1D, 0x1B), 60) }
        val icon = px.lines(0, 140, 48, 200, ink).first()
        scene.tap(icon.cx + 40, icon.cy)
        frames(scene, 3)
        assertEquals(listOf<ImportAction>(ImportAction.Close), taps.actions, "tapping 20dp from the Close icon (44dp target)")
        scene.close()
    }

    @Test
    fun the_three_radio_rows_are_at_least_44dp_apart_and_each_whole_row_selects_its_policy() {
        val taps = Taps()
        val scene = phoneScene(ScreenFixtures.importState("normal"), taps, none, 360, 900)
        val px = Px(frames(scene))
        scene.close()
        val rings = px.blobs(0, 90, 400, px.h * 3 / 5) { x, y -> px.luma(x, y) < 190 }
            .filter { it.width in 32..42 && it.height in 32..42 }.sortedBy { it.cy }
        assertEquals(3, rings.size, "three radio dots (18dp rings) are drawn in the body: ${rings.map { it.cy }}")
        assertTrue(rings.zipWithNext { a, b -> b.cy - a.cy }.all { it >= 88 }, "each row is at least 44dp: ${rings.map { it.cy }}")
        val expected = listOf(DuplicatePolicy.SKIP, DuplicatePolicy.UPDATE, DuplicatePolicy.COPY)
        for ((ring, policy) in rings.zip(expected)) for (dy in listOf(-38, 38)) {
            val t = Taps()
            val sc = phoneScene(ScreenFixtures.importState("normal"), t, none, 360, 900)
            frames(sc)
            sc.tap(ring.cx + 200, ring.cy + dy)
            frames(sc, 3)
            sc.close()
            // dy of 19dp is inside a 44dp row but may be the neighbour's edge only when rows are closer than 38dp apart.
            assertEquals(listOf<ImportAction>(ImportAction.SetPolicy(policy)), t.actions, "tapping the label zone ${dy}px off the $policy row centre")
        }
    }

    // ---- phone: insets ---------------------------------------------------------------------------------------------------------------

    @Test
    fun the_footer_padding_follows_the_navigation_inset_16_24_48() {
        assertEquals(16.dp, eventFooterBottomPadding(0.dp))
        assertEquals(24.dp, eventFooterBottomPadding(24.dp))
        assertEquals(48.dp, eventFooterBottomPadding(48.dp))
    }

    @Test
    fun the_top_bar_text_starts_below_the_status_bar_and_the_page_clears_the_side_insets() {
        for (lang in langs) {
            val name = "import-inset-top-${lang.name.lowercase()}"
            val s = phone(name, 390, 844, lang, ScreenFixtures.importState("normal"), WindowInsets(left = 30.dp, top = 24.dp, right = 30.dp, bottom = 0.dp))
            val ink = s.px.lines(0, s.px.w, 0, s.px.h, s::textInk)
            assertTrue(ink.minOf { it.y0 } >= 48, "$name: first ink row ${ink.minOf { it.y0 }} is under the 24dp status bar")
            assertTrue(ink.minOf { it.x0 } >= 60, "$name: nothing starts inside the 30dp left inset (x=${ink.minOf { it.x0 }})")
            assertTrue(ink.maxOf { it.x1 } <= 780 - 60, "$name: nothing reaches into the 30dp right inset (x=${ink.maxOf { it.x1 }})")
        }
    }

    @Test
    fun the_primary_button_ends_exactly_above_the_navigation_bar_for_gesture_and_three_button_navigation() {
        for (lang in langs) for ((nav, pad) in listOf(16 to 16, 24 to 24, 48 to 48)) {
            val name = "import-inset-bottom-$nav-${lang.name.lowercase()}"
            val s = phone(name, 390, 844, lang, ScreenFixtures.importState("normal"), WindowInsets(bottom = nav.dp))
            val fill = s.primaryFill()
            assertTrue(abs(fill.y1 + 1 - (844 - pad) * 2) <= 3, "$name: bottom at ${fill.y1 + 1}px, expected ${(844 - pad) * 2}px")
            assertTrue(fill.height >= 96, "$name: the button stays 48dp tall (${fill.height}px)")
        }
    }

    // ---- desktop (d6) ------------------------------------------------------------------------------------------------------------------

    private fun accentBand(s: Shot): Int {
        val accent = Triple(0x97, 0x7A, 0x43)
        var best = 0
        for (y in 30..220) {
            var run = 0
            for (x in 0 until s.px.w) { if (s.px.near(x, y, accent, 3)) { run++; best = maxOf(best, run) } else run = 0 }
        }
        return best
    }

    @Test
    fun the_desktop_modal_is_880dp_wide_at_1280_and_792dp_at_840_with_an_accent_top_border() {
        for (lang in langs) for (variant in listOf("normal", "long")) {
            val big = desktop("import-desktop-$variant-1280x800-${lang.name.lowercase()}", 1280, 800, lang, ScreenFixtures.importState(variant))
            assertTrue(accentBand(big) in 1754..1766, "1280: the accent band is ${accentBand(big)} px wide, expected 1760 (880dp)")
            val small = desktop("import-desktop-$variant-840x480-${lang.name.lowercase()}", 840, 480, lang, ScreenFixtures.importState(variant))
            assertTrue(accentBand(small) in 1578..1590, "840: the accent band is ${accentBand(small)} px wide, expected 1584 (792dp)")
        }
    }

    @Test
    fun at_840_by_480_the_footer_buttons_and_the_header_close_stay_visible_and_whole() {
        for (lang in langs) {
            val g = stringsFor(lang).importIcs
            val label = g.importN.fill("n" to 1234)
            val name = "import-desktop-footer-840x480-${lang.name.lowercase()}"
            val s = desktop(name, 840, 480, lang, ScreenFixtures.importState("long", policy = DuplicatePolicy.UPDATE), listOf(label to Kind.BUTTON, stringsFor(lang).common.cancel to Kind.BUTTON))
            val fill = s.primaryFill(y0 = 0)
            assertTrue(fill.y1 < s.px.h - 8, "$name: the primary is inside the window (bottom ${fill.y1} of ${s.px.h})")
            assertTrue(fill.height in 70..90, "$name: Md button is 40dp tall (${fill.height}px)")
            val inner = s.px.lines(fill.x0 + 6, fill.x1 - 6, fill.y0 + 4, fill.y1 - 4, { x, y -> !s.px.near(x, y, primary, 12) })
            assertTrue(inner.sumOf { it.width } >= s.widths["BUTTON|$label"]!! - 14 * inner.size, "$name: the primary label is whole")
            s.assertWhole("$name Cancel", stringsFor(lang).common.cancel, Kind.BUTTON, 0, fill.x0, fill.y0 - 12, fill.y1 + 12)
        }
    }

    @Test
    fun the_desktop_table_cells_and_the_long_file_name_are_whole_at_1280_in_every_language() {
        for (lang in langs) {
            val g = stringsFor(lang).importIcs
            val name = "import-desktop-long-whole-1280-${lang.name.lowercase()}"
            val s = desktop(
                name, 1280, 800, lang, ScreenFixtures.importState("long", policy = DuplicatePolicy.UPDATE),
                listOf(ScreenFixtures.IMPORT_LONG_FILE to Kind.LABEL, g.previewCount.fill("shown" to 5, "total" to 1234) to Kind.CAPTION),
            )
            s.assertWhole("$name file name", ScreenFixtures.IMPORT_LONG_FILE, Kind.LABEL, x0 = 410, x1 = 2150, y0 = 140)
            s.assertWhole("$name preview caption", g.previewCount.fill("shown" to 5, "total" to 1234), Kind.CAPTION, x0 = 410, x1 = 2150, y0 = 140)
        }
    }
}
