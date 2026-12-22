package com.adamfoerster.mdcalendar.feature

import com.adamfoerster.mdcalendar.core.domain.CalendarEvent
import com.adamfoerster.mdcalendar.core.domain.Frequency
import com.adamfoerster.mdcalendar.core.domain.Recurrence
import com.adamfoerster.mdcalendar.core.i18n.Lang
import com.adamfoerster.mdcalendar.core.i18n.stringsFor
import com.adamfoerster.mdcalendar.feature.calendar.repeatSummary
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertTrue

/** AC12. Assumed API: `repeatSummary(event, strings): String` in feature.calendar. */
class RepeatSummaryTest {
    private fun monthly(day: Int, weekday: DayOfWeek, week: Int) = CalendarEvent(
        "s", "S", LocalDateTime(2027, 1, day, 9, 0), LocalDateTime(2027, 1, day, 10, 0),
        recurrence = Recurrence(Frequency.MONTHLY, weekdays = setOf(weekday), monthWeek = week),
    )

    private fun check(lang: Lang, event: CalendarEvent, expected: String) {
        val text = repeatSummary(event, stringsFor(lang))
        assertTrue(text.contains(expected, ignoreCase = true) && '{' !in text, "$lang: '$text' should contain '$expected'")
    }

    @Test
    fun the_first_sunday_reads_well_in_three_languages() {
        val e = monthly(3, DayOfWeek.SUNDAY, 1)
        check(Lang.EN, e, "first Sunday")
        check(Lang.PT, e, "no primeiro domingo")
        check(Lang.ES, e, "primer domingo")
    }

    @Test
    fun the_last_friday_agrees_in_gender() {
        val e = monthly(29, DayOfWeek.FRIDAY, -1)
        check(Lang.EN, e, "last Friday")
        check(Lang.PT, e, "na última sexta-feira")
        check(Lang.ES, e, "último viernes")
    }
}
