package com.adamfoerster.mdcalendar.core.data.markdown

import com.adamfoerster.mdcalendar.core.domain.CalendarEvent
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import com.adamfoerster.mdcalendar.core.domain.datetime.plusDays
import com.adamfoerster.mdcalendar.core.domain.datetime.plusHours

/**
 * Serializa eventos para o formato Markdown legível e parseia de volta.
 *
 * Formato:
 * ```
 * # Título do evento
 *
 * - Início: 2026-12-15 09:00
 * - Fim: 2026-12-15 10:00
 * - Dia inteiro: Sim
 * - Local: Sala 1
 *
 * Descrição livre em Markdown.
 * ```
 */
object MarkdownCodec {

    private const val START_PREFIX = "- Início: "
    private const val END_PREFIX = "- Fim: "
    private const val ALLDAY_PREFIX = "- Dia inteiro: "
    private const val LOCATION_PREFIX = "- Local: "

    fun encode(event: CalendarEvent): String {
        val sb = StringBuilder()
        sb.appendLine("# ${event.title.trim()}")
        sb.appendLine()
        sb.appendLine(START_PREFIX + formatDateTime(event.start))
        sb.appendLine(END_PREFIX + formatDateTime(event.end))
        if (event.allDay) sb.appendLine(ALLDAY_PREFIX + "Sim")
        if (!event.location.isNullOrBlank()) sb.appendLine(LOCATION_PREFIX + event.location.trim())
        if (!event.description.isNullOrBlank()) {
            sb.appendLine()
            sb.appendLine(event.description.trim())
            sb.appendLine()
        }
        return sb.toString()
    }

    fun decode(fileName: String, content: String): CalendarEvent? {
        val title = Regex("""^#\s+(.+)$""", RegexOption.MULTILINE).find(content)
            ?.groupValues?.get(1)?.trim().orEmpty()
        if (title.isEmpty()) return null

        val start = parseDateTimeField(content, START_PREFIX) ?: return null
        val end = parseDateTimeField(content, END_PREFIX) ?: start
        val allDay = content.contains(ALLDAY_PREFIX + "Sim")
        val location = Regex("""(?m)^- Local:\s*(.+)$""")
            .find(content)?.groupValues?.get(1)?.trim()?.takeIf { it.isNotEmpty() }
        val description = descriptionOf(content)

        val fallbackEnd = if (allDay) start.plusDays(1) else start.plusHours(1)
        return CalendarEvent(
            id = idFromFile(fileName),
            title = title,
            start = start,
            end = if (end < start) fallbackEnd else end,
            location = location,
            description = description,
            allDay = allDay,
        )
    }

    /** Tudo o que vem depois do título e do bloco de metadados (`- Início:`, `- Fim:`, …). */
    private fun descriptionOf(content: String): String? {
        val lines = content.lines()
        val titleIndex = lines.indexOfFirst { Regex("""^#\s+.+$""").matches(it) }
        if (titleIndex < 0) return null
        val metadata = listOf(START_PREFIX, END_PREFIX, ALLDAY_PREFIX, LOCATION_PREFIX)
        var i = titleIndex + 1
        while (i < lines.size && (lines[i].isBlank() || metadata.any { lines[i].startsWith(it) })) i++
        return lines.drop(i).joinToString("\n").trim().takeIf { it.isNotEmpty() }
    }

    private fun parseDateTimeField(content: String, prefix: String): LocalDateTime? {
        val line = content.lines().firstOrNull { it.startsWith(prefix) } ?: return null
        val raw = line.removePrefix(prefix).trim()
        // yyyy-MM-dd HH:mm  |  yyyy-MM-ddTTHH:mm  |  yyyy-MM-dd
        val regex = Regex("""(\d{4})-(\d{2})-(\d{2})(?:[T ](\d{2}):(\d{2}))?""")
        val m = regex.find(raw) ?: return null
        val date = LocalDate(m.groupValues[1].toInt(), m.groupValues[2].toInt(), m.groupValues[3].toInt())
        val hour = m.groupValues[4].toIntOrNull() ?: 0
        val minute = m.groupValues[5].toIntOrNull() ?: 0
        return LocalDateTime(date, kotlinx.datetime.LocalTime(hour, minute))
    }

    private fun formatDateTime(dateTime: LocalDateTime): String {
        val d = "%04d-%02d-%02d".format(dateTime.year, dateTime.monthNumber, dateTime.dayOfMonth)
        return "$d %02d:%02d".format(dateTime.hour, dateTime.minute)
    }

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