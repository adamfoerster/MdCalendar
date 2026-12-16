package com.adamfoerster.mdcalendar.core.designsystem

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/** Event categories of the design. Always show one with a word, never colour alone. */
enum class CategoryTone { WORK, FAMILY, STUDY, PERSONAL }

/** `--c` / `--cs` / `--cf` of a `.c-*` class. */
@Immutable
data class CategoryColors(val color: Color, val soft: Color, val onSoft: Color)

@Immutable
class MdCategories {
    private val work = CategoryColors(Color(0xFF1D4231), Color(0xFFE2E8DE), Color(0xFF1D4231))
    private val family = CategoryColors(Color(0xFF977A43), Color(0xFFF3E6C9), Color(0xFF7A4F0E))
    private val study = CategoryColors(Color(0xFF2B4A74), Color(0xFFE0E6EF), Color(0xFF2B4A74))
    private val personal = CategoryColors(Color(0xFF6A2131), Color(0xFFF0E1E1), Color(0xFF6A2131))

    operator fun get(tone: CategoryTone): CategoryColors = when (tone) {
        CategoryTone.WORK -> work
        CategoryTone.FAMILY -> family
        CategoryTone.STUDY -> study
        CategoryTone.PERSONAL -> personal
    }
}
