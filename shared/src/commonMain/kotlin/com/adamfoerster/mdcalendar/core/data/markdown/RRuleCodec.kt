package com.adamfoerster.mdcalendar.core.data.markdown

import com.adamfoerster.mdcalendar.core.domain.Frequency
import com.adamfoerster.mdcalendar.core.domain.Recurrence
import com.adamfoerster.mdcalendar.core.domain.RecurrenceEnd
import com.adamfoerster.mdcalendar.core.domain.datetime.minusDays
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime

/** The `rrule` value (RFC 5545) of the rules the app can expand. [parse] returns null for every other one. */
object RRuleCodec {
    private const val MAX = 999
    private val days = listOf("MO", "TU", "WE", "TH", "FR", "SA", "SU")
    private val known = setOf("FREQ", "INTERVAL", "BYDAY", "BYMONTHDAY", "BYMONTH", "BYSETPOS", "UNTIL", "COUNT", "WKST")
    private val dayToken = Regex("""([+-]?\d{1,2})?(MO|TU|WE|TH|FR|SA|SU)""")
    private val untilValue = Regex("""(\d{4})(\d{2})(\d{2})(?:T(\d{2})(\d{2})(\d{2})(Z)?)?""")

    private fun code(day: DayOfWeek) = days[day.isoDayNumber - 1]

    private fun dayOf(code: String) = DayOfWeek.entries[days.indexOf(code)]

    fun encode(rule: Recurrence, start: LocalDateTime, allDay: Boolean): String {
        val parts = mutableListOf("FREQ=${rule.frequency.name}")
        if (rule.interval > 1) parts += "INTERVAL=${rule.interval}"
        val week = rule.monthWeek
        if (rule.frequency == Frequency.WEEKLY) {
            val set = rule.weekdays.ifEmpty { setOf(start.date.dayOfWeek) }
            parts += "BYDAY=" + set.sortedBy { it.isoDayNumber }.joinToString(",") { code(it) }
        } else if (rule.frequency == Frequency.MONTHLY && week != null) {
            parts += "BYDAY=$week" + code(rule.weekdays.firstOrNull() ?: start.date.dayOfWeek)
        }
        when (val end = rule.end) {
            RecurrenceEnd.Never -> Unit
            is RecurrenceEnd.Count -> parts += "COUNT=${end.times}"
            is RecurrenceEnd.Until -> {
                val date = end.date.toString().replace("-", "")
                parts += "UNTIL=" + if (allDay) date else "${date}T235959"
            }
        }
        if (rule.weekStart != DayOfWeek.MONDAY) parts += "WKST=" + code(rule.weekStart)
        return parts.joinToString(";")
    }

    fun parse(value: String, start: LocalDateTime, allDay: Boolean): Recurrence? {
        val parts = mutableMapOf<String, String>()
        for (part in value.trim().uppercase().split(';').filter { it.isNotBlank() }) {
            val key = part.substringBefore('=', "")
            if (key !in known || key in parts) return null
            parts[key] = part.substringAfter('=')
        }
        val frequency = Frequency.entries.firstOrNull { it.name == parts["FREQ"] } ?: return null
        val interval = parts["INTERVAL"]?.let { it.toIntOrNull()?.takeIf { n -> n in 1..MAX } ?: return null } ?: 1
        val weekStart = parts["WKST"]?.let { if (it in days) dayOf(it) else return null } ?: DayOfWeek.MONDAY

        val count = parts["COUNT"]
        val until = parts["UNTIL"]
        if (count != null && until != null) return null
        val end = when {
            count != null -> RecurrenceEnd.Count(count.toIntOrNull()?.takeIf { it in 1..MAX } ?: return null)
            until != null -> RecurrenceEnd.Until(untilDate(until, start, allDay) ?: return null)
            else -> RecurrenceEnd.Never
        }

        val byDay = parts["BYDAY"]?.split(',')?.map { token ->
            val m = dayToken.matchEntire(token.trim()) ?: return null
            m.groupValues[1].takeIf { it.isNotEmpty() }?.toInt() to dayOf(m.groupValues[2])
        }.orEmpty()
        val monthDay = parts["BYMONTHDAY"]
        val month = parts["BYMONTH"]
        val position = parts["BYSETPOS"]
        val sameDay = monthDay == null || monthDay.toIntOrNull() == start.date.day
        val sameMonth = month == null || month.toIntOrNull() == start.date.month.ordinal + 1

        var weekdays = emptySet<DayOfWeek>()
        var monthWeek: Int? = null
        when (frequency) {
            Frequency.DAILY -> if (byDay.isNotEmpty() || monthDay != null || month != null || position != null) return null
            Frequency.WEEKLY -> {
                if (monthDay != null || month != null || position != null || byDay.any { it.first != null }) return null
                weekdays = byDay.map { it.second }.toSet().ifEmpty { setOf(start.date.dayOfWeek) }
            }
            Frequency.MONTHLY -> {
                if (month != null) return null
                if (byDay.isEmpty()) {
                    if (position != null || !sameDay) return null
                } else {
                    if (byDay.size != 1 || monthDay != null) return null
                    val (ordinal, day) = byDay.single()
                    if (ordinal != null && position != null) return null
                    monthWeek = (ordinal ?: position?.toIntOrNull())?.takeIf { it == -1 || it in 1..5 } ?: return null
                    weekdays = setOf(day)
                }
            }
            Frequency.YEARLY -> {
                if (byDay.isNotEmpty() || position != null || !sameDay || !sameMonth) return null
                // Without BYMONTH, a BYMONTHDAY would mean every month of the year.
                if (monthDay != null && month == null) return null
            }
        }
        return Recurrence(frequency, interval, weekdays, monthWeek, weekStart, end)
    }

    /** The last day of an `UNTIL`: UTC becomes local, and a time before the event's own start ends the day before. */
    private fun untilDate(value: String, start: LocalDateTime, allDay: Boolean): LocalDate? = runCatching {
        val g = untilValue.matchEntire(value)?.groupValues ?: return null
        val date = LocalDate(g[1].toInt(), g[2].toInt(), g[3].toInt())
        if (g[4].isEmpty()) return date
        var moment = LocalDateTime(date, LocalTime(g[4].toInt(), g[5].toInt(), g[6].toInt()))
        if (g[7] == "Z") moment = moment.toInstant(TimeZone.UTC).toLocalDateTime(TimeZone.currentSystemDefault())
        if (!allDay && moment.time < start.time) moment.date.minusDays(1) else moment.date
    }.getOrNull()
}
