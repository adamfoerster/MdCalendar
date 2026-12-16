package com.adamfoerster.mdcalendar.core.data.markdown

import com.adamfoerster.mdcalendar.core.domain.CalendarEvent
import com.adamfoerster.mdcalendar.core.domain.datetime.plusDays
import com.adamfoerster.mdcalendar.core.domain.datetime.plusHours
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime

/** Read-only support for the notes of 0.4.0 and older: `# Title` followed by `- Início:` / `- Fim:` bullets. */
internal object LegacyBulletFormat {
    private const val START_PREFIX = "- Início: "
    private const val END_PREFIX = "- Fim: "
    private const val ALLDAY_PREFIX = "- Dia inteiro: "
    private const val LOCATION_PREFIX = "- Local: "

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
            id = MarkdownCodec.idFromFile(fileName),
            title = title,
            start = start,
            end = if (end < start) fallbackEnd else end,
            location = location,
            description = description,
            allDay = allDay,
        )
    }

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
        val regex = Regex("""(\d{4})-(\d{2})-(\d{2})(?:[T ](\d{2}):(\d{2}))?""")
        val m = regex.find(raw) ?: return null
        val date = LocalDate(m.groupValues[1].toInt(), m.groupValues[2].toInt(), m.groupValues[3].toInt())
        val hour = m.groupValues[4].toIntOrNull() ?: 0
        val minute = m.groupValues[5].toIntOrNull() ?: 0
        return LocalDateTime(date, kotlinx.datetime.LocalTime(hour, minute))
    }
}
