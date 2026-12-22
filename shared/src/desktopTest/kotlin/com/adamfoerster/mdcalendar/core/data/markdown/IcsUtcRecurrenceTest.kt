package com.adamfoerster.mdcalendar.core.data.markdown

import com.adamfoerster.mdcalendar.core.domain.RecurrenceEnd
import kotlinx.datetime.LocalDate
import java.util.TimeZone
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** AC10: UTC `UNTIL` / `EXDATE` become local. The zone is pinned to UTC-3. */
class IcsUtcRecurrenceTest {
    private val original = TimeZone.getDefault()

    @BeforeTest fun pin() = TimeZone.setDefault(TimeZone.getTimeZone("America/Sao_Paulo"))
    @AfterTest fun restore() = TimeZone.setDefault(original)

    /** 19:00 local on Monday 2026-12-21. */
    private fun import(until: String) = planIcsImport(
        IcsParser.parse(
            "BEGIN:VCALENDAR\r\nBEGIN:VEVENT\r\nDTSTART:20261221T220000Z\r\nDTEND:20261221T230000Z\r\nSUMMARY:A\r\n" +
                "RRULE:FREQ=DAILY;UNTIL=$until\r\nEXDATE:20261228T220000Z\r\nEND:VEVENT\r\nEND:VCALENDAR",
        ).events,
        emptyList(), DuplicatePolicy.SKIP, ImportTarget.FromFile,
    ).items.single().event

    @Test
    fun utc_until_and_exdate_are_read_as_local_dates() {
        val e = import("20270104T220000Z")
        assertEquals(RecurrenceEnd.Until(LocalDate(2027, 1, 4)), e.recurrence?.end)
        assertEquals(setOf(LocalDate(2026, 12, 28)), e.exDates)
    }

    @Test
    fun a_local_until_before_the_start_time_ends_the_day_before() {
        assertEquals(RecurrenceEnd.Until(LocalDate(2027, 1, 3)), import("20270104T210000Z").recurrence?.end)
    }
}
