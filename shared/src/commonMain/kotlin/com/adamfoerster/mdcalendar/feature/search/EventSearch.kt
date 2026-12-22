package com.adamfoerster.mdcalendar.feature.search

import com.adamfoerster.mdcalendar.core.domain.CalendarEvent
import com.adamfoerster.mdcalendar.core.domain.EventCategory
import com.adamfoerster.mdcalendar.core.domain.nearestOccurrence
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime

/** Fewer characters than this in the whole query: nothing is searched. */
const val MIN_QUERY_LENGTH = 2

/** Words kept on each side of the first hit in a snippet. */
private const val SNIPPET_CONTEXT_WORDS = 2
private const val ELLIPSIS = "…"
private val WHITESPACE = Regex("\\s+")

/** Where a snippet comes from. */
enum class SnippetField { LOCATION, NOTE }

/** A piece of the place or note that holds a hit; [ranges] index into [text] (ellipsis included). */
data class SearchSnippet(val field: SnippetField, val text: String, val ranges: List<IntRange>)

/** One result: the event, the hits in its title (indices into the original title) and an excerpt when the hit is elsewhere. */
data class SearchHit(val event: CalendarEvent, val titleRanges: List<IntRange>, val snippet: SearchSnippet?)

/**
 * [upcoming] has not ended yet (soonest first); [past] has (latest first). [counts] has only the categories with a hit.
 * [today] is the day the split was made on, which the rows need to say "Today" or "Tomorrow".
 */
data class SearchResults(
    val upcoming: List<SearchHit> = emptyList(),
    val past: List<SearchHit> = emptyList(),
    val counts: Map<EventCategory, Int> = emptyMap(),
    val total: Int = 0,
    val today: LocalDate = LocalDate(1970, 1, 1),
)

/**
 * Lower-cases and removes Latin diacritics, one character to one character, so an index in the result is an index in [text].
 * Anything else is left alone.
 */
fun foldForSearch(text: String): String {
    val out = CharArray(text.length)
    for (i in text.indices) out[i] = foldChar(text[i].lowercaseChar())
    return out.concatToString()
}

private fun foldChar(c: Char): Char = when (c) {
    in "àáâãäå" -> 'a'
    'ç' -> 'c'
    in "èéêë" -> 'e'
    in "ìíîï" -> 'i'
    'ñ' -> 'n'
    in "òóôõö" -> 'o'
    in "ùúûü" -> 'u'
    in "ýÿ" -> 'y'
    else -> c
}

/** The folded, distinct words of [raw] in order; empty while the trimmed query is under [MIN_QUERY_LENGTH] characters. */
fun parseQuery(raw: String): List<String> {
    val text = raw.trim()
    if (text.length < MIN_QUERY_LENGTH) return emptyList()
    return text.split(WHITESPACE).map(::foldForSearch).filter { it.isNotBlank() }.distinct()
}

/**
 * The events in which every one of [terms] is part of the title, place, note or calendar name (in [categoryNames]),
 * split by [now] into upcoming (not ended) and past.
 */
fun searchEvents(
    events: List<CalendarEvent>,
    terms: List<String>,
    categoryNames: Map<EventCategory, String>,
    now: LocalDateTime,
): SearchResults {
    if (terms.isEmpty()) return SearchResults(today = now.date)
    // One row per series: its next date that has not ended, else its last one.
    val rows = events.mapNotNull { if (it.recurrence != null && it.occurrence == null) nearestOccurrence(it, now) else it }
    val hits = rows.mapNotNull { event ->
        val title = foldForSearch(event.title)
        val place = event.location?.let(::foldForSearch)
        val note = event.description?.let(::foldForSearch)
        val calendar = event.category?.let { categoryNames[it] }?.let(::foldForSearch)
        val fields = listOfNotNull(title, place, note, calendar)
        if (terms.all { term -> fields.any { term in it } }) hit(event, title, terms) else null
    }
    val upcoming = hits.filter { it.event.end > now }
        .sortedWith(compareBy<SearchHit> { it.event.start }.then(tieBreak))
    val past = hits.filter { it.event.end <= now }
        .sortedWith(compareByDescending<SearchHit> { it.event.start }.then(tieBreak))
    val counts = EventCategory.entries
        .associateWith { category -> hits.count { it.event.category == category } }
        .filterValues { it > 0 }
    return SearchResults(upcoming, past, counts, hits.size, now.date)
}

private val tieBreak: Comparator<SearchHit> =
    compareBy<SearchHit> { foldForSearch(it.event.title) }.thenBy { it.event.id }

private fun hit(event: CalendarEvent, foldedTitle: String, terms: List<String>): SearchHit {
    val missing = terms.filter { it !in foldedTitle }
    val snippet = if (missing.isEmpty()) null else snippetOf(event, missing, terms)
    return SearchHit(event, rangesOf(foldedTitle, terms), snippet)
}

/** Every occurrence of every term, sorted, with overlapping and adjacent ranges merged. */
private fun rangesOf(folded: String, terms: List<String>): List<IntRange> {
    val found = mutableListOf<IntRange>()
    for (term in terms) {
        var at = folded.indexOf(term)
        while (at >= 0) {
            found += at until at + term.length
            at = folded.indexOf(term, at + 1)
        }
    }
    val merged = mutableListOf<IntRange>()
    for (range in found.sortedBy { it.first }) {
        val last = merged.lastOrNull()
        if (last != null && range.first <= last.last + 1) {
            merged[merged.lastIndex] = last.first..maxOf(last.last, range.last)
        } else {
            merged += range
        }
    }
    return merged
}

/** The place, else the note: the first one that holds a term the title lacks, cut around its earliest such hit. */
private fun snippetOf(event: CalendarEvent, missing: List<String>, terms: List<String>): SearchSnippet? {
    val sources = listOf(SnippetField.LOCATION to event.location, SnippetField.NOTE to event.description)
    for ((field, raw) in sources) {
        val words = raw?.trim()?.split(WHITESPACE)?.filter { it.isNotEmpty() } ?: continue
        val collapsed = words.joinToString(" ")
        val folded = foldForSearch(collapsed)
        val first = missing.map { folded.indexOf(it) }.filter { it >= 0 }.minOrNull() ?: continue
        val starts = words.runningFold(0) { at, word -> at + word.length + 1 }
        val hitWord = starts.indexOfLast { it <= first }.coerceIn(0, words.lastIndex)
        val from = maxOf(0, hitWord - SNIPPET_CONTEXT_WORDS)
        val to = minOf(words.lastIndex, hitWord + SNIPPET_CONTEXT_WORDS)
        val text = (if (from > 0) ELLIPSIS else "") + words.subList(from, to + 1).joinToString(" ") +
            (if (to < words.lastIndex) ELLIPSIS else "")
        return SearchSnippet(field, text, rangesOf(foldForSearch(text), terms))
    }
    return null
}
