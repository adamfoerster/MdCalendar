package com.adamfoerster.mdcalendar.core.i18n

import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

/** Editor strings (AC6, AC31) with the literal texts of the plan, in the three languages. */
class EditorStringsTest {
    private val en = stringsFor(Lang.EN)
    private val pt = stringsFor(Lang.PT)
    private val es = stringsFor(Lang.ES)

    @Test
    fun numeric_dates_are_zero_padded_and_ordered_per_language() {
        val d = LocalDate(2026, 12, 15)
        assertEquals("12/15/2026", DateFormats.numericDate(en.common, d))
        assertEquals("15/12/2026", DateFormats.numericDate(pt.common, d))
        assertEquals("15/12/2026", DateFormats.numericDate(es.common, d))
        assertEquals("05/03/2027", DateFormats.numericDate(pt.common, LocalDate(2027, 3, 5)))
        assertEquals("03/05/2027", DateFormats.numericDate(en.common, LocalDate(2027, 3, 5)))
    }

    @Test
    fun the_existing_editor_labels_changed() {
        assertEquals(listOf("Title", "Título", "Título"), listOf(en, pt, es).map { it.editor.titleLabel })
        assertEquals(listOf("Description", "Descrição", "Descripción"), listOf(en, pt, es).map { it.editor.description })
    }

    @Test
    fun the_until_label_is_gone() {
        for (s in listOf(en, pt, es)) assertFalse(s.editor.toString().contains("until="), s.editor.toString())
    }

    @Test
    fun the_new_editor_texts_match_the_plan() {
        fun row(vararg v: String) = v.toList()
        val expected = mapOf(
            "descriptionHint" to row("Saved as the text of the event's .md note.", "Vira o texto da nota .md do evento.", "Se guarda como el texto de la nota .md del evento."),
            "startDate" to row("Start date", "Data de início", "Fecha de inicio"),
            "startTime" to row("Start", "Início", "Inicio"),
            "endDate" to row("End date", "Data de término", "Fecha de fin"),
            "endTime" to row("End", "Fim", "Fin"),
            "calendar" to row("Calendar", "Calendário", "Calendario"),
            "invalidTime" to row("Use the format 14:30.", "Use o formato 14:30.", "Usa el formato 14:30."),
            "closeWithoutSaving" to row("Close without saving", "Fechar sem salvar", "Cerrar sin guardar"),
            "saveEvent" to row("Save event", "Salvar evento", "Guardar evento"),
            "deleteEvent" to row("Delete event", "Excluir evento", "Eliminar evento"),
            "discardTitle" to row("Discard changes?", "Descartar alterações?", "¿Descartar los cambios?"),
            "discardBody" to row("Your changes to this event will be lost.", "As alterações neste evento serão perdidas.", "Se perderán los cambios en este evento."),
            "keepEditing" to row("Keep editing", "Continuar editando", "Seguir editando"),
            "discard" to row("Discard", "Descartar", "Descartar"),
            "pickDate" to row("Choose a date", "Escolha uma data", "Elige una fecha"),
        )
        val actual = listOf(en, pt, es).map { it.editor }
        fun get(e: EditorStrings, key: String): String = when (key) {
            "descriptionHint" -> e.descriptionHint
            "startDate" -> e.startDate
            "startTime" -> e.startTime
            "endDate" -> e.endDate
            "endTime" -> e.endTime
            "calendar" -> e.calendar
            "invalidTime" -> e.invalidTime
            "closeWithoutSaving" -> e.closeWithoutSaving
            "saveEvent" -> e.saveEvent
            "deleteEvent" -> e.deleteEvent
            "discardTitle" -> e.discardTitle
            "discardBody" -> e.discardBody
            "keepEditing" -> e.keepEditing
            "discard" -> e.discard
            "pickDate" -> e.pickDate
            else -> error(key)
        }
        for ((key, texts) in expected) assertEquals(texts, actual.map { get(it, key) }, key)
    }

    @Test
    fun the_portuguese_and_spanish_words_differ_from_english_where_the_word_differs() {
        for (pick in listOf<(EditorStrings) -> String>({ it.saveEvent }, { it.deleteEvent }, { it.keepEditing }, { it.startDate })) {
            assertNotEquals(pick(en.editor), pick(pt.editor))
            assertNotEquals(pick(en.editor), pick(es.editor))
        }
    }

    @Test
    fun the_new_calendar_messages_exist() {
        assertEquals(listOf("Event created", "Evento criado", "Evento creado"), listOf(en, pt, es).map { it.calendar.eventCreated })
        assertTrue(listOf(en, pt, es).all { it.calendar.loadFailed.isNotBlank() })
    }
}
