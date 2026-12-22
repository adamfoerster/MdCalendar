package com.adamfoerster.mdcalendar.feature.calendar

import com.adamfoerster.mdcalendar.core.domain.CalendarEvent
import com.adamfoerster.mdcalendar.core.domain.Frequency
import com.adamfoerster.mdcalendar.core.domain.RecurrenceEnd
import com.adamfoerster.mdcalendar.core.i18n.DateFormats
import com.adamfoerster.mdcalendar.core.i18n.Strings
import com.adamfoerster.mdcalendar.core.i18n.fill
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.isoDayNumber

/** "on the last Friday" (week -1) or "on the 2nd …" in words, agreeing with the weekday. */
fun monthlyWeekdayText(week: Int, weekday: DayOfWeek, strings: Strings): String {
    val t = strings.repeat
    val number = weekday.isoDayNumber
    val feminine = number in t.feminineWeekdays
    val ordinals = if (feminine) t.ordinalsFeminine else t.ordinals
    val pattern = if (feminine) t.onWeekdayFeminine else t.onWeekday
    return pattern.fill("ordinal" to ordinals[if (week < 0) ordinals.lastIndex else week - 1], "weekday" to t.weekdayNames[number - 1])
}

/** How a series repeats, in one line; the "can't show" text for a rule the app cannot expand; empty without a rule. */
fun repeatSummary(event: CalendarEvent, strings: Strings): String {
    val t = strings.repeat
    if (event.hasUnsupportedRule) return t.unsupported
    val rule = event.recurrence ?: return ""
    val n = rule.interval
    var text = when (rule.frequency) {
        Frequency.DAILY -> if (n == 1) t.everyDay else t.everyDays.fill("n" to n)
        Frequency.WEEKLY -> if (n == 1) t.everyWeek else t.everyWeeks.fill("n" to n)
        Frequency.MONTHLY -> if (n == 1) t.everyMonth else t.everyMonths.fill("n" to n)
        Frequency.YEARLY -> if (n == 1) t.everyYear else t.everyYears.fill("n" to n)
    }
    val start = event.start.date
    val week = rule.monthWeek
    text = when (rule.frequency) {
        Frequency.DAILY -> text
        Frequency.WEEKLY -> {
            val days = rule.weekdays.ifEmpty { setOf(start.dayOfWeek) }.sortedBy { it.isoDayNumber }
            t.weeklyPattern.fill("summary" to text, "days" to days.joinToString(", ") { t.weekdayNames[it.isoDayNumber - 1] })
        }
        Frequency.MONTHLY -> text + " " + if (week == null) {
            t.onDay.fill("day" to start.day)
        } else {
            monthlyWeekdayText(week, rule.weekdays.firstOrNull() ?: start.dayOfWeek, strings)
        }
        Frequency.YEARLY -> t.yearlyPattern.fill(
            "summary" to text,
            "date" to strings.common.dayMonthPattern.fill(
                "month" to strings.common.monthsInSentence[start.month.ordinal],
                "day" to start.day,
            ),
        )
    }
    return when (val end = rule.end) {
        RecurrenceEnd.Never -> text
        is RecurrenceEnd.Until -> t.untilPattern.fill("summary" to text, "date" to DateFormats.numericDate(strings.common, end.date))
        is RecurrenceEnd.Count ->
            if (end.times == 1) t.countOne.fill("summary" to text) else t.countMany.fill("summary" to text, "n" to end.times)
    }
}
