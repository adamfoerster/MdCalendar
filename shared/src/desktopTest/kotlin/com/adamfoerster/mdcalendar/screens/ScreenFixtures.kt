package com.adamfoerster.mdcalendar.screens

import com.adamfoerster.mdcalendar.core.data.markdown.DuplicatePolicy
import com.adamfoerster.mdcalendar.core.data.markdown.IcsParser
import com.adamfoerster.mdcalendar.core.data.markdown.ImportTarget
import com.adamfoerster.mdcalendar.core.data.markdown.planIcsImport
import com.adamfoerster.mdcalendar.feature.importics.ImportSession
import com.adamfoerster.mdcalendar.feature.importics.ImportState
import com.adamfoerster.mdcalendar.core.domain.CalendarEvent
import com.adamfoerster.mdcalendar.core.domain.EventCategory
import com.adamfoerster.mdcalendar.core.domain.datetime.plusDays
import com.adamfoerster.mdcalendar.feature.calendar.CalendarState
import com.adamfoerster.mdcalendar.feature.calendar.DateField
import com.adamfoerster.mdcalendar.feature.calendar.EditorError
import com.adamfoerster.mdcalendar.feature.calendar.EditorState
import com.adamfoerster.mdcalendar.feature.calendar.EventForm
import com.adamfoerster.mdcalendar.feature.calendar.ViewMode
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime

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

    /** The d3 week (Dec 13-19 2026) plus an overlapping pair on Dec 17 (15:00-16:00 WORK and 15:30-16:30 uncategorised). */
    val weekEvents: List<CalendarEvent> = listOf(
        ev("w1", "Cinema", 13, 10, 0, 11, 30, cat = EventCategory.PERSONAL),
        ev("w2", "Almoço em família", 13, 12, 30, 14, 0, cat = EventCategory.FAMILY),
        ev("w3", "Daily", 14, 9, 0, 9, 30, cat = EventCategory.WORK),
        ev("w4", "Planejamento", 14, 14, 0, 15, 30, cat = EventCategory.WORK),
        CalendarEvent("w5", "Prazo NFS-e", LocalDateTime(2026, 12, 15, 0, 0), LocalDateTime(2026, 12, 16, 0, 0), allDay = true, category = EventCategory.WORK),
        ev("w6", "Daily", 15, 9, 0, 9, 30, cat = EventCategory.WORK),
        ev("w7", "Revisão de PR", 15, 10, 30, 11, 30, cat = EventCategory.WORK),
        ev("w8", "Academia", 15, 12, 30, 13, 30, cat = EventCategory.PERSONAL),
        ev("w9", "Foco: importação de ICS", 15, 14, 0, 15, 30, cat = EventCategory.STUDY),
        ev("w10", "Reunião de pais", 15, 19, 0, 20, 0, cat = EventCategory.FAMILY),
        ev("w11", "Daily", 16, 9, 0, 9, 30, cat = EventCategory.WORK),
        ev("w12", "Aula de espanhol", 16, 19, 30, 21, 0, cat = EventCategory.STUDY),
        ev("w13", "Daily", 17, 9, 0, 9, 30, cat = EventCategory.WORK),
        ev("w14", "Dentista", 17, 15, 0, 16, 0, cat = EventCategory.WORK),
        ev("w15", "Sem categoria", 17, 15, 30, 16, 30),
        CalendarEvent("w16", "Feriado", LocalDateTime(2026, 12, 18, 0, 0), LocalDateTime(2026, 12, 19, 0, 0), allDay = true, category = EventCategory.WORK),
        ev("w17", "Jantar", 18, 18, 0, 20, 0, cat = EventCategory.FAMILY),
        ev("w18", "Corrida", 19, 9, 0, 10, 0, cat = EventCategory.PERSONAL),
    )

    fun weekState(cursor: LocalDate = today, events: List<CalendarEvent> = weekEvents) =
        state(ViewMode.WEEK, events).copy(cursor = cursor, selectedDay = cursor, now = LocalTime(15, 23))

    /** The m4 day (2026-12-15): the all-day deadline and the four timed events, plus a PERSONAL one so every category shows. */
    val dayEvents: List<CalendarEvent> = events.filter { it.start.date == today && it.id in listOf("a", "b", "c", "d", "e") } +
        ev("p", "Academia", 15, 12, 30, 13, 30, cat = EventCategory.PERSONAL)

    /** The Day view of [day] (today = [todayDate], clock 15:23); [openEventId] opens the desktop panel. */
    fun dayState(
        day: LocalDate = today,
        todayDate: LocalDate = today,
        events: List<CalendarEvent> = dayEvents,
        openEventId: String? = null,
    ) = state(ViewMode.DAY, events).copy(
        today = todayDate, cursor = day, selectedDay = day, now = LocalTime(15, 23), openEventId = openEventId,
    )

    /** An event with a long title, a location, a description and an unknown frontmatter key. */
    val longEvent = CalendarEvent(
        "long1", "Reunião de pais na escola com a coordenação pedagógica",
        LocalDateTime(2026, 12, 15, 19, 0), LocalDateTime(2026, 12, 15, 20, 30),
        location = "Escola Estadual Professora Maria Aparecida · Sala 4",
        description = "Levar os documentos e a lista de materiais do próximo semestre.",
        category = EventCategory.FAMILY, extraFrontmatter = listOf("alarm: -30m"),
    )

    /** The Event screen of [event] (it is the only event, open). */
    fun eventState(event: CalendarEvent = longEvent) =
        dayState(day = event.start.date, events = listOf(event), openEventId = event.id)

    /** The editor's long values (AC24): a long title, a long location, a PERSONAL category (a unique colour on the page). */
    val editorEvent = CalendarEvent(
        "ev-editor-1", "Reunião de pais na escola com a coordenação pedagógica",
        LocalDateTime(2026, 12, 15, 19, 0), LocalDateTime(2026, 12, 15, 20, 30),
        location = "Escola Municipal · Sala 4, bloco B",
        description = "Levar os documentos e a lista de materiais do próximo semestre.",
        category = EventCategory.PERSONAL, extraFrontmatter = listOf("alarm: -30m"),
    )

    /**
     * The state with the editor open on [event]: [isNew] blanks the id, [allDay] makes it the 15th-17th all-day event,
     * [errors] and [picker] are shown as given, [firstDayOfWeek] drives the date picker grid.
     */
    fun editorState(
        event: CalendarEvent = editorEvent,
        isNew: Boolean = false,
        allDay: Boolean = false,
        errors: Set<EditorError> = emptySet(),
        picker: DateField? = null,
        firstDayOfWeek: DayOfWeek = DayOfWeek.SUNDAY,
    ): CalendarState {
        var original = if (isNew) event.copy(id = "") else event
        if (allDay) {
            val day = original.start.date
            original = original.copy(
                allDay = true, start = LocalDateTime(day, LocalTime(0, 0)), end = LocalDateTime(day.plusDays(3), LocalTime(0, 0)),
            )
        }
        return dayState(day = original.start.date, events = emptyList())
            .copy(editor = EditorState(original, EventForm.from(original), errors, picker), firstDayOfWeek = firstDayOfWeek)
    }

    // ---- the import screen (m7 / d6) ----

    const val IMPORT_LONG_FILE = "feriados-nacionais-e-pontos-facultativos-do-governo-federal-2027.ics"
    const val IMPORT_LONG_TITLE = "Confraternização Universal e Dia Mundial da Paz — feriado nacional"

    private fun rawHoliday(i: Int, title: String) = IcsParser.RawEvent(
        uid = "u$i@x", title = title, start = LocalDateTime(LocalDate(2027, 1, 1).plusDays(i), LocalTime(0, 0)),
        end = LocalDateTime(LocalDate(2027, 1, 1).plusDays(i + 1), LocalTime(0, 0)), allDay = true,
        location = null, description = null, categories = listOf("Feriado"),
    )

    private fun noteOf(r: IcsParser.RawEvent, i: Int) =
        CalendarEvent("note-$i", r.title, r.start, r.end, allDay = true, extraFrontmatter = listOf("uid: \"${r.uid}\""))

    /**
     * An open import session. [variant]: "normal" (38 events, none known), "long" (AC33: [IMPORT_LONG_FILE], 1.5 MB, 1234 events of
     * which 1200 exist, the first titles are [IMPORT_LONG_TITLE]), "empty" (0 events), "allDuplicates" (38 events, all stored, SKIP).
     */
    fun importState(variant: String, importing: Boolean = false, policy: DuplicatePolicy = DuplicatePolicy.SKIP): ImportState {
        val (name, size, raw, existing) = when (variant) {
            "normal" -> Quad("feriados-nacionais-2027.ics", 14_336L, List(38) { rawHoliday(it, "Feriado $it") }, emptyList())
            "long" -> {
                val r = List(1234) { rawHoliday(it, if (it < 5) "$IMPORT_LONG_TITLE $it" else "Feriado $it") }
                Quad(IMPORT_LONG_FILE, 1_572_864L, r, r.take(1200).mapIndexed { i, x -> noteOf(x, i) })
            }
            "empty" -> Quad("empty.ics", 60L, emptyList(), emptyList())
            "allDuplicates" -> {
                val r = List(38) { rawHoliday(it, "Feriado $it") }
                Quad("dup.ics", 14_336L, r, r.mapIndexed { i, x -> noteOf(x, i) })
            }
            else -> error("unknown import fixture $variant")
        }
        val plan = planIcsImport(raw, existing, policy, ImportTarget.FromFile)
        return ImportState(ImportSession(name, size, raw, existing, ImportTarget.FromFile, policy, plan, importing))
    }

    private data class Quad(val a: String, val b: Long, val c: List<IcsParser.RawEvent>, val d: List<CalendarEvent>)
}
