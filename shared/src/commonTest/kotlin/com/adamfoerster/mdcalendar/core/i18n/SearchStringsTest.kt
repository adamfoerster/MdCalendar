package com.adamfoerster.mdcalendar.core.i18n

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

/**
 * AC27 (plan.md). Assumed API: `Strings.search: SearchStrings` with `placeholder, clear, filterLabel, all, resultsN, resultsOne, upcoming, past,
 * notePrefix, placePrefix, tomorrow, yesterday, emptyTitle, emptyBody, noResultsTitle, noResultsBody, hintNavigate, hintOpen, hintClose`;
 * `shell.comingSoonTitle` and `shell.searchComingSoonBody` are gone (that part is checked in `SearchSourceRulesTest`, the compiler does the rest).
 */
class SearchStringsTest {
    private val en = stringsFor(Lang.EN).search
    private val pt = stringsFor(Lang.PT).search
    private val es = stringsFor(Lang.ES).search

    private fun all(s: SearchStrings) = listOf(
        s.placeholder, s.clear, s.filterLabel, s.all, s.resultsN, s.resultsOne, s.upcoming, s.past, s.notePrefix, s.placePrefix,
        s.tomorrow, s.yesterday, s.emptyTitle, s.emptyBody, s.noResultsTitle, s.noResultsBody, s.hintNavigate, s.hintOpen, s.hintClose,
    )

    @Test
    fun every_search_string_is_filled_in_every_language() {
        for ((lang, s) in listOf("EN" to en, "PT" to pt, "ES" to es)) {
            all(s).forEachIndexed { i, v -> assertTrue(v.isNotBlank(), "$lang search string #$i is blank") }
        }
    }

    @Test
    fun the_count_and_query_placeholders_are_kept() {
        for ((lang, s) in listOf("EN" to en, "PT" to pt, "ES" to es)) {
            assertTrue("{n}" in s.resultsN, "$lang resultsN keeps {n}")
            assertTrue("{query}" in s.noResultsBody, "$lang noResultsBody keeps {query}")
        }
        val placeholder = Regex("""\{(\w+)}""")
        fun keys(t: String) = placeholder.findAll(t).map { it.value }.toSet()
        val english = all(en)
        for (other in listOf(pt, es)) {
            all(other).forEachIndexed { i, v -> assertEquals(keys(english[i]), keys(v), "placeholders of string #$i") }
        }
    }

    @Test
    fun english_literals() {
        assertEquals("{n} results in titles, places, notes and calendars", en.resultsN)
        assertEquals("1 result in titles, places, notes and calendars", en.resultsOne)
        assertEquals("Upcoming", en.upcoming)
        assertEquals("Past", en.past)
        assertEquals("Tomorrow", en.tomorrow)
        assertEquals("Yesterday", en.yesterday)
    }

    @Test
    fun portuguese_and_spanish_are_translated() {
        assertEquals("{n} resultados em títulos, locais, notas e calendários", pt.resultsN)
        assertEquals("{n} resultados en títulos, lugares, notas y calendarios", es.resultsN)
        assertEquals("Amanhã", pt.tomorrow)
        assertEquals("Ontem", pt.yesterday)
        assertEquals("Mañana", es.tomorrow)
        assertEquals("Ayer", es.yesterday)
        assertNotEquals(en.upcoming, pt.upcoming)
        assertNotEquals(en.emptyTitle, pt.emptyTitle)
        assertNotEquals(en.emptyTitle, es.emptyTitle)
        assertNotEquals(en.noResultsTitle, pt.noResultsTitle)
        assertNotEquals(en.hintClose, pt.hintClose)
    }

    @Test
    fun the_empty_results_text_fills_the_typed_query() {
        assertTrue("xyz" in en.noResultsBody.fill("query" to "xyz"))
        assertTrue("xyz" in pt.noResultsBody.fill("query" to "xyz"))
        assertTrue("xyz" in es.noResultsBody.fill("query" to "xyz"))
    }
}
