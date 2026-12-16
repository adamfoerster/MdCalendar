package com.adamfoerster.mdcalendar.screens

import com.adamfoerster.mdcalendar.core.domain.CalendarEvent
import com.adamfoerster.mdcalendar.core.domain.EventCategory
import com.adamfoerster.mdcalendar.feature.calendar.CalendarState
import com.adamfoerster.mdcalendar.feature.calendar.ViewMode
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime

object ScreenFixtures {
    val today = LocalDate(2026, 12, 15)

    private fun ev(id: String, title: String, d: Int, sh: Int, sm: Int, eh: Int, em: Int, allDay: Boolean = false, cat: EventCategory? = null) =
        CalendarEvent(id, title, LocalDateTime(2026, 12, d, sh, sm), LocalDateTime(2026, 12, d, eh, em), allDay = allDay, category = cat)

    val events = listOf(
        // The real domain shape: an all-day event ends at 00:00 of the day after (exclusive).
        CalendarEvent("a", "Prazo: emitir NFS-e", LocalDateTime(2026, 12, 15, 0, 0), LocalDateTime(2026, 12, 16, 0, 0), allDay = true, category = EventCategory.WORK),
        ev("b", "Daily · FullStack Labs", 15, 9, 0, 9, 30, cat = EventCategory.WORK),
        ev("c", "Revisão de PR do MdCalendar", 15, 10, 30, 11, 30, cat = EventCategory.WORK),
        ev("d", "Foco: importação de ICS", 15, 14, 0, 15, 30, cat = EventCategory.STUDY),
        ev("e", "Reunião de pais na escola", 15, 19, 0, 20, 0, cat = EventCategory.FAMILY),
        ev("f", "Evento dia 3", 3, 10, 0, 11, 0, cat = EventCategory.WORK),
        ev("g", "Evento dia 12", 12, 10, 0, 11, 0, cat = EventCategory.FAMILY),
        ev("h", "Evento dia 24", 24, 10, 0, 11, 0, cat = EventCategory.FAMILY),
        ev("i", "Sem categoria", 8, 10, 0, 11, 0),
    )

    fun state(mode: ViewMode) = CalendarState(
        today = today, cursor = today, selectedDay = today, viewMode = mode,
        events = events, folderLabel = "Documents/vault",
    )

    fun state(mode: ViewMode, events: List<CalendarEvent>) = state(mode).copy(events = events)
}
