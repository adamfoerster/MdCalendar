package com.adamfoerster.mdcalendar.screens

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.sp
import com.adamfoerster.mdcalendar.core.designsystem.MdTheme
import com.adamfoerster.mdcalendar.core.i18n.Lang
import org.jetbrains.skia.Bitmap
import kotlin.math.abs

/**
 * Pixel measuring for the search screens (same idea as `ImportScreenshotTest`, shared by the two search test classes).
 * Each text is laid out alone with [rememberTextMeasurer] at the style the plan names, then the page must hold a run of consecutive
 * left-aligned ink lines whose widths add up to it within +-12% (weights and a 13sp/14sp difference stay inside; a clipped or
 * ellipsized text does not). No production test tags. If a width check fails only because of the style, adjust [SKind] here.
 */
internal fun Int.inkRgb() = Triple((this shr 16) and 0xFF, (this shr 8) and 0xFF, this and 0xFF)

internal enum class SKind { FIELD, FIELD_LG, TITLE, SUB, SNIPPET, CAPTION, HINT, PLACEHOLDER_TITLE, PLACEHOLDER_BODY }

@Composable
internal fun styleOf(kind: SKind): TextStyle = when (kind) {
    SKind.FIELD -> MdTheme.type.body
    SKind.FIELD_LG -> MdTheme.type.bodyLg
    SKind.TITLE -> MdTheme.type.body.copy(fontSize = 15.sp, fontWeight = FontWeight.W500)
    SKind.SUB -> MdTheme.type.bodySm
    SKind.SNIPPET -> MdTheme.type.bodySm
    SKind.CAPTION -> MdTheme.type.caption
    SKind.HINT -> MdTheme.type.caption
    SKind.PLACEHOLDER_TITLE -> MdTheme.type.h5
    SKind.PLACEHOLDER_BODY -> MdTheme.type.bodySm
}

internal class InkPalette(
    val text: Int = 0, val textMuted: Int = 0, val accentText: Int = 0, val accent: Int = 0, val primary: Int = 0,
    val onPrimary: Int = 0, val selected: Int = 0, val border: Int = 0, val surface: Int = 0, val bg: Int = 0, val warningSoft: Int = 0,
)

internal class InkBox(val x0: Int, val x1: Int, val y0: Int, val y1: Int) {
    val width get() = x1 - x0 + 1
    val height get() = y1 - y0 + 1
    val cx get() = (x0 + x1) / 2
    val cy get() = (y0 + y1) / 2
}

internal class InkPx(bmp: Bitmap) {
    val w = bmp.width
    val h = bmp.height
    private val a = IntArray(w * h).also { for (y in 0 until h) for (x in 0 until w) it[y * w + x] = bmp.getColor(x, y) }

    fun near(x: Int, y: Int, c: Triple<Int, Int, Int>, tol: Int = 3): Boolean {
        if (x !in 0 until w || y !in 0 until h) return false
        val p = a[y * w + x]
        return abs(((p shr 16) and 0xFF) - c.first) <= tol && abs(((p shr 8) and 0xFF) - c.second) <= tol && abs((p and 0xFF) - c.third) <= tol
    }

    fun count(c: Triple<Int, Int, Int>, x0: Int = 0, x1: Int = w, y0: Int = 0, y1: Int = h, tol: Int = 3): Int {
        var n = 0
        for (y in maxOf(0, y0) until minOf(h, y1)) for (x in maxOf(0, x0) until minOf(w, x1)) if (near(x, y, c, tol)) n++
        return n
    }

    fun lines(x0: Int, x1: Int, y0: Int, y1: Int, ink: (Int, Int) -> Boolean, gap: Int = 16): List<InkBox> {
        val xa = maxOf(0, x0); val xb = minOf(w, x1); val ya = maxOf(0, y0); val yb = minOf(h, y1)
        val rowInk = BooleanArray(maxOf(0, yb - ya)) { r -> (xa until xb).any { x -> ink(x, ya + r) } }
        val out = mutableListOf<InkBox>()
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
                out += InkBox(cx0, cx1, ty0, ty1)
                c = cEnd + 1
            }
            r = end + 1
        }
        return out
    }

    /** 4-connected blobs of pixels satisfying [pred]. */
    fun blobs(x0: Int, x1: Int, y0: Int, y1: Int, pred: (Int, Int) -> Boolean): List<InkBox> {
        val xa = maxOf(0, x0); val xb = minOf(w, x1); val ya = maxOf(0, y0); val yb = minOf(h, y1)
        val seen = BooleanArray(w * h)
        val out = mutableListOf<InkBox>()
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
            out += InkBox(bx0, bx1, by0, by1)
        }
        return out
    }
}

internal class InkShot(val px: InkPx, val widths: Map<String, Int>, val pal: InkPalette) {
    fun textInk(x: Int, y: Int) = listOf(pal.text, pal.textMuted, pal.accentText).any { px.near(x, y, it.inkRgb(), 30) }

    fun lines(x0: Int = 0, x1: Int = px.w, y0: Int = 0, y1: Int = px.h) = px.lines(x0, x1, y0, y1, this::textInk)

    /** A run of consecutive left-aligned ink lines whose widths add up to [text] measured on one line (within 12%). */
    fun assertWhole(
        what: String, text: String, kind: SKind, x0: Int = 0, x1: Int = px.w, y0: Int = 0, y1: Int = px.h, maxLines: Int = 8,
    ) {
        val measured = requireNotNull(widths["$kind|$text"]) { "'$text' was not measured" }
        val all = lines(x0, x1, y0, y1)
        for (first in all) {
            val column = all.filter { abs(it.x0 - first.x0) <= 6 && it.y0 >= first.y0 }.sortedBy { it.y0 }
            var sum = 0
            for ((i, l) in column.withIndex()) {
                if (i + 1 > maxLines) break
                if (i > 0 && l.y0 - column[i - 1].y1 > 3 * first.height) break
                sum += l.width
                if (sum >= measured * 0.88 - 4 * (i + 1) && sum <= measured * 1.12 + 8 * (i + 1)) return
            }
        }
        throw AssertionError("$what: no whole '$text' ($measured px measured over one line); lines were ${all.sortedWith(compareBy({ it.y0 }, { it.x0 })).take(14).map { "w${it.width}@${it.x0},${it.y0}-${it.y1}" }}")
    }
}

/** Renders [content] to `<name>.png` and measures every `(text, kind)` of [texts] in the same composition. */
internal fun inkShot(
    name: String, wDp: Int, hDp: Int, lang: Lang, texts: List<Pair<String, SKind>> = emptyList(), content: @Composable () -> Unit,
): InkShot {
    val widths = HashMap<String, Int>()
    var pal = InkPalette()
    val bmp = renderPng(name, wDp, hDp, lang = lang) {
        val c = MdTheme.colors
        pal = InkPalette(
            c.text.toArgb(), c.textMuted.toArgb(), c.accentText.toArgb(), c.accent.toArgb(), c.primary.toArgb(), c.onPrimary.toArgb(),
            c.selected.toArgb(), c.border.toArgb(), c.surface.toArgb(), c.bg.toArgb(), c.warningSoft.toArgb(),
        )
        val tm = rememberTextMeasurer()
        for ((t, k) in texts) widths["$k|$t"] = tm.measure(t, styleOf(k)).size.width
        content()
    }
    return InkShot(InkPx(bmp), widths, pal)
}
