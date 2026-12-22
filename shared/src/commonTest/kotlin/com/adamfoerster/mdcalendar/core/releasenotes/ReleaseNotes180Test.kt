package com.adamfoerster.mdcalendar.core.releasenotes

import kotlin.test.Test
import kotlin.test.assertEquals

/** The 1.8.0 entry: recurrence, `.ics` recurrence and month folders (AC12). */
class ReleaseNotes180Test {
    private val note get() = ReleaseNotes.all.single { it.version == "1.8.0" }

    @Test
    fun the_1_8_0_entry_has_the_three_planned_lines_in_english() {
        assertEquals(
            listOf(
                "Events can now repeat: every day, week, month or year, with an end date or a number of times. Monthly events can fall on a weekday, such as the first Sunday. Change or delete one date, that date and the following ones, or the whole series.",
                "Most repeating events from .ics files are now imported with all their dates.",
                "Events are saved in a folder for each month, such as 202612 for December 2026, and repeating events in the recurring folder.",
            ),
            note.features.map { it.en },
        )
    }

    @Test
    fun the_1_8_0_entry_has_the_three_planned_lines_in_portuguese() {
        assertEquals(
            listOf(
                "Agora os eventos podem se repetir: todo dia, semana, mês ou ano, com data final ou número de vezes. Os mensais podem cair em um dia da semana, como o primeiro domingo. Altere ou exclua só uma data, ela e as próximas, ou a série inteira.",
                "A maioria dos eventos recorrentes de arquivos .ics agora é importada com todas as suas datas.",
                "Os eventos são salvos em uma pasta para cada mês, como 202612 para dezembro de 2026, e os recorrentes na pasta recurring.",
            ),
            note.features.map { it.pt },
        )
    }

    @Test
    fun the_1_8_0_entry_has_the_three_planned_lines_in_spanish() {
        assertEquals(
            listOf(
                "Ahora los eventos pueden repetirse: cada día, semana, mes o año, con fecha final o número de veces. Los mensuales pueden caer en un día de la semana, como el primer domingo. Cambia o elimina solo una fecha, esa y las siguientes, o toda la serie.",
                "La mayoría de los eventos recurrentes de archivos .ics ahora se importa con todas sus fechas.",
                "Los eventos se guardan en una carpeta por mes, como 202612 para diciembre de 2026, y los recurrentes en la carpeta recurring.",
            ),
            note.features.map { it.es },
        )
    }
}
