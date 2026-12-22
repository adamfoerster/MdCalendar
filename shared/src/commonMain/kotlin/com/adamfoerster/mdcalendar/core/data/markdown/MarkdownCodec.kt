package com.adamfoerster.mdcalendar.core.data.markdown

import com.adamfoerster.mdcalendar.core.domain.CalendarEvent
import com.adamfoerster.mdcalendar.core.domain.EventCategory
import com.adamfoerster.mdcalendar.core.domain.Recurrence
import com.adamfoerster.mdcalendar.core.domain.datetime.minusDays
import com.adamfoerster.mdcalendar.core.domain.datetime.plusDays
import com.adamfoerster.mdcalendar.core.domain.datetime.plusHours
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime

/**
 * Event note <-> [CalendarEvent]. Vault format 2 (1.0.0), YAML frontmatter that Obsidian shows as properties:
 * ```
 * ---
 * start: 2026-12-15T09:00
 * end: 2026-12-15T10:30
 * location: "Sala 1"
 * category: work
 * ---
 * # Title
 *
 * Description in Markdown.
 * ```
 * All-day events: `start: 2026-12-25`, `allDay: true`, and `end` (the inclusive last day) only if it spans several days.
 * Keys the app does not know are kept verbatim in [CalendarEvent.extraFrontmatter]. Reading is lenient; notes written
 * by 0.4.0 and older (`- Início:` bullets, no frontmatter) are still read and are rewritten in format 2 when saved.
 */
object MarkdownCodec {
    private val KNOWN = setOf("start", "end", "allday", "location", "category", "rrule", "exdate")

    fun encode(event: CalendarEvent): String {
        val keys = mutableListOf<String>()
        val lines = mutableListOf<String>()
        fun put(key: String, line: String) { keys += key.lowercase(); lines += line }
        if (event.allDay) {
            put("start", "start: " + dateOnly(event.start.date))
            val last = event.end.date.minusDays(1)
            if (last > event.start.date) put("end", "end: " + dateOnly(last))
            put("allDay", "allDay: true")
        } else {
            put("start", "start: " + dateTime(event.start))
            put("end", "end: " + dateTime(event.end))
        }
        if (!event.location.isNullOrBlank()) put("location", "location: " + Frontmatter.quote(event.location.trim()))
        event.category?.let { put("category", "category: " + CategoryKeys.key(it)) }

        val rule = event.recurrence
        if (rule != null) {
            put("rrule", "rrule: " + RRuleCodec.encode(rule, event.start, event.allDay))
            if (event.exDates.isNotEmpty()) {
                put("exdate", "exdate: [" + event.exDates.sorted().joinToString(", ") { dateOnly(it) } + "]")
            }
        }

        var dropping = false
        for (line in event.extraFrontmatter) {
            val startsBlock = line.isNotEmpty() && !line.first().isWhitespace() && !line.startsWith("- ")
            if (startsBlock) dropping = Frontmatter.keyOf(line) in keys
            if (!dropping) lines += line
        }

        val sb = StringBuilder("---\n")
        lines.forEach { sb.append(it).append('\n') }
        sb.append("---\n# ").append(event.title.trim()).append('\n')
        if (!event.description.isNullOrBlank()) sb.append('\n').append(event.description.trim()).append('\n')
        return sb.toString()
    }

    fun decode(fileName: String, content: String): CalendarEvent? {
        val note = Frontmatter.split(content)
        val fm = note.frontmatter

        var start: LocalDateTime? = null
        var startDateOnly = false
        var end: LocalDateTime? = null
        var allDayFlag: Boolean? = null
        var location: String? = null
        var category: EventCategory? = null
        val extra = mutableListOf<String>()
        // Where the `rrule` / `exdate` blocks sit in [extra]: they stay there unless the rule can be expanded.
        var ruleAt = -1
        var exDatesAt = -1
        val blocks = mutableListOf<List<String>>()

        if (fm != null) {
            for (block in Frontmatter.blocks(fm)) {
                val first = block.first()
                val key = Frontmatter.keyOf(first)
                val single = block.dropLastWhile { it.isBlank() }.size == 1
                val value = Frontmatter.unquote(Frontmatter.rawValue(first))
                var ok = false
                if (key == "rrule" && single && ruleAt < 0) ruleAt = blocks.size
                if (key == "exdate" && exDatesAt < 0) exDatesAt = blocks.size
                if (key in KNOWN && single) when (key) {
                    "start" -> parseDate(value)?.let { if (start == null) { start = it.first; startDateOnly = it.second; ok = true } }
                    "end" -> parseDate(value)?.let { if (end == null) { end = it.first; ok = true } }
                    "allday" -> when (value.lowercase()) {
                        "true", "yes" -> { allDayFlag = true; ok = true }
                        "false", "no" -> { allDayFlag = false; ok = true }
                    }
                    "location" -> if (location == null) { location = value.trim().takeIf { it.isNotEmpty() }; ok = true }
                    "category" -> CategoryKeys.parse(value)?.let { if (category == null) { category = it; ok = true } }
                }
                blocks += if (!ok) block else block.takeLastWhile { it.isBlank() }
            }
        }

        var recurrence: Recurrence? = null
        var exDates = emptySet<LocalDate>()
        val begin = start
        if (begin != null && ruleAt >= 0) {
            val value = Frontmatter.unquote(Frontmatter.rawValue(blocks[ruleAt].first()))
            recurrence = RRuleCodec.parse(value, begin, allDayFlag ?: startDateOnly)
            if (recurrence != null) {
                blocks[ruleAt] = blocks[ruleAt].takeLastWhile { it.isBlank() }
                if (exDatesAt >= 0) {
                    parseDates(blocks[exDatesAt])?.let {
                        exDates = it
                        blocks[exDatesAt] = blocks[exDatesAt].takeLastWhile { line -> line.isBlank() }
                    }
                }
            }
        }
        blocks.forEach { extra += it }

        val s = start
        if (s == null) {
            val legacy = LegacyBulletFormat.decode(fileName, note.body.joinToString("\n")) ?: return null
            return legacy.copy(category = category, extraFrontmatter = extra)
        }

        val title = titleOf(note.body) ?: return null
        val allDay = allDayFlag ?: startDateOnly
        val e = end
        val (realStart, realEnd) = if (allDay) {
            val day = LocalDateTime(s.date, LocalTime(0, 0))
            day to if (e != null && e.date >= s.date) LocalDateTime(e.date.plusDays(1), LocalTime(0, 0)) else day.plusDays(1)
        } else {
            s to if (e != null && e >= s) e else s.plusHours(1)
        }
        val titleIndex = note.body.indexOfFirst { titleRegex.matches(it) }
        val description = note.body.drop(titleIndex + 1).joinToString("\n").trim().takeIf { it.isNotEmpty() }
        return CalendarEvent(
            id = idFromFile(fileName),
            title = title,
            start = realStart,
            end = realEnd,
            location = location,
            description = description,
            allDay = allDay,
            category = category,
            extraFrontmatter = extra,
            recurrence = recurrence,
            exDates = exDates,
        )
    }

    /** The dates of an `exdate` block: one value, a flow list or a block list. Null when any of them is not a date. */
    private fun parseDates(block: List<String>): Set<LocalDate>? {
        val inline = Frontmatter.rawValue(block.first()).removeSurrounding("[", "]")
        val items = inline.split(',') + block.drop(1).map { it.trim().removePrefix("-") }
        return items.map { Frontmatter.unquote(it.trim()) }.filter { it.isNotBlank() }
            .map { parseDate(it)?.first?.date ?: return null }
            .toSet()
    }

    /** `category` lines for `.ics` labels no [EventCategory] matches: the labels stay in the note, in the same key. */
    fun categoryLabelLines(labels: List<String>): List<String> = when (labels.size) {
        0 -> emptyList()
        1 -> listOf("category: " + Frontmatter.quote(labels.single()))
        else -> listOf("category: [" + labels.joinToString(", ") { Frontmatter.quote(it) } + "]")
    }

    private val titleRegex = Regex("""^#\s+(.+)$""")

    private fun titleOf(body: List<String>): String? =
        body.firstNotNullOfOrNull { titleRegex.find(it)?.groupValues?.get(1)?.trim() }?.takeIf { it.isNotEmpty() }

    private val dateRegex = Regex(
        """^(\d{4})-(\d{2})-(\d{2})(?:[T ](\d{2}):(\d{2})(?::\d{2}(?:\.\d+)?)?)?\s*(?:Z|[+-]\d{2}:?\d{2})?$""",
    )

    /** (wall-clock date time, date-only?). Any zone suffix is ignored. */
    private fun parseDate(raw: String): Pair<LocalDateTime, Boolean>? {
        val m = dateRegex.find(raw.trim()) ?: return null
        return runCatching {
            val date = LocalDate(m.groupValues[1].toInt(), m.groupValues[2].toInt(), m.groupValues[3].toInt())
            val hasTime = m.groupValues[4].isNotEmpty()
            val time = if (hasTime) LocalTime(m.groupValues[4].toInt(), m.groupValues[5].toInt()) else LocalTime(0, 0)
            LocalDateTime(date, time) to !hasTime
        }.getOrNull()
    }

    private fun dateOnly(d: LocalDate) = "%04d-%02d-%02d".format(d.year, d.monthNumber, d.dayOfMonth)

    private fun dateTime(dt: LocalDateTime) = dateOnly(dt.date) + "T%02d:%02d".format(dt.hour, dt.minute)

    /** O id vem depois do `__` do nome do arquivo (`<data>_<slug>__<id>.md`); versões antigas gravaram `.md.md`. */
    fun idFromFile(fileName: String): String {
        var base = fileName
        while (base.endsWith(".md")) base = base.removeSuffix(".md")
        return base.substringAfterLast("__")
    }

    /** Nome de arquivo seguro a partir do título + início. */
    fun fileNameFor(event: CalendarEvent): String {
        val slug = slugify(event.title)
        val d = "%04d-%02d-%02d".format(event.start.year, event.start.monthNumber, event.start.dayOfMonth)
        return "${d}_${slug}__${event.id}.md"
    }

    fun slugify(title: String): String {
        val ascii = title.lowercase()
            .replace("á", "a").replace("ã", "a").replace("â", "a").replace("à", "a")
            .replace("é", "e").replace("ê", "e").replace("í", "i").replace("ó", "o")
            .replace("ô", "o").replace("õ", "o").replace("ú", "u").replace("ç", "c")
            .replace(Regex("[^a-z0-9]+"), "-")
            .trim('-')
        return if (ascii.isEmpty()) "evento" else ascii.take(40)
    }
}
