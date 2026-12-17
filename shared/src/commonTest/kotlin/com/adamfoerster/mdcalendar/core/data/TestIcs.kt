package com.adamfoerster.mdcalendar.core.data

import com.adamfoerster.mdcalendar.core.domain.CalendarEvent
import kotlinx.datetime.LocalDateTime

/** Hand-built `.ics` text and the vault notes it is matched against (plan AC6). */
object TestIcs {
    private fun lines(vararg l: String) = l.joinToString("\r\n")

    /** A: UID a@x 2027-01-01. B: UID b@x 2027-02-08, CATEGORIES:Feriado. C: no UID 2027-04-21. D: no DTSTART (dropped by the parser). */
    val HOLIDAYS: String = lines(
        "BEGIN:VCALENDAR", "VERSION:2.0",
        "BEGIN:VEVENT", "UID:a@x", "DTSTART;VALUE=DATE:20270101", "DTEND;VALUE=DATE:20270102", "SUMMARY:Confraternização Universal", "END:VEVENT",
        "BEGIN:VEVENT", "UID:b@x", "DTSTART;VALUE=DATE:20270208", "DTEND;VALUE=DATE:20270209", "SUMMARY:Carnaval", "CATEGORIES:Feriado", "END:VEVENT",
        "BEGIN:VEVENT", "DTSTART;VALUE=DATE:20270421", "DTEND;VALUE=DATE:20270422", "SUMMARY:Tiradentes", "END:VEVENT",
        "BEGIN:VEVENT", "UID:d@x", "SUMMARY:Sem data", "END:VEVENT",
        "END:VCALENDAR",
    )

    val HOLIDAYS_LF: String = HOLIDAYS.replace("\r\n", "\n")

    /** The same UID twice with different starts (a recurrence override): 2027-01-01 and 2027-01-02. */
    val SAME_UID_TWICE: String = lines(
        "BEGIN:VCALENDAR",
        "BEGIN:VEVENT", "UID:a@x", "DTSTART;VALUE=DATE:20270101", "DTEND;VALUE=DATE:20270102", "SUMMARY:Aula", "END:VEVENT",
        "BEGIN:VEVENT", "UID:a@x", "DTSTART;VALUE=DATE:20270102", "DTEND;VALUE=DATE:20270103", "SUMMARY:Aula", "END:VEVENT",
        "END:VCALENDAR",
    )

    /** A file with a valid VCALENDAR and no VEVENT. */
    val EMPTY: String = lines("BEGIN:VCALENDAR", "VERSION:2.0", "END:VCALENDAR")

    /** Existing note E1: a different title, the UID of A, and an unknown `alarm` key that an update must keep. */
    val E1 = CalendarEvent(
        id = "e1", title = "Ano Novo",
        start = LocalDateTime(2027, 1, 1, 0, 0), end = LocalDateTime(2027, 1, 2, 0, 0), allDay = true,
        extraFrontmatter = listOf("alarm: -30m", "uid: \"a@x\""),
    )

    /** Existing note E2: the same title and start as C, no UID. */
    val E2 = CalendarEvent(
        id = "e2", title = "Tiradentes",
        start = LocalDateTime(2027, 4, 21, 0, 0), end = LocalDateTime(2027, 4, 22, 0, 0), allDay = true,
    )
}
