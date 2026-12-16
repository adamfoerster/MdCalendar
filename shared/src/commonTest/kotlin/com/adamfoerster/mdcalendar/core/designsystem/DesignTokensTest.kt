package com.adamfoerster.mdcalendar.core.designsystem

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.adamfoerster.mdcalendar.core.presentation.tone
import kotlin.test.Test
import kotlin.test.assertEquals

class DesignTokensTest {
    private val scheme = mdColorScheme(MdLightColors)

    @Test
    fun maps_design_colours_to_the_material_scheme() {
        assertEquals(Color(0xFF1D4231), scheme.primary)
        assertEquals(Color(0xFFFCFAF5), scheme.onPrimary)
        assertEquals(Color(0xFF1B2840), scheme.secondary)
        assertEquals(Color(0xFF977A43), scheme.tertiary)
        assertEquals(Color(0xFFEFE8DA), scheme.background)
        assertEquals(Color(0xFFF7F2E8), scheme.surface)
        assertEquals(Color(0xFF1E1D1B), scheme.onSurface)
        assertEquals(Color(0xFFE4DAC6), scheme.surfaceVariant)
        assertEquals(Color(0xFF5F574B), scheme.onSurfaceVariant)
        assertEquals(Color(0xFFE2E8DE), scheme.primaryContainer)
        assertEquals(Color(0xFF8B8170), scheme.outline)
        assertEquals(Color(0xFFD5CCBC), scheme.outlineVariant)
        assertEquals(Color(0xFFA02D22), scheme.error)
        assertEquals(Color(0xFFF4DFDA), scheme.errorContainer)
    }

    @Test
    fun category_colours_match_the_design() {
        val cats = MdCategories()
        fun check(tone: CategoryTone, c: Long, soft: Long, on: Long) {
            val got = cats[tone]
            assertEquals(Color(0xFF000000 or c), got.color, "$tone color")
            assertEquals(Color(0xFF000000 or soft), got.soft, "$tone soft")
            assertEquals(Color(0xFF000000 or on), got.onSoft, "$tone onSoft")
        }
        check(CategoryTone.WORK, 0x1D4231, 0xE2E8DE, 0x1D4231)
        check(CategoryTone.FAMILY, 0x977A43, 0xF3E6C9, 0x7A4F0E)
        check(CategoryTone.STUDY, 0x2B4A74, 0xE0E6EF, 0x2B4A74)
        check(CategoryTone.PERSONAL, 0x6A2131, 0xF0E1E1, 0x6A2131)
    }

    @Test
    fun spacing_radii_and_borders_match_the_design() {
        val s = MdSpacing()
        assertEquals(listOf(2.dp, 4.dp, 8.dp, 12.dp, 16.dp, 24.dp, 32.dp, 48.dp, 64.dp),
            listOf(s.s0_5, s.s1, s.s2, s.s3, s.s4, s.s5, s.s6, s.s7, s.s8))
        val r = MdRadii()
        assertEquals(listOf(2.dp, 3.dp, 4.dp), listOf(r.xs, r.sm, r.md))
        val b = MdBorders()
        assertEquals(listOf(1.dp, 2.dp), listOf(b.hairline, b.rule))
    }

    @Test
    fun type_styles_use_the_right_family_size_and_weight() {
        val t = mdTypography(MdFontFamilies(FontFamily.Serif, FontFamily.SansSerif, FontFamily.Monospace))
        assertEquals(26.sp, t.h2.fontSize)
        assertEquals(32.sp, t.h2.lineHeight)
        assertEquals(FontWeight.W400, t.h2.fontWeight)
        assertEquals(FontFamily.Serif, t.h2.fontFamily)
        assertEquals(19.sp, t.h4.fontSize)
        assertEquals(26.sp, t.h4.lineHeight)
        assertEquals(FontWeight.W500, t.h4.fontWeight)
        assertEquals(FontFamily.Serif, t.h4.fontFamily)
        assertEquals(16.sp, t.body.fontSize)
        assertEquals(24.sp, t.body.lineHeight)
        assertEquals(FontWeight.W400, t.body.fontWeight)
        assertEquals(FontFamily.SansSerif, t.body.fontFamily)
        assertEquals(11.sp, t.overline.fontSize)
        assertEquals(16.sp, t.overline.lineHeight)
        assertEquals(FontWeight.W600, t.overline.fontWeight)
        assertEquals(0.12.em, t.overline.letterSpacing)
        assertEquals(FontFamily.SansSerif, t.overline.fontFamily)
        assertEquals(13.sp, t.mono.fontSize)
        assertEquals(20.sp, t.mono.lineHeight)
        assertEquals(FontFamily.Monospace, t.mono.fontFamily)
    }

    @Test
    fun event_categories_map_to_the_design_tones() {
        assertEquals(
            listOf(CategoryTone.WORK, CategoryTone.FAMILY, CategoryTone.STUDY, CategoryTone.PERSONAL),
            com.adamfoerster.mdcalendar.core.domain.EventCategory.entries.map { it.tone() },
        )
    }
}
