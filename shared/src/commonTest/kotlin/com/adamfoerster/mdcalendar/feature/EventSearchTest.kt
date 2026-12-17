package com.adamfoerster.mdcalendar.feature

import com.adamfoerster.mdcalendar.core.domain.EventCategory
import com.adamfoerster.mdcalendar.feature.SearchFixtures.at
import com.adamfoerster.mdcalendar.feature.search.SearchHit
import com.adamfoerster.mdcalendar.feature.search.SearchResults
import com.adamfoerster.mdcalendar.feature.search.foldForSearch
import com.adamfoerster.mdcalendar.feature.search.parseQuery
import com.adamfoerster.mdcalendar.feature.search.searchEvents
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

/**
 * AC1-5 (plan.md). Assumed API (`feature.search`, pure): `foldForSearch(String): String`, `parseQuery(String): List<String>`,
 * `searchEvents(events, terms, categoryNames: Map<EventCategory, String>, now: LocalDateTime): SearchResults`,
 * `SearchResults(upcoming: List<SearchHit>, past: List<SearchHit>, counts: Map<EventCategory, Int>, total: Int)`,
 * `SearchHit(event, titleRanges: List<IntRange>, snippet: SearchSnippet?)`, `SearchSnippet(field, text, ranges: List<IntRange>)`
 * where `field.name` is "LOCATION" or "NOTE".
 */
class EventSearchTest {
    private fun search(query: String, names: Map<EventCategory, String> = SearchFixtures.ptNames) =
        searchEvents(SearchFixtures.all, parseQuery(query), names, SearchFixtures.now)

    private fun List<SearchHit>.ids() = map { it.event.id }

    private fun SearchResults.hit(id: String): SearchHit = (upcoming + past).single { it.event.id == id }

    // ---- fold ----

    @Test
    fun folds_case_and_latin_diacritics() {
        assertEquals("reuniao ce", foldForSearch("ReUNIÃO çÉ"))
        assertEquals("ano", foldForSearch("Año"))
        assertEquals("aaaaaa", foldForSearch("àáâãäå"))
        assertEquals("eeee iiii", foldForSearch("èéêë ìíîï"))
        assertEquals("ooooo uuuu yy", foldForSearch("òóôõö ÙÚÛÜ ýÿ"))
    }

    @Test
    fun leaves_other_characters_unchanged() {
        assertEquals("3º bimestre · 2027 -", foldForSearch("3º Bimestre · 2027 -"))
    }

    @Test
    fun fold_keeps_the_length_so_indices_stay_aligned() {
        for (s in listOf("", "ReUNIÃO çÉ", "İ", "ß", "Ǻ😀x", "ÀÉÎÕÜ Año")) {
            assertEquals(s.length, foldForSearch(s).length, "length of '$s'")
        }
    }

    // ---- parseQuery ----

    @Test
    fun parses_a_query_into_folded_distinct_terms_in_order() {
        assertEquals(listOf("reuniao", "pais"), parseQuery("  Reunião   PAIS "))
        assertEquals(listOf("reuniao", "pais"), parseQuery("reuniao Pais REUNIÃO"))
        assertEquals(listOf("na"), parseQuery("na"))
    }

    @Test
    fun a_query_under_two_characters_has_no_terms() {
        assertEquals(emptyList(), parseQuery("r"))
        assertEquals(emptyList(), parseQuery("   "))
        assertEquals(emptyList(), parseQuery(""))
        assertEquals(emptyList(), parseQuery("  r  "))
    }

    // ---- grouping and counts ----

    @Test
    fun reuniao_splits_into_upcoming_soonest_first_and_past_latest_first() {
        for (q in listOf("reunião", "REUNIAO")) {
            val r = search(q)
            assertEquals(listOf("a", "b", "c"), r.upcoming.ids(), q)
            assertEquals(listOf("d", "e", "f"), r.past.ids(), q)
            assertEquals(mapOf(EventCategory.WORK to 3, EventCategory.FAMILY to 3), r.counts, q)
            assertEquals(6, r.total, q)
        }
    }

    @Test
    fun several_words_must_all_match() {
        val r = search("reuniao pais")
        assertEquals(listOf("a", "c"), r.upcoming.ids())
        assertEquals(listOf("f"), r.past.ids())
        assertEquals(3, r.total)
    }

    @Test
    fun matches_the_calendar_name_in_the_given_language() {
        val pt = search("trabalho")
        assertEquals(listOf("b"), pt.upcoming.ids())
        assertEquals(listOf("g", "d", "e"), pt.past.ids())
        for (id in listOf("b", "g", "d", "e")) assertNull(pt.hit(id).snippet, "category hits have no snippet: $id")

        val en = search("family", SearchFixtures.enNames)
        assertEquals(listOf("a", "c", "h"), en.upcoming.ids(), "the all-day Natal ends tomorrow 00:00: upcoming")
        assertEquals(listOf("f"), en.past.ids())
        assertEquals(0, search("family").total, "PT names do not contain 'family'")
    }

    @Test
    fun a_query_without_hits_is_empty() {
        val r = search("xyz")
        assertEquals(0, r.total)
        assertEquals(emptyList(), r.upcoming)
        assertEquals(emptyList(), r.past)
        assertEquals(emptyMap(), r.counts)
    }

    @Test
    fun an_uncategorised_hit_counts_only_in_the_total() {
        val r = search("remoto")
        assertEquals(emptyList(), r.upcoming.ids())
        assertEquals(listOf("i"), r.past.ids(), "ended at 11:30, before 12:00")
        assertEquals(emptyMap(), r.counts)
        assertEquals(1, r.total)
    }

    @Test
    fun an_event_ending_exactly_now_is_past_and_one_still_running_is_upcoming() {
        val ended = SearchFixtures.event("z1", "Zeta um", at(12, 15, 11, 0), at(12, 15, 12, 0))
        val running = SearchFixtures.event("z2", "Zeta dois", at(12, 15, 11, 30), at(12, 15, 12, 30))
        val r = searchEvents(listOf(ended, running), parseQuery("zeta"), SearchFixtures.ptNames, SearchFixtures.now)
        assertEquals(listOf("z2"), r.upcoming.ids())
        assertEquals(listOf("z1"), r.past.ids())
    }

    @Test
    fun ties_on_the_start_are_ordered_by_folded_title_then_id() {
        val start = at(12, 20, 9, 0)
        val end = at(12, 20, 10, 0)
        val events = listOf(
            SearchFixtures.event("m2", "Zeta", start, end),
            SearchFixtures.event("m1", "Zeta", start, end),
            SearchFixtures.event("m3", "Árvore zeta", start, end),
            SearchFixtures.event("m4", "Beta zeta", start, end),
        )
        val r = searchEvents(events, parseQuery("zeta"), emptyMap(), SearchFixtures.now)
        assertEquals(listOf("m3", "m4", "m1", "m2"), r.upcoming.ids())
    }

    // ---- ranges and snippets ----

    @Test
    fun title_ranges_point_at_the_original_accented_text() {
        val a = search("reunião").hit("a")
        assertEquals(listOf(0..6), a.titleRanges)
        assertNull(a.snippet, "every term is in the title")
        assertEquals(listOf(0..6, 11..14), search("reuniao pais").hit("a").titleRanges)
        assertEquals(listOf(19..24), search("escola").hit("a").titleRanges)
        assertEquals(listOf(20..25), search("escola").hit("c").titleRanges)
    }

    @Test
    fun overlapping_and_adjacent_ranges_are_merged() {
        assertEquals(listOf(0..3), searchEvents(listOf(SearchFixtures.a), parseQuery("re reun"), emptyMap(), SearchFixtures.now).upcoming.single().titleRanges)
        assertEquals(listOf(0..6), searchEvents(listOf(SearchFixtures.a), parseQuery("reu niao"), emptyMap(), SearchFixtures.now).upcoming.single().titleRanges)
    }

    @Test
    fun a_note_hit_gets_a_two_word_snippet_with_ellipses() {
        val c = search("reunião").hit("c")
        assertEquals(emptyList(), c.titleRanges)
        val s = assertNotNull(c.snippet)
        assertEquals("NOTE", s.field.name)
        assertEquals("…depois da reunião de encerramento…", s.text)
        assertEquals(listOf(11..17), s.ranges)
    }

    @Test
    fun the_snippet_starts_at_the_beginning_without_a_leading_ellipsis() {
        val s = assertNotNull(search("reuniao pais").hit("c").snippet)
        assertEquals("NOTE", s.field.name)
        assertEquals("Encontro de pais depois da…", s.text)
        assertEquals(listOf(12..15), s.ranges)
    }

    @Test
    fun a_location_hit_shows_the_place_whole_when_it_is_short() {
        val a = search("sala").hit("a")
        assertEquals(emptyList(), a.titleRanges)
        val s = assertNotNull(a.snippet)
        assertEquals("LOCATION", s.field.name)
        assertEquals("Escola · Sala 4", s.text)
        assertEquals(listOf(9..12), s.ranges)
        val remote = assertNotNull(search("remoto").hit("i").snippet)
        assertEquals("LOCATION", remote.field.name)
        assertEquals("Remoto", remote.text)
        assertEquals(listOf(0..5), remote.ranges)
    }

    @Test
    fun there_is_no_snippet_when_the_title_holds_every_term() {
        val r = search("escola")
        assertNull(r.hit("a").snippet, "the place also says Escola, but the title already has it")
        assertNull(r.hit("c").snippet)
    }

    @Test
    fun whitespace_runs_in_a_note_collapse_to_one_space() {
        val e = SearchFixtures.event("w", "Zzz", at(12, 20, 9, 0), at(12, 20, 10, 0), description = "alpha\n\n  beta   gamma")
        val s = assertNotNull(searchEvents(listOf(e), parseQuery("beta"), emptyMap(), SearchFixtures.now).upcoming.single().snippet)
        assertEquals("alpha beta gamma", s.text)
        assertEquals(listOf(6..9), s.ranges)
    }

    @Test
    fun location_is_preferred_over_the_note_for_the_snippet() {
        val e = SearchFixtures.event("l", "Zzz", at(12, 20, 9, 0), at(12, 20, 10, 0), location = "Sala 4", description = "a sala grande")
        val s = assertNotNull(searchEvents(listOf(e), parseQuery("sala"), emptyMap(), SearchFixtures.now).upcoming.single().snippet)
        assertEquals("LOCATION", s.field.name)
        assertEquals("Sala 4", s.text)
    }
}
