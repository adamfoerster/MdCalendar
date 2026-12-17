package com.adamfoerster.mdcalendar.core.data

import com.adamfoerster.mdcalendar.core.data.markdown.IcsParser
import kotlinx.datetime.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class IcsParserTest {
    private fun ics(vararg body: String) =
        (listOf("BEGIN:VCALENDAR") + body + "END:VCALENDAR").joinToString("\r\n")

    @Test
    fun `a timed event with a local time zone keeps its wall clock time`() {
        val result = IcsParser.parse(
            ics(
                "BEGIN:VEVENT", "UID:a@x", "DTSTART;TZID=America/Sao_Paulo:20230123T153000",
                "DTEND;TZID=America/Sao_Paulo:20230123T164500", "SUMMARY:Hidro", "END:VEVENT",
            ),
        )
        val e = result.events.single()
        assertEquals("Hidro", e.title)
        assertEquals(LocalDateTime(2023, 1, 23, 15, 30), e.start)
        assertEquals(LocalDateTime(2023, 1, 23, 16, 45), e.end)
        assertFalse(e.allDay)
    }

    @Test
    fun `a date value is an all-day event`() {
        val e = IcsParser.parse(
            ics("BEGIN:VEVENT", "DTSTART;VALUE=DATE:20261225", "DTEND;VALUE=DATE:20261226", "SUMMARY:Natal", "END:VEVENT"),
        ).events.single()
        assertTrue(e.allDay)
        assertEquals(LocalDateTime(2026, 12, 25, 0, 0), e.start)
        assertEquals(LocalDateTime(2026, 12, 26, 0, 0), e.end)
    }

    @Test
    fun `a missing end defaults to one hour after the start`() {
        val e = IcsParser.parse(ics("BEGIN:VEVENT", "DTSTART:20261215T230000", "SUMMARY:Tarde", "END:VEVENT")).events.single()
        assertEquals(LocalDateTime(2026, 12, 16, 0, 0), e.end)
    }

    @Test
    fun `an all-day event without an end lasts one day`() {
        val e = IcsParser.parse(ics("BEGIN:VEVENT", "DTSTART;VALUE=DATE:20261231", "SUMMARY:Réveillon", "END:VEVENT")).events.single()
        assertEquals(LocalDateTime(2027, 1, 1, 0, 0), e.end)
    }

    @Test
    fun `an event without a start is reported and skipped`() {
        val result = IcsParser.parse(ics("BEGIN:VEVENT", "SUMMARY:Sem data", "END:VEVENT"))
        assertTrue(result.events.isEmpty())
        assertEquals(1, result.errors.size)
    }

    @Test
    fun `escaped characters are restored`() {
        val e = IcsParser.parse(
            ics("BEGIN:VEVENT", "DTSTART:20261215T090000", "SUMMARY:Pão\\, queijo\\; café", "LOCATION:Rua A\\nCentro", "END:VEVENT"),
        ).events.single()
        assertEquals("Pão, queijo; café", e.title)
        assertEquals("Rua A\nCentro", e.location)
    }

    @Test
    fun `folded lines are joined`() {
        val e = IcsParser.parse(
            ics("BEGIN:VEVENT", "DTSTART:20261215T090000", "SUMMARY:Reunião muito", " longa", "END:VEVENT"),
        ).events.single()
        assertEquals("Reunião muitolonga", e.title)
    }

    @Test
    fun `several events are all read`() {
        val text = ics(
            "BEGIN:VEVENT", "DTSTART:20261215T090000", "SUMMARY:A", "END:VEVENT",
            "BEGIN:VEVENT", "DTSTART:20261216T090000", "SUMMARY:B", "END:VEVENT",
        )
        assertEquals(listOf("A", "B"), IcsParser.parse(text).events.map { it.title })
    }

    private fun cats(vararg lines: String) =
        IcsParser.parse(ics(*(listOf("BEGIN:VEVENT", "DTSTART:20261215T090000", "SUMMARY:A") + lines + "END:VEVENT").toTypedArray())).events.single().categories

    @Test
    fun `a single category is read`() = assertEquals(listOf("Work"), cats("CATEGORIES:Work"))

    @Test
    fun `categories are split on commas`() = assertEquals(listOf("Meeting", "Trabalho"), cats("CATEGORIES:Meeting,Trabalho"))

    @Test
    fun `several category lines are joined in order`() = assertEquals(listOf("A", "B"), cats("CATEGORIES:A", "CATEGORIES:B"))

    @Test
    fun `an escaped comma stays inside one category`() = assertEquals(listOf("Rock, Pop"), cats("CATEGORIES:Rock\\, Pop"))

    @Test
    fun `no CATEGORIES line gives an empty list`() = assertEquals(emptyList(), cats())

    @Test
    fun `categories do not leak into the next event`() {
        val text = ics(
            "BEGIN:VEVENT", "DTSTART:20261215T090000", "SUMMARY:A", "CATEGORIES:Work", "END:VEVENT",
            "BEGIN:VEVENT", "DTSTART:20261216T090000", "SUMMARY:B", "END:VEVENT",
        )
        assertEquals(listOf(listOf("Work"), emptyList()), IcsParser.parse(text).events.map { it.categories })
    }

    @Test
    fun `a leading byte order mark is ignored`() {
        val bom = "\uFEFF"
        val text = bom + "BEGIN:VEVENT\r\nUID:a@x\r\nDTSTART:20261215T090000\r\nSUMMARY:A\r\nEND:VEVENT"
        val e = IcsParser.parse(text).events.single()
        assertEquals("A", e.title)
        assertEquals("a@x", e.uid)
    }

    @Test
    fun `a byte order mark before the calendar line does not change the events`() {
        val body = ics("BEGIN:VEVENT", "DTSTART:20261215T090000", "SUMMARY:A", "END:VEVENT")
        assertEquals(IcsParser.parse(body).events, IcsParser.parse("\uFEFF" + body).events)
    }

    @Test
    fun `crlf and lf files give the same events`() {
        val crlf = ics("BEGIN:VEVENT", "UID:a@x", "DTSTART;VALUE=DATE:20270101", "SUMMARY:Ano Novo", "CATEGORIES:Feriado", "END:VEVENT")
        assertEquals(IcsParser.parse(crlf).events, IcsParser.parse(crlf.replace("\r\n", "\n")).events)
        assertEquals(1, IcsParser.parse(crlf.replace("\r\n", "\n")).events.size)
    }

    @Test
    fun `text that is not a calendar gives no events and does not throw`() {
        assertTrue(IcsParser.parse("hello").events.isEmpty())
        assertTrue(IcsParser.parse("").events.isEmpty())
    }

    @Test
    fun `a bad start value gives no event and does not throw`() {
        assertTrue(IcsParser.parse("BEGIN:VEVENT\nDTSTART:2027xx\nEND:VEVENT").events.isEmpty())
    }

    @Test
    fun `the uid is read, and absent when the event has none`() {
        val events = IcsParser.parse(
            ics(
                "BEGIN:VEVENT", "UID:a@x", "DTSTART:20261215T090000", "SUMMARY:A", "END:VEVENT",
                "BEGIN:VEVENT", "DTSTART:20261216T090000", "SUMMARY:B", "END:VEVENT",
            ),
        ).events
        assertEquals(listOf<String?>("a@x", null), events.map { it.uid })
    }
}
