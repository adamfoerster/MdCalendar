package com.adamfoerster.mdcalendar.core.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import com.adamfoerster.mdcalendar.core.designsystem.CategoryColors
import com.adamfoerster.mdcalendar.core.designsystem.CategoryTone
import com.adamfoerster.mdcalendar.core.designsystem.MdTheme
import com.adamfoerster.mdcalendar.core.domain.EventCategory

/** The design tone (colour) of a category. */
fun EventCategory.tone(): CategoryTone = when (this) {
    EventCategory.WORK -> CategoryTone.WORK
    EventCategory.FAMILY -> CategoryTone.FAMILY
    EventCategory.STUDY -> CategoryTone.STUDY
    EventCategory.PERSONAL -> CategoryTone.PERSONAL
}

/** The colours of a category; an uncategorised event (null) is drawn in neutral ink. */
@Composable
@ReadOnlyComposable
fun categoryColors(category: EventCategory?): CategoryColors =
    if (category == null) {
        CategoryColors(color = MdTheme.colors.textMuted, soft = MdTheme.colors.surfaceSunken, onSoft = MdTheme.colors.text)
    } else {
        MdTheme.categories[category.tone()]
    }
