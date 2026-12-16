package com.adamfoerster.mdcalendar.core.i18n

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class StringsTest {
    private val all = Lang.entries.map { it to stringsFor(it) }

    @Test
    fun `every language has 12 months and 7 weekdays`() {
        all.forEach { (lang, s) ->
            assertEquals(12, s.common.months.size, "$lang months")
            assertEquals(7, s.common.weekdaysShort.size, "$lang weekdays")
        }
    }

    @Test
    fun `a system tag maps to a supported language, English by default`() {
        assertEquals(Lang.PT, langFromTag("pt-BR"))
        assertEquals(Lang.ES, langFromTag("es"))
        assertEquals(Lang.EN, langFromTag("fr"))
        assertEquals(Lang.EN, langFromTag(null))
    }

    @Test
    fun `the user's choice wins over the system language`() {
        assertEquals(Lang.ES, resolveLang(Lang.ES, "pt"))
        assertEquals(Lang.PT, resolveLang(null, "pt"))
    }

    @Test
    fun `fill replaces every placeholder`() {
        assertEquals("1 de Dezembro de 2026", "{d} de {m} de {y}".fill("d" to 1, "m" to "Dezembro", "y" to 2026))
    }

    @Test
    fun `every language keeps the placeholders of the English text`() {
        val placeholder = Regex("""\{(\w+)}""")
        fun keys(text: String) = placeholder.findAll(text).map { it.value }.toSet()
        val en = EnglishStrings
        val pairs = listOf<(Strings) -> String>(
            { it.common.monthTitlePattern }, { it.common.fullDatePattern }, { it.calendar.weekOf },
            { it.calendar.imported }, { it.onboarding.folderChosen }, { it.settings.folderBody }, { it.settings.version },
        )
        all.forEach { (lang, s) -> pairs.forEach { get -> assertEquals(keys(get(en)), keys(get(s)), "$lang ${get(en)}") } }
    }

    @Test
    fun `no language is a copy of English`() {
        assertNotEquals(EnglishStrings, PortugueseStrings)
        assertNotEquals(EnglishStrings, SpanishStrings)
        assertTrue(PortugueseStrings.shell.tabMonth != EnglishStrings.shell.tabMonth)
    }

    @Test
    fun `dates are formatted per language`() {
        val date = kotlinx.datetime.LocalDate(2026, 12, 5)
        assertEquals("December 05, 2026", DateFormats.fullDate(EnglishStrings.common, date))
        assertEquals("05 de Dezembro de 2026", DateFormats.fullDate(PortugueseStrings.common, date))
        assertEquals("Dezembro de 2026", DateFormats.monthTitle(PortugueseStrings.common, 2026, 12))
        // 2026-12-05 is a Saturday.
        assertEquals("Sáb", DateFormats.dayOfWeekShort(PortugueseStrings.common, date))
    }

    @Test
    fun every_shell_string_is_filled_in_all_languages() {
        all.forEach { (lang, s) ->
            val t = s.shell
            listOf(
                t.tabMonth, t.tabWeek, t.tabDay, t.tabSearch, t.viewsLabel, t.viewLabel, t.newEvent, t.importIcs,
                t.settings, t.vault, t.defaultFolder, t.searchTitle, t.searchPlaceholder, t.comingSoonTitle,
                t.searchComingSoonBody,
            ).forEachIndexed { i, v -> assertTrue(v.isNotBlank(), "$lang shell string #$i is blank") }
        }
    }

    @Test
    fun search_tab_is_translated() {
        assertEquals("Search", EnglishStrings.shell.tabSearch)
        assertEquals("Buscar", PortugueseStrings.shell.tabSearch)
        assertEquals("Buscar", SpanishStrings.shell.tabSearch)
    }

    @Test
    fun category_strings_are_translated() {
        fun names(s: Strings) = listOf(s.category.label, s.category.none, s.category.work, s.category.family, s.category.study, s.category.personal)
        assertEquals(listOf("Category", "No category", "Work", "Family", "Study", "Personal"), names(EnglishStrings))
        assertEquals(listOf("Categoria", "Sem categoria", "Trabalho", "Família", "Estudo", "Pessoal"), names(PortugueseStrings))
        assertEquals(listOf("Categoría", "Sin categoría", "Trabajo", "Familia", "Estudio", "Personal"), names(SpanishStrings))
    }

    @Test
    fun category_strings_resolve_per_category() {
        val c = EnglishStrings.category
        assertEquals(
            listOf("Work", "Family", "Study", "Personal"),
            com.adamfoerster.mdcalendar.core.domain.EventCategory.entries.map { c.of(it) },
        )
    }

    @Test
    fun month_screen_lists_have_the_right_sizes_in_every_language() {
        all.forEach { (lang, s) ->
            assertEquals(7, s.common.weekdaysNarrow.size, "$lang weekdaysNarrow")
            assertEquals(7, s.common.weekdaysLong.size, "$lang weekdaysLong")
            assertEquals(12, s.common.monthsInSentence.size, "$lang monthsInSentence")
        }
    }

    @Test
    fun month_screen_patterns_keep_the_english_placeholders() {
        val placeholder = Regex("""\{(\w+)}""")
        fun keys(text: String) = placeholder.findAll(text).map { it.value }.toSet()
        val get = listOf<(Strings) -> String>(
            { it.common.dayHeadingPattern }, { it.calendar.moreEvents }, { it.calendar.eventCount },
        )
        all.forEach { (lang, s) -> get.forEach { g -> assertEquals(keys(g(EnglishStrings)), keys(g(s)), "$lang ${g(s)}") } }
        assertEquals(setOf("{weekday}", "{month}", "{day}"), keys(EnglishStrings.common.dayHeadingPattern))
        assertEquals(setOf("{n}"), keys(EnglishStrings.calendar.moreEvents))
    }

    @Test
    fun month_screen_texts_are_filled_in_every_language() {
        all.forEach { (lang, s) ->
            assertTrue(s.calendar.eventCountOne.isNotBlank(), "$lang eventCountOne")
            assertTrue(s.calendar.calendarsHeading.isNotBlank(), "$lang calendarsHeading")
        }
        assertEquals("1 event", EnglishStrings.calendar.eventCountOne)
        assertEquals("+{n} mais", PortugueseStrings.calendar.moreEvents)
        assertEquals("Calendarios", SpanishStrings.calendar.calendarsHeading)
    }

    @Test
    fun day_heading_is_localized_without_zero_padding() {
        val d = kotlinx.datetime.LocalDate(2026, 12, 15)
        assertEquals("Tuesday, December 15", DateFormats.dayHeading(EnglishStrings.common, d))
        assertEquals("Terça, 15 de dezembro", DateFormats.dayHeading(PortugueseStrings.common, d))
        assertEquals("Martes, 15 de diciembre", DateFormats.dayHeading(SpanishStrings.common, d))
        assertEquals("Sábado, 5 de dezembro", DateFormats.dayHeading(PortugueseStrings.common, kotlinx.datetime.LocalDate(2026, 12, 5)))
    }

    @Test
    fun weekday_labels_rotate_to_the_first_day_of_the_week() {
        assertEquals(
            listOf("D", "S", "T", "Q", "Q", "S", "S"),
            DateFormats.weekdayLabels(PortugueseStrings.common.weekdaysNarrow, kotlinx.datetime.DayOfWeek.SUNDAY),
        )
        assertEquals(
            listOf("S", "T", "Q", "Q", "S", "S", "D"),
            DateFormats.weekdayLabels(PortugueseStrings.common.weekdaysNarrow, kotlinx.datetime.DayOfWeek.MONDAY),
        )
    }
}
