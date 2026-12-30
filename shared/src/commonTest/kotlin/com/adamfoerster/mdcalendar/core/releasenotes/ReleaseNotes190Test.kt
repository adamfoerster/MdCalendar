package com.adamfoerster.mdcalendar.core.releasenotes

import kotlin.test.Test
import kotlin.test.assertEquals

/** The 1.9.0 entry: cache, write queue, change detection and progress. */
class ReleaseNotes190Test {
    private val note get() = ReleaseNotes.all.single { it.version == "1.9.0" }

    @Test
    fun the_1_9_0_entry_has_the_four_planned_lines_in_english() {
        assertEquals(
            listOf(
                "The app opens with your events right away. Only the first time does it read the whole folder; after that, just the files that changed.",
                "Saving is instant. Your changes go to the files right after, and are kept if the folder is unavailable.",
                "Changes made in Obsidian or by a sync app show up by themselves while the calendar is open.",
                "You can now follow the progress while events are read or a .ics file is imported.",
            ),
            note.features.map { it.en },
        )
    }

    @Test
    fun the_1_9_0_entry_has_the_four_planned_lines_in_portuguese() {
        assertEquals(
            listOf(
                "O app abre já com seus eventos. Só na primeira vez ele lê a pasta inteira; depois, apenas os arquivos que mudaram.",
                "Salvar é instantâneo. Suas alterações vão para os arquivos logo em seguida e ficam guardadas se a pasta estiver indisponível.",
                "Mudanças feitas no Obsidian ou por um app de sincronização aparecem sozinhas enquanto o calendário está aberto.",
                "Agora dá para acompanhar o progresso enquanto os eventos são lidos ou um arquivo .ics é importado.",
            ),
            note.features.map { it.pt },
        )
    }

    @Test
    fun the_1_9_0_entry_has_the_four_planned_lines_in_spanish() {
        assertEquals(
            listOf(
                "La app se abre ya con tus eventos. Solo la primera vez lee toda la carpeta; después, únicamente los archivos que cambiaron.",
                "Guardar es instantáneo. Tus cambios pasan a los archivos enseguida y se conservan si la carpeta no está disponible.",
                "Los cambios hechos en Obsidian o por una app de sincronización aparecen solos mientras el calendario está abierto.",
                "Ahora puedes seguir el progreso mientras se leen los eventos o se importa un archivo .ics.",
            ),
            note.features.map { it.es },
        )
    }
}
