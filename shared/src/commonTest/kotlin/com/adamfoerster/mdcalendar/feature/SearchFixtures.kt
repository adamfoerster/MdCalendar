package com.adamfoerster.mdcalendar.feature

import com.adamfoerster.mdcalendar.core.domain.CalendarEvent
import com.adamfoerster.mdcalendar.core.domain.CurrentTime
import com.adamfoerster.mdcalendar.core.domain.EventCategory
import com.adamfoerster.mdcalendar.core.domain.Today
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime

/** The hand-computed search fixture of plan.md AC5: today is Tue 2026-12-15 and it is 12:00. */
object SearchFixtures {
    val today = LocalDate(2026, 12, 15)
    val time = LocalTime(12, 0)
    val now = LocalDateTime(2026, 12, 15, 12, 0)

    val fixedToday = Today { today }
    val fixedTime = CurrentTime { time }

    val ptNames = mapOf(
        EventCategory.WORK to "Trabalho",
        EventCategory.FAMILY to "Família",
        EventCategory.STUDY to "Estudo",
        EventCategory.PERSONAL to "Pessoal",
    )
    val enNames = mapOf(
        EventCategory.WORK to "Work",
        EventCategory.FAMILY to "Family",
        EventCategory.STUDY to "Study",
        EventCategory.PERSONAL to "Personal",
    )

    fun at(month: Int, day: Int, hour: Int, minute: Int) = LocalDateTime(2026, month, day, hour, minute)

    fun event(
        id: String,
        title: String,
        start: LocalDateTime,
        end: LocalDateTime,
        category: EventCategory? = null,
        location: String? = null,
        description: String? = null,
        allDay: Boolean = false,
    ) = CalendarEvent(id, title, start, end, location, description, allDay, category)

    val a = event("a", "Reunião de pais na escola", at(12, 15, 19, 0), at(12, 15, 20, 0), EventCategory.FAMILY, location = "Escola · Sala 4")
    val b = event("b", "Reunião de planejamento 2027", at(12, 17, 15, 0), at(12, 17, 16, 0), EventCategory.WORK)
    val c = event(
        "c", "Confraternização da escola", at(12, 18, 18, 0), at(12, 18, 20, 0), EventCategory.FAMILY,
        description = "Encontro de pais depois da reunião de encerramento do ano",
    )
    val d = event("d", "Reunião de alinhamento da sprint", at(12, 3, 14, 0), at(12, 3, 15, 0), EventCategory.WORK)
    val e = event("e", "Reunião de retrospectiva", at(11, 24, 10, 0), at(11, 24, 11, 0), EventCategory.WORK)
    val f = event("f", "Reunião de pais · 3º bimestre", at(11, 12, 19, 0), at(11, 12, 20, 0), EventCategory.FAMILY)
    val g = event("g", "Daily", at(12, 15, 9, 0), at(12, 15, 9, 15), EventCategory.WORK, description = "Stand-up")
    val h = event("h", "Natal", at(12, 25, 0, 0), at(12, 26, 0, 0), EventCategory.FAMILY, allDay = true)
    val i = event("i", "Revisão de PR", at(12, 15, 10, 30), at(12, 15, 11, 30), null, location = "Remoto")

    /** The nine events, deliberately not in date order. */
    val all: List<CalendarEvent> = listOf(g, a, i, h, f, c, e, b, d)
}
