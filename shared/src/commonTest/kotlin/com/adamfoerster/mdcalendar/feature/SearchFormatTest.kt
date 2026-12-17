package com.adamfoerster.mdcalendar.feature

import com.adamfoerster.mdcalendar.core.domain.EventCategory
import com.adamfoerster.mdcalendar.core.i18n.Lang
import com.adamfoerster.mdcalendar.core.i18n.stringsFor
import com.adamfoerster.mdcalendar.feature.SearchFixtures.at
import com.adamfoerster.mdcalendar.feature.search.desktopSubtitle
import com.adamfoerster.mdcalendar.feature.search.parseQuery
import com.adamfoerster.mdcalendar.feature.search.phoneSubtitle
import com.adamfoerster.mdcalendar.feature.search.resultCaption
import com.adamfoerster.mdcalendar.feature.search.searchEvents
import kotlinx.datetime.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * AC11-13 (plan.md). Assumed API (`feature.search`, pure): `resultCaption(n: Int, strings: Strings)`,
 * `phoneSubtitle(event: CalendarEvent, today: LocalDate, strings: Strings)`,
 * `desktopSubtitle(hit: SearchHit, today: LocalDate, strings: Strings)` (the hit carries the snippet that decides about the location).
 */
class SearchFormatTest {
    private val en = stringsFor(Lang.EN)
    private val pt = stringsFor(Lang.PT)
    private val es = stringsFor(Lang.ES)
    private val today = SearchFixtures.today

    @Test
    fun the_caption_counts_results_in_every_language() {
        assertEquals("6 results in titles, places, notes and calendars", resultCaption(6, en))
        assertEquals("1 result in titles, places, notes and calendars", resultCaption(1, en))
        assertEquals("6 resultados em títulos, locais, notas e calendários", resultCaption(6, pt))
        assertEquals("6 resultados en títulos, lugares, notas y calendarios", resultCaption(6, es))
    }

    @Test
    fun the_phone_subtitle_says_today_a_weekday_then_the_time_and_the_calendar() {
        assertEquals("Hoje · 19:00 · Família", phoneSubtitle(SearchFixtures.a, today, pt))
        assertEquals("Qui · 15:00 · Trabalho", phoneSubtitle(SearchFixtures.b, today, pt))
        assertEquals("Sex · Dia inteiro · Família", phoneSubtitle(SearchFixtures.h, today, pt))
        assertEquals("Hoje · 10:30", phoneSubtitle(SearchFixtures.i, today, pt), "no calendar: nothing after the time")
        assertEquals("Thu · 15:00 · Work", phoneSubtitle(SearchFixtures.b, today, en))
        assertEquals("Jue · 15:00 · Trabajo", phoneSubtitle(SearchFixtures.b, today, es))
    }

    @Test
    fun the_phone_subtitle_names_tomorrow_and_yesterday() {
        val tomorrow = SearchFixtures.event("t", "T", at(12, 16, 9, 0), at(12, 16, 10, 0), EventCategory.WORK)
        val yesterday = SearchFixtures.event("y", "Y", at(12, 14, 9, 0), at(12, 14, 10, 0), EventCategory.WORK)
        assertEquals("Amanhã · 09:00 · Trabalho", phoneSubtitle(tomorrow, today, pt))
        assertEquals("Tomorrow · 09:00 · Work", phoneSubtitle(tomorrow, today, en))
        assertEquals("Ontem · 09:00 · Trabalho", phoneSubtitle(yesterday, today, pt))
        assertEquals("Yesterday · 09:00 · Work", phoneSubtitle(yesterday, today, en))
    }

    @Test
    fun an_event_in_another_year_shows_its_date_with_the_year() {
        val old = SearchFixtures.event(
            "o", "Velho", LocalDateTime(2025, 11, 12, 19, 0), LocalDateTime(2025, 11, 12, 20, 0), EventCategory.FAMILY,
        )
        assertEquals("12 nov 2025 · 19:00 · Família", phoneSubtitle(old, today, pt))
        assertEquals("Nov 12, 2025 · 19:00 · Family", phoneSubtitle(old, today, en))
    }

    @Test
    fun the_desktop_subtitle_has_the_long_weekday_the_range_the_calendar_and_the_place() {
        fun hit(id: String, query: String) = searchEvents(SearchFixtures.all, parseQuery(query), SearchFixtures.ptNames, SearchFixtures.now)
            .let { r -> (r.upcoming + r.past).single { it.event.id == id } }
        assertEquals("Hoje · 19:00 – 20:00 · Família · Escola · Sala 4", desktopSubtitle(hit("a", "reunião"), today, pt))
        assertEquals("Quinta · 15:00 – 16:00 · Trabalho", desktopSubtitle(hit("b", "reunião"), today, pt))
    }

    @Test
    fun the_desktop_subtitle_leaves_the_place_out_when_the_snippet_already_shows_it() {
        val r = searchEvents(SearchFixtures.all, parseQuery("sala"), SearchFixtures.ptNames, SearchFixtures.now)
        assertEquals("Hoje · 19:00 – 20:00 · Família", desktopSubtitle(r.upcoming.single(), today, pt))
    }
}
