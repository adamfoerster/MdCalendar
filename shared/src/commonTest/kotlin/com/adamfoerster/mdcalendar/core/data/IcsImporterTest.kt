package com.adamfoerster.mdcalendar.core.data

import com.adamfoerster.mdcalendar.core.data.markdown.IcsImporter
import com.adamfoerster.mdcalendar.core.domain.CalendarEvent
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals

class IcsImporterTest {
    private fun ics(vararg events: Pair<String, String>) = buildString {
        append("BEGIN:VCALENDAR\r\n")
        for ((title, start) in events) {
            append("BEGIN:VEVENT\r\nDTSTART:$start\r\nDTEND:$start\r\nSUMMARY:$title\r\nEND:VEVENT\r\n")
        }
        append("END:VCALENDAR")
    }

    @Test
    fun `new events are saved and counted`() = runTest {
        val saved = mutableListOf<CalendarEvent>()
        val n = IcsImporter.import(ics("A" to "20261201T100000", "B" to "20261202T100000"), emptyList()) { saved += it }
        assertEquals(2, n)
        assertEquals(listOf("A", "B"), saved.map { it.title })
    }

    @Test
    fun `an event with the same title and start already stored is skipped`() = runTest {
        val existing = CalendarEvent("ev-1", "A", LocalDateTime(2026, 12, 1, 10, 0), LocalDateTime(2026, 12, 1, 10, 0))
        val saved = mutableListOf<CalendarEvent>()
        val n = IcsImporter.import(ics("A" to "20261201T100000", "B" to "20261202T100000"), listOf(existing)) { saved += it }
        assertEquals(1, n)
        assertEquals(listOf("B"), saved.map { it.title })
    }

    @Test
    fun `an event that fails to save is skipped, not fatal`() = runTest {
        var calls = 0
        val n = IcsImporter.import(ics("A" to "20261201T100000", "B" to "20261202T100000"), emptyList()) {
            if (calls++ == 0) error("disk full")
        }
        assertEquals(1, n)
    }
}
