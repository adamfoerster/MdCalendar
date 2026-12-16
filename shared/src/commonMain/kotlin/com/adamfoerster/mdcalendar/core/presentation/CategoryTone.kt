package com.adamfoerster.mdcalendar.core.presentation

import com.adamfoerster.mdcalendar.core.designsystem.CategoryTone
import com.adamfoerster.mdcalendar.core.domain.EventCategory

/** The design tone (colour) of a category. */
fun EventCategory.tone(): CategoryTone = when (this) {
    EventCategory.WORK -> CategoryTone.WORK
    EventCategory.FAMILY -> CategoryTone.FAMILY
    EventCategory.STUDY -> CategoryTone.STUDY
    EventCategory.PERSONAL -> CategoryTone.PERSONAL
}
