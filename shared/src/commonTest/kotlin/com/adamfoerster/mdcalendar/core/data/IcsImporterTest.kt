package com.adamfoerster.mdcalendar.core.data

import com.adamfoerster.mdcalendar.core.data.markdown.IcsImporter
import com.adamfoerster.mdcalendar.core.domain.CalendarEvent
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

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

    private fun icsWithCategories(vararg lines: String) =
        (listOf("BEGIN:VCALENDAR", "BEGIN:VEVENT", "DTSTART:20261201T100000", "DTEND:20261201T110000", "SUMMARY:X") + lines +
            listOf("END:VEVENT", "END:VCALENDAR")).joinToString("\r\n")

    private suspend fun importOne(vararg lines: String): CalendarEvent {
        val saved = mutableListOf<CalendarEvent>()
        IcsImporter.import(icsWithCategories(*lines), emptyList()) { saved += it }
        return saved.single()
    }

    @Test
    fun `a matching category is set`() = runTest {
        assertEquals(com.adamfoerster.mdcalendar.core.domain.EventCategory.WORK, importOne("CATEGORIES:Work").category)
    }

    @Test
    fun `the first category that resolves wins`() = runTest {
        val e = importOne("CATEGORIES:Meeting,Família")
        assertEquals(com.adamfoerster.mdcalendar.core.domain.EventCategory.FAMILY, e.category)
    }

    @Test
    fun `one unmatched label is written into the note under the category key`() = runTest {
        val e = importOne("CATEGORIES:Holiday")
        assertEquals(null, e.category)
        assertTrue(com.adamfoerster.mdcalendar.core.data.markdown.MarkdownCodec.encode(e).lines().contains("category: \"Holiday\""))
    }

    @Test
    fun `several unmatched labels are written as a list`() = runTest {
        val e = importOne("CATEGORIES:Holiday,Trip")
        assertEquals(null, e.category)
        assertTrue(com.adamfoerster.mdcalendar.core.data.markdown.MarkdownCodec.encode(e).lines().contains("category: [\"Holiday\", \"Trip\"]"))
    }
}
