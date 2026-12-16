package com.adamfoerster.mdcalendar.core.designsystem

import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.adamfoerster.mdcalendar.resources.Res
import com.adamfoerster.mdcalendar.resources.ibm_plex_mono_regular
import com.adamfoerster.mdcalendar.resources.ibm_plex_sans_medium
import com.adamfoerster.mdcalendar.resources.ibm_plex_sans_regular
import com.adamfoerster.mdcalendar.resources.ibm_plex_sans_semibold
import com.adamfoerster.mdcalendar.resources.newsreader_medium
import com.adamfoerster.mdcalendar.resources.newsreader_regular
import org.jetbrains.compose.resources.Font

@Immutable
data class MdFontFamilies(val serif: FontFamily, val sans: FontFamily, val mono: FontFamily)

/**
 * The type styles of the design. h6, overline and wordmark are uppercase in the design: the caller
 * applies `.uppercase()` to the text (a [TextStyle] cannot do it).
 */
@Immutable
data class MdType(
    val display: TextStyle,
    val h1: TextStyle,
    val h2: TextStyle,
    val h3: TextStyle,
    val h4: TextStyle,
    val h5: TextStyle,
    val h6: TextStyle,
    val bodyLg: TextStyle,
    val body: TextStyle,
    val bodySm: TextStyle,
    val caption: TextStyle,
    val label: TextStyle,
    val button: TextStyle,
    val overline: TextStyle,
    val mono: TextStyle,
    val wordmark: TextStyle,
)

fun mdTypography(f: MdFontFamilies): MdType {
    fun style(family: FontFamily, size: Int, line: Int, weight: FontWeight, spacing: androidx.compose.ui.unit.TextUnit = 0.em) =
        TextStyle(fontFamily = family, fontSize = size.sp, lineHeight = line.sp, fontWeight = weight, letterSpacing = spacing)
    return MdType(
        display = style(f.serif, 44, 48, FontWeight.W400, (-0.015).em),
        h1 = style(f.serif, 34, 40, FontWeight.W400, (-0.01).em),
        h2 = style(f.serif, 26, 32, FontWeight.W400, (-0.005).em),
        h3 = style(f.serif, 24, 30, FontWeight.W500),
        h4 = style(f.serif, 19, 26, FontWeight.W500),
        h5 = style(f.sans, 16, 24, FontWeight.W600),
        h6 = style(f.sans, 12, 16, FontWeight.W600, 0.08.em),
        bodyLg = style(f.sans, 18, 28, FontWeight.W400),
        body = style(f.sans, 16, 24, FontWeight.W400),
        bodySm = style(f.sans, 14, 20, FontWeight.W400),
        caption = style(f.sans, 12, 16, FontWeight.W400, 0.01.em),
        label = style(f.sans, 14, 20, FontWeight.W500, 0.005.em),
        button = style(f.sans, 15, 20, FontWeight.W500, 0.01.em),
        overline = style(f.sans, 11, 16, FontWeight.W600, 0.12.em),
        mono = style(f.mono, 13, 20, FontWeight.W400, 0.02.em),
        wordmark = style(f.serif, 18, 20, FontWeight.W400, 0.14.em),
    )
}

/** Maps the design styles onto Material 3 typography so stock widgets use the bundled fonts. */
fun MdType.toMaterial(): Typography = Typography(
    displayLarge = display, displayMedium = h1, displaySmall = h2,
    headlineLarge = h1, headlineMedium = h2, headlineSmall = h3,
    titleLarge = h4, titleMedium = h5, titleSmall = label,
    bodyLarge = body, bodyMedium = bodySm, bodySmall = caption,
    labelLarge = button, labelMedium = label, labelSmall = overline,
)

/** Newsreader (serif), IBM Plex Sans and IBM Plex Mono, bundled as compose resources (SIL OFL). */
@Composable
fun rememberMdFontFamilies(): MdFontFamilies {
    val newsreaderRegular = Font(Res.font.newsreader_regular, FontWeight.W400)
    val newsreaderMedium = Font(Res.font.newsreader_medium, FontWeight.W500)
    val sansRegular = Font(Res.font.ibm_plex_sans_regular, FontWeight.W400)
    val sansMedium = Font(Res.font.ibm_plex_sans_medium, FontWeight.W500)
    val sansSemiBold = Font(Res.font.ibm_plex_sans_semibold, FontWeight.W600)
    val monoRegular = Font(Res.font.ibm_plex_mono_regular, FontWeight.W400)
    return remember(
        newsreaderRegular, newsreaderMedium, sansRegular, sansMedium, sansSemiBold, monoRegular,
    ) {
        MdFontFamilies(
            serif = FontFamily(newsreaderRegular, newsreaderMedium),
            sans = FontFamily(sansRegular, sansMedium, sansSemiBold),
            mono = FontFamily(monoRegular),
        )
    }
}
