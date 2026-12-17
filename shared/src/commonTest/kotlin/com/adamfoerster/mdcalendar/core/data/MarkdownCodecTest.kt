package com.adamfoerster.mdcalendar.core.data

import com.adamfoerster.mdcalendar.core.data.markdown.MarkdownCodec
import com.adamfoerster.mdcalendar.core.domain.CalendarEvent
import com.adamfoerster.mdcalendar.core.domain.EventCategory
import kotlinx.datetime.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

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

    private fun roundTrip(e: CalendarEvent) = MarkdownCodec.decode(MarkdownCodec.fileNameFor(e), MarkdownCodec.encode(e))

    private fun decode(md: String) = MarkdownCodec.decode("a__ev-1.md", md)

    private val header = "---\nstart: 2026-12-15T09:00\n"

    // ---- format 2: encode -------------------------------------------------------------------------------------------

    @Test
    fun `encode writes frontmatter with the category`() {
        val expected = "---\nstart: 2026-12-15T09:00\nend: 2026-12-15T10:30\nlocation: \"Sala 1\"\ncategory: work\n---\n# Dentista\n\nLevar exames.\n"
        assertEquals(expected, MarkdownCodec.encode(event.copy(category = EventCategory.WORK)))
    }

    @Test
    fun `encode leaves out a blank location and a missing category`() {
        val expected = "---\nstart: 2026-12-15T09:00\nend: 2026-12-15T10:30\n---\n# Dentista\n\nLevar exames.\n"
        assertEquals(expected, MarkdownCodec.encode(event.copy(location = null)))
        assertEquals(expected, MarkdownCodec.encode(event.copy(location = "  ")))
    }

    @Test
    fun `encode without a description ends right after the title`() {
        val e = event.copy(location = null, description = null)
        assertEquals("---\nstart: 2026-12-15T09:00\nend: 2026-12-15T10:30\n---\n# Dentista\n", MarkdownCodec.encode(e))
    }

    @Test
    fun `a one day all-day event is written without end`() {
        val e = CalendarEvent("ev-1", "Natal", at(2026, 12, 25, 0, 0), at(2026, 12, 26, 0, 0), allDay = true)
        assertEquals("---\nstart: 2026-12-25\nallDay: true\n---\n# Natal\n", MarkdownCodec.encode(e))
        assertEquals(e, roundTrip(e))
    }

    @Test
    fun `a three day all-day event stores the inclusive last day`() {
        val e = CalendarEvent("ev-1", "Viagem", at(2026, 12, 24, 0, 0), at(2026, 12, 27, 0, 0), allDay = true)
        assertEquals("---\nstart: 2026-12-24\nend: 2026-12-26\nallDay: true\n---\n# Viagem\n", MarkdownCodec.encode(e))
        val decoded = decode("---\nstart: 2026-12-24\nend: 2026-12-26\nallDay: true\n---\n# Viagem\n")
        assertEquals(at(2026, 12, 24, 0, 0), decoded?.start)
        assertEquals(at(2026, 12, 27, 0, 0), decoded?.end)
        assertEquals(e, roundTrip(e))
    }

    @Test
    fun `a location with quotes and a colon is written as a quoted string`() {
        val e = event.copy(location = "Sala \"A\": 2")
        assertTrue(MarkdownCodec.encode(e).contains("location: \"Sala \\\"A\\\": 2\"\n"))
        assertEquals(e, roundTrip(e))
    }

    // ---- format 2: round trips --------------------------------------------------------------------------------------

    @Test
    fun `every category survives a round trip`() {
        EventCategory.entries.forEach { c ->
            val e = event.copy(category = c)
            assertEquals(e, roundTrip(e), "$c")
        }
        assertEquals(4, EventCategory.entries.size)
    }

    @Test
    fun `category keys are written in lower case`() {
        val keys = EventCategory.entries.map { c ->
            MarkdownCodec.encode(event.copy(category = c)).lines().first { it.startsWith("category:") }
        }
        assertEquals(listOf("category: work", "category: family", "category: study", "category: personal"), keys)
    }

    @Test
    fun `no category, all-day with location and no description survive a round trip`() {
        assertEquals(event, roundTrip(event))
        val allDay = event.copy(allDay = true, start = at(2026, 12, 25, 0, 0), end = at(2026, 12, 26, 0, 0), description = null)
        assertEquals(allDay, roundTrip(allDay))
        val noDescription = event.copy(description = null)
        assertEquals(noDescription, roundTrip(noDescription))
    }

    // ---- legacy (0.4.0) bullet notes are still read -----------------------------------------------------------------

    @Test
    fun `legacy bullet note is read`() {
        val md = "# Dentista\n\n- Início: 2026-12-15 09:00\n- Fim: 2026-12-15 10:30\n- Local: Sala 1\n\nLevar exames.\n\n"
        assertEquals(event, MarkdownCodec.decode(MarkdownCodec.fileNameFor(event), md))
    }

    @Test
    fun `legacy all-day note is read and re-encoded as format 2`() {
        val md = "# Natal\n\n- Início: 2026-12-25 00:00\n- Fim: 2026-12-26 00:00\n- Dia inteiro: Sim\n- Local: Casa\n\nCeia.\n"
        val e = decode(md)!!
        assertEquals(at(2026, 12, 25, 0, 0), e.start)
        assertEquals(at(2026, 12, 26, 0, 0), e.end)
        assertTrue(e.allDay)
        assertEquals("Casa", e.location)
        assertEquals("Ceia.", e.description)
        assertEquals("---\nstart: 2026-12-25\nallDay: true\nlocation: \"Casa\"\n---\n# Natal\n\nCeia.\n", MarkdownCodec.encode(e))
    }

    @Test
    fun `legacy note re-encoded is format 2 and decodes to the same event`() {
        val md = "# Dentista\n\n- Início: 2026-12-15 09:00\n- Fim: 2026-12-15 10:30\n- Local: Sala 1\n\nLevar exames.\n\n"
        val e = decode(md)!!
        assertTrue(MarkdownCodec.encode(e).startsWith("---\nstart: 2026-12-15T09:00\n"))
        assertEquals(e, decode(MarkdownCodec.encode(e)))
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
    fun `legacy an end before the start falls back to one hour`() {
        val md = "# Volta no tempo\n\n- Início: 2026-12-15 09:00\n- Fim: 2026-12-15 08:00\n"
        assertEquals(at(2026, 12, 15, 10, 0), MarkdownCodec.decode("a__ev-3.md", md)?.end)
    }

    @Test
    fun `legacy the metadata bullets are not the description`() {
        val md = "# Sem descrição\n\n- Início: 2026-12-15 09:00\n- Fim: 2026-12-15 10:00\n"
        assertNull(MarkdownCodec.decode("a__ev-4.md", md)?.description)
    }

    @Test
    fun `legacy a multi-paragraph description is kept whole`() {
        val md = "# Longa\n\n- Início: 2026-12-15 09:00\n- Fim: 2026-12-15 10:00\n\nPrimeiro parágrafo.\n\nSegundo parágrafo.\n"
        assertEquals("Primeiro parágrafo.\n\nSegundo parágrafo.", MarkdownCodec.decode("a__ev-5.md", md)?.description)
    }

    // ---- lenient read -----------------------------------------------------------------------------------------------

    @Test
    fun `key names are case-insensitive and a space separates date and time`() {
        val e = decode("---\nStart: 2026-12-15 09:00\n---\n# T\n")!!
        assertEquals(at(2026, 12, 15, 9, 0), e.start)
        assertEquals(at(2026, 12, 15, 10, 0), e.end)
    }

    @Test
    fun `a quoted start with seconds and a zone keeps the wall clock time`() {
        val e = decode("---\nstart: \"2026-12-15T09:00:00Z\"\n---\n# T\n")!!
        assertEquals(at(2026, 12, 15, 9, 0), e.start)
    }

    @Test
    fun `a date-only start without allDay is an all-day event`() {
        val e = decode("---\nstart: 2026-12-25\n---\n# T\n")!!
        assertTrue(e.allDay)
        assertEquals(at(2026, 12, 25, 0, 0), e.start)
        assertEquals(at(2026, 12, 26, 0, 0), e.end)
    }

    @Test
    fun `allDay accepts Yes in any case`() {
        val e = decode("---\nstart: 2026-12-25T00:00\nallDay: Yes\n---\n# T\n")!!
        assertTrue(e.allDay)
        assertEquals(at(2026, 12, 26, 0, 0), e.end)
    }

    @Test
    fun `category accepts aliases, quotes and any case`() {
        fun cat(value: String) = decode("${header}category: $value\n---\n# T\n")?.category
        assertEquals(EventCategory.WORK, cat("Trabalho"))
        assertEquals(EventCategory.FAMILY, cat("\"family\""))
        assertEquals(EventCategory.STUDY, cat("estudio"))
        assertEquals(EventCategory.PERSONAL, cat("pessoal"))
        assertEquals(EventCategory.FAMILY, cat("Família"))
    }

    @Test
    fun `CRLF line endings are read`() {
        val md = "---\r\nstart: 2026-12-15T09:00\r\nend: 2026-12-15T10:30\r\ncategory: work\r\n---\r\n# Dentista\r\n\r\nLevar exames.\r\n"
        val e = decode(md)!!
        assertEquals("Dentista", e.title)
        assertEquals(at(2026, 12, 15, 10, 30), e.end)
        assertEquals(EventCategory.WORK, e.category)
        assertEquals("Levar exames.", e.description)
    }

    @Test
    fun `a byte order mark before the frontmatter is ignored`() {
        val e = decode("﻿---\nstart: 2026-12-15T09:00\n---\n# T\n")!!
        assertEquals("T", e.title)
        assertEquals(at(2026, 12, 15, 9, 0), e.start)
    }

    @Test
    fun `an end before the start falls back to one hour`() {
        val e = decode("---\nstart: 2026-12-15T09:00\nend: 2026-12-15T08:00\n---\n# T\n")!!
        assertEquals(at(2026, 12, 15, 10, 0), e.end)
    }

    // ---- unknown keys are preserved ---------------------------------------------------------------------------------

    @Test
    fun `unknown keys and prose round-trip byte for byte`() {
        val md = "---\nstart: 2026-12-17T19:30\nend: 2026-12-17T21:00\ncategory: study\ntags: [igreja]\naliases:\n  - Estudo\n---\n# Estudo bíblico\n\nLer Romanos 8.\n\nSegundo parágrafo.\n"
        val e = decode(md)!!
        assertEquals(listOf("tags: [igreja]", "aliases:", "  - Estudo"), e.extraFrontmatter)
        assertEquals(EventCategory.STUDY, e.category)
        assertEquals(md, MarkdownCodec.encode(e))
    }

    @Test
    fun `an unrecognised category is kept exactly once`() {
        val md = "---\nstart: 2026-12-15T09:00\nend: 2026-12-15T10:00\ncategory: health\ntags: [x]\n---\n# T\n"
        val e = decode(md)!!
        assertNull(e.category)
        assertEquals(md, MarkdownCodec.encode(e))
    }

    @Test
    fun `setting a category replaces the preserved one and keeps the other unknown keys`() {
        val md = "---\nstart: 2026-12-15T09:00\nend: 2026-12-15T10:00\ncategory: health\ntags: [x]\n---\n# T\n"
        val e = decode(md)!!.copy(category = EventCategory.FAMILY)
        assertEquals(
            "---\nstart: 2026-12-15T09:00\nend: 2026-12-15T10:00\ncategory: family\ntags: [x]\n---\n# T\n",
            MarkdownCodec.encode(e),
        )
    }

    @Test
    fun `a comment in the frontmatter is not the title`() {
        val e = decode("---\n# nota\nstart: 2026-12-15T09:00\n---\n# Real\n")!!
        assertEquals("Real", e.title)
        assertEquals(listOf("# nota"), e.extraFrontmatter)
    }

    @Test
    fun `an unterminated frontmatter does not crash`() {
        assertNull(decode("---\nstart: 2026-12-15T09:00\n# T\n"))
    }

    // ---- blank lines inside the frontmatter (review round 1, MUST) --------------------------------------------------

    @Test
    fun `a blank line between known keys does not hide them`() {
        val e = decode("---\nstart: 2026-12-15T09:00\n\nend: 2026-12-15T10:30\n---\n# T\n")!!
        assertEquals(at(2026, 12, 15, 9, 0), e.start)
        assertEquals(at(2026, 12, 15, 10, 30), e.end)
        assertEquals("T", e.title)
    }

    @Test
    fun `a blank line before the closing fence keeps the end time on read and on save`() {
        val md = "---\nstart: 2026-12-15T09:00\nend: 2026-12-15T10:30\n\n---\n# T\n"
        val e = decode(md)!!
        assertEquals(at(2026, 12, 15, 10, 30), e.end)
        val saved = MarkdownCodec.encode(e)
        assertTrue(saved.contains("end: 2026-12-15T10:30\n"), saved)
        assertEquals(at(2026, 12, 15, 10, 30), decode(saved)!!.end)
    }

    @Test
    fun `a blank line before an unknown block round-trips exactly`() {
        val md = "---\nstart: 2026-12-15T09:00\nend: 2026-12-15T10:00\n\naliases:\n\n  - Estudo\ntags: [x]\n---\n# T\n"
        val e = decode(md)!!
        assertEquals(at(2026, 12, 15, 10, 0), e.end)
        assertEquals(md, MarkdownCodec.encode(e))
    }

    @Test
    fun `a legacy note that obsidian later gave a frontmatter keeps its bullets and the extra keys`() {
        val md = "---\ntags: x\n---\n# T\n\n- Início: 2026-12-15 09:00\n- Fim: 2026-12-15 10:30\n"
        val e = decode(md)!!
        assertEquals("T", e.title)
        assertEquals(at(2026, 12, 15, 9, 0), e.start)
        assertEquals(at(2026, 12, 15, 10, 30), e.end)
        assertEquals(listOf("tags: x"), e.extraFrontmatter)
        val saved = MarkdownCodec.encode(e)
        assertTrue(saved.contains("tags: x"), saved)
        val again = decode(saved)!!
        assertEquals(e.start, again.start)
        assertEquals(e.end, again.end)
        assertEquals(listOf("tags: x"), again.extraFrontmatter)
    }

    @Test
    fun `an unparseable start with no bullets is skipped`() {
        assertNull(decode("---\nstart: amanhã\n---\n# T\n"))
    }

    @Test
    fun `category labels from an ics are written under the category key`() {
        assertEquals(listOf("category: \"Holiday\""), MarkdownCodec.categoryLabelLines(listOf("Holiday")))
        assertEquals(listOf("category: [\"Holiday\", \"Trip\"]"), MarkdownCodec.categoryLabelLines(listOf("Holiday", "Trip")))
    }

    // ---- file names (unchanged) -------------------------------------------------------------------------------------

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
    fun `an old file name with a doubled extension still yields the id`() {
        assertEquals("ev-9", MarkdownCodec.idFromFile("2026-12-15_x__ev-9.md.md"))
    }

    @Test
    fun `decoded event carries the id from the file name`() {
        assertNotNull(decode("---\nstart: 2026-12-15T09:00\n---\n# T\n"))
        assertEquals("ev-1", decode("---\nstart: 2026-12-15T09:00\n---\n# T\n")?.id)
    }

    // ---- the `uid` key written by the .ics import (1.6.0) ---------------------------------------------------------

    @Test
    fun `a uid line in the extra frontmatter is written as uid colon quoted and survives a round trip with unknown keys and prose`() {
        val md = "---\nstart: 2027-01-01\nallDay: true\nalarm: -30m\nuid: \"a@x\"\n---\n# Ano Novo\n\nTexto livre.\n"
        val e = decode(md)!!
        assertEquals(listOf("alarm: -30m", "uid: \"a@x\""), e.extraFrontmatter)
        assertEquals(md, MarkdownCodec.encode(e))
        val again = decode(MarkdownCodec.encode(e.copy(title = "Ano Novo 2")))!!
        assertEquals(listOf("alarm: -30m", "uid: \"a@x\""), again.extraFrontmatter)
        assertEquals("Texto livre.", again.description)
    }

    @Test
    fun `a new event with a uid line writes it quoted after the known keys`() {
        val e = CalendarEvent(
            "ev-1", "Carnaval", at(2027, 2, 8, 0, 0), at(2027, 2, 9, 0, 0), allDay = true,
            extraFrontmatter = listOf("uid: \"b@x\""),
        )
        assertEquals("---\nstart: 2027-02-08\nallDay: true\nuid: \"b@x\"\n---\n# Carnaval\n", MarkdownCodec.encode(e))
        assertEquals(e.extraFrontmatter, roundTrip(e)!!.extraFrontmatter)
    }
}
