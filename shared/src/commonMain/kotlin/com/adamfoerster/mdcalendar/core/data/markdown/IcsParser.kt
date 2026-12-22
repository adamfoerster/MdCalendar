package com.adamfoerster.mdcalendar.core.data.markdown

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import com.adamfoerster.mdcalendar.core.domain.datetime.plusDays
import com.adamfoerster.mdcalendar.core.domain.datetime.plusHours
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlinx.datetime.toInstant

/**
 * Parser simples do formato iCalendar (RFC 5545) — o formato mais comum
 * de calendários (.ics). Suporta:
 * - unfolding de linhas (RFC 5545 §3.1)
 * - VEVENT com SUMMARY, LOCATION, DESCRIPTION, DTSTART/DTEND
 * - valores DATE (dia inteiro) e DATE-TIME com Z (UTC) ou fuso local
 */
object IcsParser {

    data class ParseResult(
        val events: List<RawEvent>,
        val errors: List<String>,
    )

    data class RawEvent(
        val uid: String?,
        val title: String,
        val start: LocalDateTime,
        val end: LocalDateTime,
        val allDay: Boolean,
        val location: String?,
        val description: String?,
        val categories: List<String> = emptyList(),
        /** The `RRULE` value, as written. */
        val rrule: String? = null,
        val exDates: Set<LocalDate> = emptySet(),
        /** The original date of the occurrence this VEVENT replaces (`RECURRENCE-ID`). */
        val recurrenceId: LocalDate? = null,
        /** `STATUS:CANCELLED`. */
        val cancelled: Boolean = false,
    )

    fun parse(text: String): ParseResult {
        val errors = mutableListOf<String>()
        val events = mutableListOf<RawEvent>()
        val unfolded = unfold(text.removePrefix("\uFEFF"))
        val lines = unfolded.split("\n").map { it.trim() }.filter { it.isNotEmpty() }

        var inEvent = false
        var uid: String? = null
        var title = ""
        var summaryPart = StringBuilder()
        var start: LocalDateTime? = null
        var startAllDay = false
        var end: LocalDateTime? = null
        var endAllDay = false
        var location: String? = null
        var description: String? = null
        var descriptionPart = StringBuilder()
        var categories = mutableListOf<String>()
        var rrule: String? = null
        var exDates = mutableSetOf<LocalDate>()
        var recurrenceId: LocalDate? = null
        var cancelled = false
        var currentKey: String? = null
        var currentParams = emptyMap<String, String>()

        for (line in lines) {
            val upper = line.uppercase()
            if (upper == "BEGIN:VEVENT") {
                inEvent = true
                uid = null; title = ""; summaryPart = StringBuilder()
                start = null; startAllDay = false; end = null; endAllDay = false
                location = null; description = null; descriptionPart = StringBuilder()
                categories = mutableListOf()
                rrule = null; exDates = mutableSetOf(); recurrenceId = null; cancelled = false
                currentKey = null
                continue
            }
            if (upper == "END:VEVENT") {
                if (inEvent) {
                    if (title.isBlank()) title = "(sem título)"
                    if (summaryPart.isNotEmpty()) title = summaryPart.toString().trim()
                    val st = start ?: run {
                        errors += "VEVENT sem DTSTART ignorado"
                        null
                    }
                    if (st != null) {
                        if (descriptionPart.isNotEmpty()) description = descriptionPart.toString().trim()
                        events += RawEvent(
                            uid = uid,
                            title = title,
                            start = st,
                            end = end ?: (if (startAllDay) st.plusDays(1) else st.plusHours(1)),
                            allDay = startAllDay,
                            location = location?.trim()?.takeIf { it.isNotEmpty() },
                            description = description?.trim()?.takeIf { it.isNotEmpty() },
                            categories = categories.toList(),
                            rrule = rrule,
                            exDates = exDates.toSet(),
                            recurrenceId = recurrenceId,
                            cancelled = cancelled,
                        )
                    }
                }
                inEvent = false
                continue
            }
            if (!inEvent) continue

            // multi-linha (valores CONTINUED)
            if (line.startsWith(" ") && currentKey != null) {
                val more = line.trim()
                when (currentKey) {
                    "SUMMARY" -> summaryPart.append(more)
                    "DESCRIPTION" -> descriptionPart.append(more)
                    "LOCATION" -> location = (location ?: "").plus(more)
                    else -> { /* ignora */ }
                }
                continue
            }

            val colon = line.indexOf(':')
            if (colon < 0) continue
            val left = line.substring(0, colon)
            val value = line.substring(colon + 1)
            val namePart = left.substringBefore(';')
            val key = namePart.substringAfter(':').trim().uppercase()

            currentKey = key
            currentParams = parseParams(left.substringBefore(';'))

            when (key) {
                "UID" -> uid = value.takeIf { it.isNotEmpty() }
                "SUMMARY" -> {
                    summaryPart = StringBuilder(unescape(value))
                    title = summaryPart.toString().trim()
                    currentKey = null // já capturado; linhas subsequentes só se for continuação
                }
                "LOCATION" -> {
                    location = unescape(value)
                    currentKey = null
                }
                "DESCRIPTION" -> {
                    descriptionPart = StringBuilder(unescape(value))
                    currentKey = null
                }
                "CATEGORIES" -> {
                    categories += splitCategories(value)
                    currentKey = null
                }
                "DTSTART" -> {
                    val parsed = parseDateTime(value, currentParams)
                    if (parsed != null) {
                        start = parsed.first
                        startAllDay = parsed.second
                    } else errors += "DTSTART inválido ignorado: $value"
                    currentKey = null
                }
                "DTEND" -> {
                    val parsed = parseDateTime(value, currentParams)
                    if (parsed != null) {
                        end = parsed.first
                        endAllDay = parsed.second
                    }
                    currentKey = null
                }
                "RRULE" -> {
                    rrule = value.trim().takeIf { it.isNotEmpty() }
                    currentKey = null
                }
                "EXDATE" -> {
                    for (item in value.split(',')) parseDateTime(item, currentParams)?.let { exDates += it.first.date }
                    currentKey = null
                }
                "RECURRENCE-ID" -> {
                    recurrenceId = parseDateTime(value, currentParams)?.first?.date
                    currentKey = null
                }
                "STATUS" -> {
                    cancelled = value.trim().equals("CANCELLED", ignoreCase = true)
                    currentKey = null
                }
                else -> currentKey = null
            }
        }
        return ParseResult(events, errors)
    }

    private fun unfold(text: String): String {
        val sb = StringBuilder()
        for (rawLine in text.split("\n")) {
            val line = rawLine.trimEnd('\r')
            if (line.isBlank()) continue
            if ((line.startsWith(" ") || line.startsWith("\t")) && sb.isNotEmpty()) {
                sb.append(line.trim())
            } else {
                if (sb.isNotEmpty()) sb.append("\n")
                sb.append(line)
            }
        }
        sb.append("\n")
        return sb.toString()
    }

    private fun parseParams(left: String): Map<String, String> {
        val map = mutableMapOf<String, String>()
        for (part in left.substringBefore(';').split(';')) {
            val eq = part.indexOf('=')
            if (eq > 0) map[part.substring(0, eq).uppercase()] = part.substring(eq + 1)
        }
        return map
    }

    /** Retorna (localDateTime, allDay), ou null quando o valor não é uma data ou hora real (mês 13, hora 25...). */
    private fun parseDateTime(value: String, params: Map<String, String>): Pair<LocalDateTime, Boolean>? =
        try {
            readDateTime(value)
        } catch (_: Exception) {
            null
        }

    private fun readDateTime(value: String): Pair<LocalDateTime, Boolean>? {
        val v = value.trim()
        val dateOnly = Regex("""^(\d{4})(\d{2})(\d{2})$""").find(v)
        if (dateOnly != null) {
            val date = LocalDate(dateOnly.groupValues[1].toInt(), dateOnly.groupValues[2].toInt(), dateOnly.groupValues[3].toInt())
            return Pair(LocalDateTime(date, LocalTime(0, 0)), true)
        }
        val dateTime = Regex("""^(\d{4})(\d{2})(\d{2})T(\d{2})(\d{2})(\d{2})?Z?$""").find(v) ?: return null
        val isUtc = v.endsWith("Z")
        val date = LocalDate(dateTime.groupValues[1].toInt(), dateTime.groupValues[2].toInt(), dateTime.groupValues[3].toInt())
        val local = LocalDateTime(
            date,
            LocalTime(dateTime.groupValues[4].toInt(), dateTime.groupValues[5].toInt()),
        )
        if (isUtc) {
            val instant = local.toInstant(TimeZone.UTC)
            return Pair(instant.toLocalDateTime(TimeZone.currentSystemDefault()), false)
        }
        return Pair(local, false)
    }

    /** Splits on unescaped commas, unescapes each value, trims it and drops blanks. */
    private fun splitCategories(value: String): List<String> {
        val out = mutableListOf<String>()
        val cur = StringBuilder()
        var i = 0
        while (i < value.length) {
            val c = value[i]
            if (c == '\\' && i + 1 < value.length) {
                val n = value[i + 1]
                cur.append(if (n == 'n' || n == 'N') ' ' else n)
                i += 2
            } else if (c == ',') {
                out += cur.toString(); cur.clear(); i++
            } else { cur.append(c); i++ }
        }
        out += cur.toString()
        return out.map { it.trim() }.filter { it.isNotEmpty() }
    }

    private fun unescape(value: String): String =
        value.replace("\\n", "\n").replace("\\N", "\n").replace("\\,", ",").replace("\\;", ";")
}