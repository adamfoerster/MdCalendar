package com.adamfoerster.mdcalendar.core.designsystem

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf

val LocalMdColors = staticCompositionLocalOf { MdLightColors }
val LocalMdCategories = staticCompositionLocalOf { MdCategories() }
val LocalMdType = staticCompositionLocalOf<MdType> {
    mdTypography(
        MdFontFamilies(
            androidx.compose.ui.text.font.FontFamily.Serif,
            androidx.compose.ui.text.font.FontFamily.SansSerif,
            androidx.compose.ui.text.font.FontFamily.Monospace,
        ),
    )
}
val LocalMdSpacing = staticCompositionLocalOf { MdSpacing() }
val LocalMdRadii = staticCompositionLocalOf { MdRadii() }
val LocalMdBorders = staticCompositionLocalOf { MdBorders() }

/** The one way to read design tokens. No raw hex and no one-off dp in screens. */
object MdTheme {
    val colors: MdColors @Composable @ReadOnlyComposable get() = LocalMdColors.current
    val categories: MdCategories @Composable @ReadOnlyComposable get() = LocalMdCategories.current
    val type: MdType @Composable @ReadOnlyComposable get() = LocalMdType.current
    val spacing: MdSpacing @Composable @ReadOnlyComposable get() = LocalMdSpacing.current
    val radii: MdRadii @Composable @ReadOnlyComposable get() = LocalMdRadii.current
    val borders: MdBorders @Composable @ReadOnlyComposable get() = LocalMdBorders.current
}

/** Light theme only (the design has no dark scheme). Also feeds Material 3 so stock widgets match. */
@Composable
fun MdCalendarTheme(content: @Composable () -> Unit) {
    val colors = MdLightColors
    val radii = MdRadii()
    val families = rememberMdFontFamilies()
    val type = remember(families) { mdTypography(families) }
    val shapes = remember(radii) {
        Shapes(
            extraSmall = RoundedCornerShape(radii.xs),
            small = RoundedCornerShape(radii.sm),
            medium = RoundedCornerShape(radii.md),
            large = RoundedCornerShape(radii.md),
            extraLarge = RoundedCornerShape(radii.md),
        )
    }
    CompositionLocalProvider(
        LocalMdColors provides colors,
        LocalMdCategories provides remember { MdCategories() },
        LocalMdType provides type,
        LocalMdSpacing provides remember { MdSpacing() },
        LocalMdRadii provides radii,
        LocalMdBorders provides remember { MdBorders() },
    ) {
        MaterialTheme(
            colorScheme = remember { mdColorScheme(colors) },
            typography = remember(type) { type.toMaterial() },
            shapes = shapes,
            content = content,
        )
    }
}
