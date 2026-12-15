package com.adamfoerster.mdcalendar.core.data

import com.adamfoerster.mdcalendar.core.data.markdown.MarkdownCodec
import com.adamfoerster.mdcalendar.core.domain.CalendarEvent
import kotlinx.datetime.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class MarkdownCodecTest {
    private fun at(y: Int, mo: Int, d: Int, h: Int, mi: Int) = LocalDateTime(y, mo, d, h, mi)

    private val event = CalendarEvent(
        id = "ev-1",
        title = "Dentista",
        start = at(2026, 12, 15, 9, 0),
        end = at(2026, 12, 15, 10, 30),
        location = "Sala 1",
        description = "Levar exames.",
    )

    @Test
    fun `encode writes the readable format`() {
        val expected = "# Dentista\n\n- Início: 2026-12-15 09:00\n- Fim: 2026-12-15 10:30\n- Local: Sala 1\n\nLevar exames.\n\n"
        assertEquals(expected, MarkdownCodec.encode(event))
    }

    @Test
    fun `decode gives back what encode wrote`() {
        val decoded = MarkdownCodec.decode(MarkdownCodec.fileNameFor(event), MarkdownCodec.encode(event))
        assertEquals(event, decoded)
    }

    @Test
    fun `all-day flag survives a round trip`() {
        val allDay = event.copy(allDay = true, start = at(2026, 12, 25, 0, 0), end = at(2026, 12, 26, 0, 0), location = null, description = null)
        assertEquals(allDay, MarkdownCodec.decode(MarkdownCodec.fileNameFor(allDay), MarkdownCodec.encode(allDay)))
    }

    @Test
    fun `a note with no title is skipped, not fatal`() {
        assertNull(MarkdownCodec.decode("x__ev-2.md", "- Início: 2026-12-15 09:00\n"))
    }

    @Test
    fun `a note with no start is skipped, not fatal`() {
        assertNull(MarkdownCodec.decode("x__ev-2.md", "# Sem data\n"))
    }

    @Test
    fun `an end before the start falls back to one hour`() {
        val md = "# Volta no tempo\n\n- Início: 2026-12-15 09:00\n- Fim: 2026-12-15 08:00\n"
        assertEquals(at(2026, 12, 15, 10, 0), MarkdownCodec.decode("a__ev-3.md", md)?.end)
    }

    @Test
    fun `file name carries date slug and id`() {
        val named = event.copy(title = "Reunião com os pais — Grace!")
        assertEquals("2026-12-15_reuniao-com-os-pais-grace__ev-1.md", MarkdownCodec.fileNameFor(named))
    }

    @Test
    fun `id is the part after the double underscore`() {
        assertEquals("ev-9", MarkdownCodec.idFromFile("2026-12-15_x__ev-9.md"))
    }

    @Test
    fun `the metadata bullets are not the description`() {
        val md = "# Sem descrição\n\n- Início: 2026-12-15 09:00\n- Fim: 2026-12-15 10:00\n"
        assertNull(MarkdownCodec.decode("a__ev-4.md", md)?.description)
    }

    @Test
    fun `a multi-paragraph description is kept whole`() {
        val md = "# Longa\n\n- Início: 2026-12-15 09:00\n- Fim: 2026-12-15 10:00\n\nPrimeiro parágrafo.\n\nSegundo parágrafo.\n"
        assertEquals("Primeiro parágrafo.\n\nSegundo parágrafo.", MarkdownCodec.decode("a__ev-5.md", md)?.description)
    }

    @Test
    fun `an old file name with a doubled extension still yields the id`() {
        assertEquals("ev-9", MarkdownCodec.idFromFile("2026-12-15_x__ev-9.md.md"))
    }
}
