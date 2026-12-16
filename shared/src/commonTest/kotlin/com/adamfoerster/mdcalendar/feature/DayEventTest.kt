package com.adamfoerster.mdcalendar.feature

import com.adamfoerster.mdcalendar.core.domain.CalendarEvent
import com.adamfoerster.mdcalendar.core.domain.EventCategory
import com.adamfoerster.mdcalendar.core.i18n.DateFormats
import com.adamfoerster.mdcalendar.core.i18n.Lang
import com.adamfoerster.mdcalendar.core.i18n.stringsFor
import com.adamfoerster.mdcalendar.feature.calendar.CalendarUiEvent
import com.adamfoerster.mdcalendar.feature.calendar.WeekDay
import com.adamfoerster.mdcalendar.feature.calendar.calendarMessage
import com.adamfoerster.mdcalendar.feature.calendar.dayEyebrow
import com.adamfoerster.mdcalendar.feature.calendar.eventFileName
import com.adamfoerster.mdcalendar.feature.calendar.eventFrontmatter
import com.adamfoerster.mdcalendar.feature.calendar.eventWhen
import com.adamfoerster.mdcalendar.feature.calendar.formatDuration
import com.adamfoerster.mdcalendar.feature.calendar.layoutTimed
import com.adamfoerster.mdcalendar.feature.calendar.scrollStartHour
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class DayEventTest {
    private val dec15 = LocalDate(2026, 12, 15)
    private val pt = stringsFor(Lang.PT)
    private val en = stringsFor(Lang.EN)
    private val es = stringsFor(Lang.ES)

    private fun timed(id: String, sh: Int, sm: Int, eh: Int, em: Int, d: Int = 15) = CalendarEvent(
        id, "T$id", LocalDateTime(2026, 12, d, sh, sm), LocalDateTime(2026, 12, d, eh, em),
    )

    @Test
    fun `eyebrow is the long weekday and adds today only on today`() {
        assertEquals("Terça · Hoje", dayEyebrow(pt.common, dec15, dec15))
        assertEquals("Tuesday · Today", dayEyebrow(en.common, dec15, dec15))
        assertEquals("Martes · Hoy", dayEyebrow(es.common, dec15, dec15))
        assertEquals("Quarta", dayEyebrow(pt.common, LocalDate(2026, 12, 16), dec15))
        assertEquals("Wednesday · Today", dayEyebrow(en.common, LocalDate(2026, 9, 30), LocalDate(2026, 9, 30)))
        assertEquals("Miércoles · Hoy", dayEyebrow(es.common, LocalDate(2026, 9, 30), LocalDate(2026, 9, 30)))
    }

    @Test
    fun `day month reads naturally in each language`() {
        assertEquals("15 de dezembro", DateFormats.dayMonth(pt.common, dec15))
        assertEquals("December 15", DateFormats.dayMonth(en.common, dec15))
        assertEquals("15 de diciembre", DateFormats.dayMonth(es.common, dec15))
        assertEquals("30 de setembro", DateFormats.dayMonth(pt.common, LocalDate(2026, 9, 30)))
    }

    @Test
    fun `full day heading has weekday day month and year`() {
        assertEquals("Terça, 15 de dezembro de 2026", DateFormats.fullDayHeading(pt.common, dec15))
        assertEquals("Tuesday, December 15, 2026", DateFormats.fullDayHeading(en.common, dec15))
        assertEquals("Martes, 15 de diciembre de 2026", DateFormats.fullDayHeading(es.common, dec15))
    }

    @Test
    fun `a single day timed event shows the heading and the range with its duration`() {
        val e = timed("1", 19, 0, 20, 0)
        assertEquals("Terça, 15 de dezembro de 2026" to "19:00 – 20:00 · 1 h", eventWhen(e, pt))
        assertEquals("Tuesday, December 15, 2026" to "19:00 – 20:00 · 1 h", eventWhen(e, en))
        assertEquals("Martes, 15 de diciembre de 2026" to "19:00 – 20:00 · 1 h", eventWhen(e, es))
    }

    @Test
    fun `a zero length event shows only its start`() {
        val e = timed("1", 19, 0, 19, 0)
        assertEquals("Terça, 15 de dezembro de 2026" to "19:00", eventWhen(e, pt))
    }

    @Test
    fun `an all day event on one day shows the heading and the all day label`() {
        val e = CalendarEvent("a", "A", LocalDateTime(2026, 12, 15, 0, 0), LocalDateTime(2026, 12, 16, 0, 0), allDay = true)
        assertEquals("Terça, 15 de dezembro de 2026" to "Dia inteiro", eventWhen(e, pt))
        assertEquals("Tuesday, December 15, 2026" to "All day", eventWhen(e, en))
        assertEquals("Martes, 15 de diciembre de 2026" to "Todo el día", eventWhen(e, es))
    }

    @Test
    fun `an all day event over three days shows the range with the year (end is exclusive)`() {
        val e = CalendarEvent("a", "A", LocalDateTime(2026, 12, 15, 0, 0), LocalDateTime(2026, 12, 18, 0, 0), allDay = true)
        assertEquals("15 – 17 dez 2026" to "Dia inteiro", eventWhen(e, pt))
        assertEquals("Dec 15 – 17, 2026" to "All day", eventWhen(e, en))
        assertEquals("15 – 17 dic 2026" to "Todo el día", eventWhen(e, es))
    }

    @Test
    fun `a timed event crossing midnight shows the date range and the total duration`() {
        val e = CalendarEvent("a", "A", LocalDateTime(2026, 12, 15, 22, 0), LocalDateTime(2026, 12, 16, 1, 30))
        assertEquals("15 – 16 dez 2026" to "22:00 – 01:30 · 3 h 30 min", eventWhen(e, pt))
        assertEquals("Dec 15 – 16, 2026" to "22:00 – 01:30 · 3 h 30 min", eventWhen(e, en))
    }

    @Test
    fun `durations are written in minutes and hours`() {
        for (s in listOf(pt, en, es)) {
            assertEquals("30 min", formatDuration(30, s))
            assertEquals("1 h", formatDuration(60, s))
            assertEquals("1 h 30 min", formatDuration(90, s))
            assertEquals("25 h", formatDuration(1500, s))
        }
    }

    @Test
    fun `the file name is the one the codec writes`() {
        val e = CalendarEvent("ab12", "Reunião de pais", LocalDateTime(2026, 12, 15, 19, 0), LocalDateTime(2026, 12, 15, 20, 0))
        assertEquals("2026-12-15_reuniao-de-pais__ab12.md", eventFileName(e))
    }

    @Test
    fun `the frontmatter lines are exactly those between the fences, unknown keys included`() {
        val e = CalendarEvent(
            "ab12", "Reunião de pais", LocalDateTime(2026, 12, 15, 19, 0), LocalDateTime(2026, 12, 15, 20, 0),
            location = "Escola · Sala 4", description = "Levar documentos", category = EventCategory.FAMILY,
            extraFrontmatter = listOf("alarm: -30m"),
        )
        assertEquals(
            listOf(
                "start: 2026-12-15T19:00",
                "end: 2026-12-15T20:00",
                "location: \"Escola · Sala 4\"",
                "category: family",
                "alarm: -30m",
            ),
            eventFrontmatter(e),
        )
    }

    @Test
    fun `layout of the m4 day gives five blocks in one column`() {
        val list = listOf(
            timed("1", 9, 0, 9, 30), timed("2", 10, 30, 11, 30), timed("3", 14, 0, 15, 30),
            timed("4", 19, 0, 20, 0), timed("5", 21, 0, 22, 0),
        )
        val blocks = layoutTimed(dec15, list)
        assertEquals(5, blocks.size)
        assertTrue(blocks.all { it.columns == 1 }, "no overlaps: every block is alone in its column")
    }

    private fun day(vararg timed: CalendarEvent) = WeekDay(dec15, true, true, emptyList(), timed.toList())

    @Test
    fun `the timeline opens at 7 unless an event starts earlier`() {
        assertEquals(7, scrollStartHour(listOf(day(timed("1", 9, 0, 10, 0)))))
        assertEquals(6, scrollStartHour(listOf(day(timed("1", 6, 30, 7, 0), timed("2", 9, 0, 10, 0)))))
    }

    @Test
    fun `the new one-off events have a message in every language`() {
        assertEquals("Event deleted", calendarMessage(CalendarUiEvent.Deleted, en.calendar))
        assertEquals("Evento excluído", calendarMessage(CalendarUiEvent.Deleted, pt.calendar))
        assertEquals("Evento eliminado", calendarMessage(CalendarUiEvent.Deleted, es.calendar))
        assertEquals("Couldn't delete the event", calendarMessage(CalendarUiEvent.DeleteFailed, en.calendar))
        assertEquals("Não foi possível excluir o evento", calendarMessage(CalendarUiEvent.DeleteFailed, pt.calendar))
        assertEquals("No se pudo eliminar el evento", calendarMessage(CalendarUiEvent.DeleteFailed, es.calendar))
    }

    @Test
    fun `the day and event strings exist in all three languages`() {
        assertEquals(listOf("Previous day", "Dia anterior", "Día anterior"), listOf(en, pt, es).map { it.calendar.previousDay })
        assertEquals(listOf("Next day", "Próximo dia", "Día siguiente"), listOf(en, pt, es).map { it.calendar.nextDay })
        assertEquals(listOf("Event", "Evento", "Evento"), listOf(en, pt, es).map { it.event.title })
        assertEquals(listOf("Back", "Voltar", "Atrás"), listOf(en, pt, es).map { it.event.back })
        assertEquals(listOf("Edit", "Editar", "Editar"), listOf(en, pt, es).map { it.event.editShort })
        assertEquals(listOf("File in vault", "Arquivo no vault", "Archivo en el vault"), listOf(en, pt, es).map { it.event.fileInVault })
        assertEquals(
            listOf("Delete this event?", "Excluir este evento?", "¿Eliminar este evento?"),
            listOf(en, pt, es).map { it.event.deleteTitle },
        )
        // The confirmation names the event, never the generated file name (the real note may be named differently).
        val event = CalendarEvent(
            "ab12", "Reunião de pais", LocalDateTime(2026, 12, 15, 19, 0), LocalDateTime(2026, 12, 15, 20, 0),
        )
        for ((lang, s) in listOf(Lang.EN to en, Lang.PT to pt, Lang.ES to es)) {
            assertTrue("{title}" in s.event.deleteBody, "$lang: deleteBody has a {title} placeholder")
            assertTrue("{file}" !in s.event.deleteBody, "$lang: deleteBody has no {file} placeholder")
            val shown = s.event.deleteBody.replace("{title}", event.title)
            assertTrue(event.title in shown, "$lang: the confirmation shows the title")
            assertTrue(eventFileName(event) !in shown && "ab12" !in shown, "$lang: the confirmation does not show the file name")
        }
    }
}
