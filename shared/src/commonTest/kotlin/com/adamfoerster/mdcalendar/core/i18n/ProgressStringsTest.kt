package com.adamfoerster.mdcalendar.core.i18n

import kotlin.test.Test
import kotlin.test.assertEquals

/** The `progress` group (plan.md step 12). */
class ProgressStringsTest {
    private fun texts(lang: Lang) = stringsFor(lang).progress.let {
        listOf(it.reading, it.readingCount, it.openingIcs, it.importingCount, it.savingCount, it.waitingOne, it.waitingN, it.writeFailing)
    }

    @Test
    fun english() = assertEquals(
        listOf(
            "Reading your events…", "Reading your events: {done} of {total}", "Reading the .ics file…",
            "Importing {done} of {total}…", "Saving to your folder: {done} of {total}",
            "1 change waiting to be saved to the folder", "{n} changes waiting to be saved to the folder",
            "Couldn't write to the folder. Your changes are kept and will be tried again.",
        ),
        texts(Lang.EN),
    )

    @Test
    fun portuguese() = assertEquals(
        listOf(
            "Lendo seus eventos…", "Lendo seus eventos: {done} de {total}", "Lendo o arquivo .ics…",
            "Importando {done} de {total}…", "Salvando na sua pasta: {done} de {total}",
            "1 alteração aguardando gravação na pasta", "{n} alterações aguardando gravação na pasta",
            "Não foi possível gravar na pasta. Suas alterações estão guardadas e haverá nova tentativa.",
        ),
        texts(Lang.PT),
    )

    @Test
    fun spanish() = assertEquals(
        listOf(
            "Leyendo tus eventos…", "Leyendo tus eventos: {done} de {total}", "Leyendo el archivo .ics…",
            "Importando {done} de {total}…", "Guardando en tu carpeta: {done} de {total}",
            "1 cambio pendiente de guardar en la carpeta", "{n} cambios pendientes de guardar en la carpeta",
            "No se pudo escribir en la carpeta. Tus cambios están guardados y se volverá a intentar.",
        ),
        texts(Lang.ES),
    )
}
