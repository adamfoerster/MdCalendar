package com.adamfoerster.mdcalendar.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import com.adamfoerster.mdcalendar.core.designsystem.MdTheme
import com.adamfoerster.mdcalendar.core.designsystem.components.MdProgress
import com.adamfoerster.mdcalendar.core.i18n.Lang
import com.adamfoerster.mdcalendar.core.i18n.fill
import com.adamfoerster.mdcalendar.core.i18n.stringsFor
import com.adamfoerster.mdcalendar.feature.importics.DesktopImportModal
import com.adamfoerster.mdcalendar.feature.importics.ImportState
import org.jetbrains.skia.Bitmap
import kotlin.test.Test
import kotlin.test.assertTrue

/** The progress strip (reading, saving, failing) on phone and desktop, and the import mid-queue. */
class ProgressScreenshotTest {
    private val t = stringsFor(Lang.PT).progress

    private fun strip(name: String, width: Int, text: String, done: Int, total: Int) =
        renderPng(name, width, 80) {
            Box(Modifier.fillMaxSize().background(MdTheme.colors.surface)) { MdProgress(text, done, total) }
        }

    private fun Bitmap.differences(other: Bitmap): Int {
        var n = 0
        for (y in 0 until height) for (x in 0 until width) if (getColor(x, y) != other.getColor(x, y)) n++
        return n
    }

    private fun check(form: String, width: Int) {
        val blank = renderPng("progress-blank-$form", width, 80) {
            Box(Modifier.fillMaxSize().background(MdTheme.colors.surface))
        }
        val reading = t.readingCount.fill("done" to 120, "total" to 3000)
        val saving = t.savingCount.fill("done" to 12, "total" to 340)
        for ((name, image) in listOf(
            "reading" to strip("progress-reading-$form", width, reading, 120, 3000),
            "saving" to strip("progress-saving-$form", width, saving, 12, 340),
            "failing" to strip("progress-failing-$form", width, t.writeFailing, 0, 0),
        )) {
            assertTrue(image.differences(blank) > 200, "$name $form drew nothing")
        }
        // The same words with more done draw a different bar.
        val early = strip("progress-early-$form", width, reading, 100, 3000)
        val late = strip("progress-late-$form", width, reading, 2900, 3000)
        assertTrue(early.differences(late) > 100, "the bar does not move on $form")
    }

    @Test
    fun the_strip_renders_on_the_phone() = check("phone", 390)

    @Test
    fun the_strip_renders_on_the_desktop() = check("desktop", 1040)

    @Test
    fun the_import_modal_shows_how_far_the_queueing_is() {
        val session = ScreenFixtures.importState("normal", importing = true).session!!
        fun render(written: Int) = renderPng("import-mid-queue-$written", 1280, 800) {
            DesktopImportModal(ImportState(session.copy(written = written)), "Documents/vault", {}, {})
        }
        assertTrue(render(1).differences(render(2)) > 0, "the footer ignores how many were queued")
    }
}
