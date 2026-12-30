package com.adamfoerster.mdcalendar.feature

import com.adamfoerster.mdcalendar.core.i18n.Lang
import com.adamfoerster.mdcalendar.core.i18n.stringsFor
import com.adamfoerster.mdcalendar.feature.calendar.CalendarUiEvent
import com.adamfoerster.mdcalendar.feature.calendar.calendarMessage
import kotlin.test.Test
import kotlin.test.assertEquals

/** AC14: the two new one-off messages. */
class CalendarMessagesTest {
    private fun msg(e: CalendarUiEvent, lang: Lang) = calendarMessage(e, stringsFor(lang).calendar)

    @Test
    fun a_blocked_folder_change_says_why_and_how_many_wait() {
        assertEquals(
            "Folder not changed. The current folder is refusing changes (2 waiting). Check that it exists and can be written to, then try again.",
            msg(CalendarUiEvent.FolderChangeBlocked(2), Lang.EN),
        )
        assertEquals(
            "A pasta não foi trocada. A pasta atual está recusando gravações (2 aguardando). Verifique se ela existe e permite gravação e tente de novo.",
            msg(CalendarUiEvent.FolderChangeBlocked(2), Lang.PT),
        )
        assertEquals(
            "No se cambió la carpeta. La carpeta actual está rechazando cambios (2 pendientes). Comprueba que existe y permite escribir, e inténtalo de nuevo.",
            msg(CalendarUiEvent.FolderChangeBlocked(2), Lang.ES),
        )
    }

    @Test
    fun created_says_event_created_in_three_languages() {
        assertEquals("Event created", msg(CalendarUiEvent.Created, Lang.EN))
        assertEquals("Evento criado", msg(CalendarUiEvent.Created, Lang.PT))
        assertEquals("Evento creado", msg(CalendarUiEvent.Created, Lang.ES))
    }

    @Test
    fun load_failed_says_the_folder_could_not_be_read_in_three_languages() {
        assertEquals("Couldn't read the events folder.", msg(CalendarUiEvent.LoadFailed, Lang.EN))
        assertEquals("Não foi possível ler a pasta de eventos.", msg(CalendarUiEvent.LoadFailed, Lang.PT))
        assertEquals("No se pudo leer la carpeta de eventos.", msg(CalendarUiEvent.LoadFailed, Lang.ES))
    }
}
