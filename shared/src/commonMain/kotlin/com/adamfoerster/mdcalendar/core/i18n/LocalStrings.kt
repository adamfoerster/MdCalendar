package com.adamfoerster.mdcalendar.core.i18n

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.staticCompositionLocalOf

val LocalStrings: ProvidableCompositionLocal<Strings> = staticCompositionLocalOf { EnglishStrings }

/** Shorthand: `strings.common.today` inside any composable. */
val strings: Strings
    @Composable get() = LocalStrings.current
