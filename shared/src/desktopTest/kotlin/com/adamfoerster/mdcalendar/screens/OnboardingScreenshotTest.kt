package com.adamfoerster.mdcalendar.screens

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.adamfoerster.mdcalendar.core.designsystem.MdLightColors
import com.adamfoerster.mdcalendar.core.i18n.Lang
import com.adamfoerster.mdcalendar.feature.onboarding.ImportStatus
import com.adamfoerster.mdcalendar.feature.onboarding.NoteCount
import com.adamfoerster.mdcalendar.feature.onboarding.OnboardingFolder
import com.adamfoerster.mdcalendar.feature.onboarding.OnboardingScreen
import com.adamfoerster.mdcalendar.feature.onboarding.OnboardingState
import com.adamfoerster.mdcalendar.core.presentation.FormFactor
import org.jetbrains.skia.Bitmap
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class OnboardingScreenshotTest {
    private val step1 = OnboardingState()
    private fun step2(
        folder: OnboardingFolder = OnboardingFolder.Chosen("Documents/vault"),
        notes: NoteCount? = NoteCount.Found(142),
        import: ImportStatus = ImportStatus.Idle,
    ) = OnboardingState(step = 2, folder = folder, notes = notes, import = import)

    @Composable
    private fun Screen(state: OnboardingState, form: FormFactor) =
        OnboardingScreen(state = state, formFactor = form, onAction = {}, onPickFolder = {}, onPickIcs = {})

    private fun phone(name: String, state: OnboardingState, lang: Lang = Lang.PT) =
        renderPng(name, 390, 844, lang = lang) { Screen(state, FormFactor.PHONE) }

    private fun desktop(name: String, state: OnboardingState) =
        renderPng(name, 1280, 800) { Screen(state, FormFactor.DESKTOP) }

    private fun Color.matches(p: Int): Boolean {
        val c = toArgb()
        return abs(((c shr 16) and 0xFF) - ((p shr 16) and 0xFF)) <= 2 &&
            abs(((c shr 8) and 0xFF) - ((p shr 8) and 0xFF)) <= 2 &&
            abs((c and 0xFF) - (p and 0xFF)) <= 2
    }

    private fun Bitmap.assertPixel(x: Int, y: Int, expected: Color, what: String) {
        assertTrue(expected.matches(getColor(x, y)), "$what at ($x,$y): expected ${expected.toArgb().toUInt().toString(16)} got ${getColor(x, y).toUInt().toString(16)}")
    }

    private fun Bitmap.count(c: Color, xs: IntRange, ys: IntRange): Int {
        var n = 0
        for (y in ys) for (x in xs) if (c.matches(getColor(x, y))) n++
        return n
    }

    private val colors = MdLightColors

    // Density 2: coordinates are pixels (dp x 2).
    @Test
    fun phone_step1_renders_in_three_languages_without_a_footer_button() {
        val pt = phone("onb-step1-phone", step1)
        phone("onb-step1-phone-en", step1, Lang.EN)
        phone("onb-step1-phone-es", step1, Lang.ES)
        assertEquals(780, pt.width); assertEquals(1688, pt.height)
        assertEquals(0, pt.count(colors.primary, 0..779, 1568..1687), "no primary button in bottom 120px")
    }

    @Test
    fun desktop_step1_has_inverse_left_panel_and_plain_right_panel() {
        val img = desktop("onb-step1-desktop", step1)
        assertEquals(2560, img.width); assertEquals(1600, img.height)
        img.assertPixel(1000, 400, colors.surfaceInverse, "left panel")
        img.assertPixel(1060, 400, colors.bg, "right panel")
    }

    @Test
    fun step_bar_second_segment_is_border_on_step1_and_accent_on_step2() {
        val right = 390..770
        val top = 0..240
        val s1 = phone("onb-step1-bar-check", step1)
        assertTrue(s1.count(colors.border, right, top) > 0, "step 1: border segment present")
        assertEquals(0, s1.count(colors.accent, right, top), "step 1: no accent in 2nd segment")
        val s2 = phone("onb-step2-bar-check", step2())
        assertTrue(s2.count(colors.accent, right, top) > 0, "step 2: accent segment present")
    }

    @Test
    fun phone_step2_found_shows_success_alert_and_primary_footer_button() {
        val img = phone("onb-step2-found-phone", step2())
        assertTrue(img.count(colors.successSoft, 0..779, 0..1687) > 2000, "success alert background")
        assertTrue(img.count(colors.primary, 100..680, 1440..1687) > 2000, "footer primary button")
    }

    @Test
    fun phone_step2_other_states_render() {
        phone("onb-step2-empty-phone", step2(notes = NoteCount.Found(0)))
        phone("onb-step2-unreadable-phone", step2(notes = NoteCount.Unreadable))
        phone("onb-step2-appfolder-phone", step2(OnboardingFolder.AppFolder, null))
        val imported = phone("onb-step2-imported-phone", step2(import = ImportStatus.Imported(12)))
        phone("onb-step2-importerror-phone", step2(import = ImportStatus.Failed))
        assertTrue(imported.count(colors.primary, 100..680, 1440..1687) > 2000, "Concluir primary button")
    }

    @Test
    fun desktop_step2_renders_found_and_imported() {
        val found = desktop("onb-step2-found-desktop", step2())
        desktop("onb-step2-imported-desktop", step2(import = ImportStatus.Imported(12)))
        found.assertPixel(1000, 400, colors.surfaceInverse, "left panel")
        assertTrue(found.count(colors.successSoft, 1060..2559, 0..1599) > 2000, "success alert on right panel")
    }

    private fun Bitmap.diff(o: Bitmap): Int {
        var n = 0
        for (y in 0 until height) for (x in 0 until width) if (getColor(x, y) != o.getColor(x, y)) n++
        return n
    }

    private val counting = OnboardingState(counting = true)
    private val folderError = OnboardingState(folderError = true)

    @Test
    fun phone_counting_dims_the_cards_and_adds_text() {
        val idle = phone("onb-step1-idle-ref-phone", step1, Lang.EN)
        val busy = phone("onb-counting-phone", counting, Lang.EN)
        phone("onb-counting-phone-pt", counting, Lang.PT)
        phone("onb-counting-phone-es", counting, Lang.ES)
        assertTrue(idle.diff(busy) > 5000, "counting must visibly differ from idle (dimmed cards + text)")
    }

    @Test
    fun desktop_counting_dims_the_cards_and_adds_text() {
        val idle = desktop("onb-step1-idle-ref-desktop", step1)
        val busy = desktop("onb-counting-desktop", counting)
        assertTrue(idle.diff(busy) > 5000, "counting must visibly differ from idle")
    }

    @Test
    fun phone_folder_error_shows_an_error_alert_on_step1() {
        val idle = phone("onb-step1-noerr-phone", step1, Lang.EN)
        val err = phone("onb-folder-error-phone", folderError, Lang.EN)
        phone("onb-folder-error-phone-pt", folderError, Lang.PT)
        phone("onb-folder-error-phone-es", folderError, Lang.ES)
        assertEquals(0, idle.count(colors.errorSoft, 0..779, 0..1687), "no error alert without the error")
        assertTrue(err.count(colors.errorSoft, 0..779, 0..1687) > 2000, "error alert background")
    }

    @Test
    fun desktop_folder_error_shows_an_error_alert_on_step1() {
        val err = desktop("onb-folder-error-desktop", folderError)
        assertTrue(err.count(colors.errorSoft, 1060..2559, 0..1599) > 2000, "error alert on right panel")
    }
}
