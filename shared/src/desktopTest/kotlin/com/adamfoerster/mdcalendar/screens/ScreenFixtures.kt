package com.adamfoerster.mdcalendar.screens

import com.adamfoerster.mdcalendar.core.domain.CalendarEvent
import com.adamfoerster.mdcalendar.feature.calendar.CalendarState
import com.adamfoerster.mdcalendar.feature.calendar.ViewMode
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime

object ScreenFixtures {
    val today = LocalDate(2026, 12, 15)

    private fun ev(id: String, title: String, d: Int, sh: Int, sm: Int, eh: Int, em: Int, allDay: Boolean = false) =
        CalendarEvent(id, title, LocalDateTime(2026, 12, d, sh, sm), LocalDateTime(2026, 12, d, eh, em), allDay = allDay)

    val events = listOf(
        ev("a", "Prazo: emitir NFS-e", 15, 0, 0, 23, 59, allDay = true),
        ev("b", "Daily · FullStack Labs", 15, 9, 0, 9, 30),
        ev("c", "Revisão de PR do MdCalendar", 15, 10, 30, 11, 30),
        ev("d", "Foco: importação de ICS", 15, 14, 0, 15, 30),
        ev("e", "Reunião de pais na escola", 15, 19, 0, 20, 0),
        ev("f", "Evento dia 3", 3, 10, 0, 11, 0),
        ev("g", "Evento dia 12", 12, 10, 0, 11, 0),
        ev("h", "Evento dia 24", 24, 10, 0, 11, 0),
    )

    fun state(mode: ViewMode) = CalendarState(
        today = today, cursor = today, selectedDay = today, viewMode = mode,
        events = events, folderLabel = "Documents/vault",
    )
}
