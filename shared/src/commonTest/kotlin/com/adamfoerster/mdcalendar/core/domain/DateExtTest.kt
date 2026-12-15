package com.adamfoerster.mdcalendar.core.domain

import com.adamfoerster.mdcalendar.core.domain.datetime.minusDays
import com.adamfoerster.mdcalendar.core.domain.datetime.minusMonths
import com.adamfoerster.mdcalendar.core.domain.datetime.plusDays
import com.adamfoerster.mdcalendar.core.domain.datetime.plusHours
import com.adamfoerster.mdcalendar.core.domain.datetime.plusMonths
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals

class DateExtTest {
    @Test
    fun `plusDays crosses the end of the month`() {
        assertEquals(LocalDate(2027, 1, 1), LocalDate(2026, 12, 31).plusDays(1))
    }

    @Test
    fun `minusDays crosses the start of the month`() {
        assertEquals(LocalDate(2026, 11, 30), LocalDate(2026, 12, 1).minusDays(1))
    }

    @Test
    fun `plusMonths clamps to the last day of a shorter month`() {
        assertEquals(LocalDate(2027, 2, 28), LocalDate(2027, 1, 31).plusMonths(1))
    }

    @Test
    fun `minusMonths crosses the year`() {
        assertEquals(LocalDate(2025, 12, 15), LocalDate(2026, 1, 15).minusMonths(1))
    }

    @Test
    fun `plusHours crosses midnight`() {
        assertEquals(LocalDateTime(2026, 12, 16, 0, 30), LocalDateTime(2026, 12, 15, 23, 30).plusHours(1))
    }

    @Test
    fun `LocalDateTime plusDays keeps the time`() {
        assertEquals(LocalDateTime(2027, 3, 1, 9, 15), LocalDateTime(2027, 2, 28, 9, 15).plusDays(1))
    }
}
