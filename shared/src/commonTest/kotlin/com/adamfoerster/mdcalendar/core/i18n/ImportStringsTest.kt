package com.adamfoerster.mdcalendar.core.i18n

import com.adamfoerster.mdcalendar.core.data.markdown.ImportOutcome
import com.adamfoerster.mdcalendar.feature.importics.formatFileSize
import com.adamfoerster.mdcalendar.feature.importics.importMessage
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

/**
 * AC10-12 and AC31: file sizes, the short date with year, the result message and the `importIcs` string group.
 * Assumed API: `formatFileSize(bytes: Long, decimalSeparator: String)` and `importMessage(outcome, total, strings: ImportStrings)`
 * in `feature.importics`; `Strings.importIcs: ImportStrings`; `DateFormats.shortDateWithYear(common, date)`.
 */
class ImportStringsTest {
    private val en = stringsFor(Lang.EN)
    private val pt = stringsFor(Lang.PT)
    private val es = stringsFor(Lang.ES)

    @Test
    fun file_sizes_use_bytes_kb_and_mb_with_half_up_rounding() {
        val expected = listOf(
            0L to "0 B", 900L to "900 B", 1023L to "1023 B", 1024L to "1 KB", 14_336L to "14 KB",
            14_847L to "15 KB", 1_048_576L to "1 MB", 1_572_864L to "1.5 MB",
        )
        for ((bytes, text) in expected) assertEquals(text, formatFileSize(bytes, "."), "$bytes")
        assertEquals("1,5 MB", formatFileSize(1_572_864L, ","))
        assertEquals("1 MB", formatFileSize(1_048_576L, ","), "a trailing ,0 is dropped")
    }

    @Test
    fun the_decimal_separator_comes_from_the_language() {
        assertEquals(listOf(".", ",", ","), listOf(en, pt, es).map { it.importIcs.decimalSeparator })
    }

    @Test
    fun the_short_date_with_year_is_per_language() {
        val d = LocalDate(2027, 1, 1)
        assertEquals("Jan 1, 2027", DateFormats.shortDateWithYear(en.common, d))
        assertEquals("1 jan 2027", DateFormats.shortDateWithYear(pt.common, d))
        assertEquals("1 ene 2027", DateFormats.shortDateWithYear(es.common, d))
    }

    @Test
    fun the_result_message_says_what_was_imported_updated_and_not_saved() {
        fun m(lang: Lang, c: Int, u: Int, f: Int, total: Int) = importMessage(ImportOutcome(c, u, f), total, stringsFor(lang).importIcs)
        assertEquals("1 event imported.", m(Lang.EN, 1, 0, 0, 1))
        assertEquals("38 events imported.", m(Lang.EN, 38, 0, 0, 38))
        assertEquals("2 events imported, 1 updated.", m(Lang.EN, 2, 1, 0, 3))
        assertEquals("30 of 38 events imported; 8 could not be saved.", m(Lang.EN, 30, 0, 8, 38))
        assertEquals("1 evento importado.", m(Lang.PT, 1, 0, 0, 1))
        assertEquals("38 eventos importados.", m(Lang.PT, 38, 0, 0, 38))
        assertEquals("2 eventos importados, 1 atualizado.", m(Lang.PT, 2, 1, 0, 3))
        assertEquals("30 de 38 eventos importados; 8 não puderam ser salvos.", m(Lang.PT, 30, 0, 8, 38))
        assertEquals("Se importó 1 evento.", m(Lang.ES, 1, 0, 0, 1))
        assertEquals("Se importaron 38 eventos.", m(Lang.ES, 38, 0, 0, 38))
        assertEquals("2 eventos importados, 1 actualizado.", m(Lang.ES, 2, 1, 0, 3))
        assertEquals("30 de 38 eventos importados; 8 no se pudieron guardar.", m(Lang.ES, 30, 0, 8, 38))
    }

    @Test
    fun the_texts_match_the_plan_table_in_three_languages() {
        fun row(vararg v: String) = v.toList()
        val expected: Map<String, List<String>> = mapOf(
            "title" to row("Import .ics file", "Importar arquivo .ics", "Importar archivo .ics"),
            "eyebrow" to row("Import", "Importar", "Importar"),
            "heading" to row(".ics file", "Arquivo .ics", "Archivo .ics"),
            "close" to row("Close", "Fechar", "Cerrar"),
            "change" to row("Change", "Trocar", "Cambiar"),
            "target" to row("Target calendar", "Calendário de destino", "Calendario de destino"),
            "targetFromFile" to row("As in the file", "Como no arquivo", "Como en el archivo"),
            "ifExists" to row("If the event already exists", "Se o evento já existir", "Si el evento ya existe"),
            "skipDuplicates" to row("Skip duplicates", "Ignorar duplicados", "Omitir duplicados"),
            "updateExisting" to row("Update the existing ones", "Atualizar os existentes", "Actualizar los existentes"),
            "createCopy" to row("Create a copy", "Criar uma cópia", "Crear una copia"),
            "preview" to row("Preview", "Prévia", "Vista previa"),
            "colDate" to row("Date", "Data", "Fecha"),
            "colEvent" to row("Event", "Evento", "Evento"),
            "colFile" to row("File created", "Arquivo criado", "Archivo creado"),
            "alreadyExists" to row("Already exists", "Já existe", "Ya existe"),
            "allDuplicates" to row(
                "All the events in this file are already in your calendar.",
                "Todos os eventos deste arquivo já estão no seu calendário.",
                "Todos los eventos de este archivo ya están en tu calendario.",
            ),
            "importOne" to row("Import 1 event", "Importar 1 evento", "Importar 1 evento"),
            "nothingToImport" to row("Nothing to import", "Nada para importar", "Nada que importar"),
            "importing" to row("Importing…", "Importando…", "Importando…"),
            "failed" to row(
                "Couldn't import the events. Nothing was changed.",
                "Não foi possível importar os eventos. Nada foi alterado.",
                "No se pudieron importar los eventos. No se cambió nada.",
            ),
            "duplicatesFoundOne" to row("1 duplicate found", "1 duplicado encontrado", "1 duplicado encontrado"),
        )
        val read: Map<String, (ImportStrings) -> String> = mapOf(
            "title" to { g -> g.title }, "eyebrow" to { g -> g.eyebrow }, "heading" to { g -> g.heading },
            "close" to { g -> g.close }, "change" to { g -> g.change }, "target" to { g -> g.target },
            "targetFromFile" to { g -> g.targetFromFile }, "ifExists" to { g -> g.ifExists },
            "skipDuplicates" to { g -> g.skipDuplicates }, "updateExisting" to { g -> g.updateExisting },
            "createCopy" to { g -> g.createCopy }, "preview" to { g -> g.preview }, "colDate" to { g -> g.colDate },
            "colEvent" to { g -> g.colEvent }, "colFile" to { g -> g.colFile }, "alreadyExists" to { g -> g.alreadyExists },
            "allDuplicates" to { g -> g.allDuplicates }, "importOne" to { g -> g.importOne },
            "nothingToImport" to { g -> g.nothingToImport }, "importing" to { g -> g.importing },
            "failed" to { g -> g.failed }, "duplicatesFoundOne" to { g -> g.duplicatesFoundOne },
        )
        assertEquals(expected.keys, read.keys)
        for ((key, want) in expected) assertEquals(want, listOf(en, pt, es).map { read.getValue(key)(it.importIcs) }, key)
    }

    @Test
    fun placeholders_are_filled_in_the_three_languages() {
        assertEquals("38 events · 14 KB", en.importIcs.fileSummary.fill("events" to "38 events", "size" to "14 KB"))
        assertEquals("4 of 38", en.importIcs.previewCount.fill("shown" to 4, "total" to 38))
        assertEquals("4 de 38", pt.importIcs.previewCount.fill("shown" to 4, "total" to 38))
        assertEquals("4 de 38", es.importIcs.previewCount.fill("shown" to 4, "total" to 38))
        assertEquals("Import 1234 events", en.importIcs.importN.fill("n" to 1234))
        assertEquals("Importar 1234 eventos", pt.importIcs.importN.fill("n" to 1234))
        assertEquals("Importar 1234 eventos", es.importIcs.importN.fill("n" to 1234))
        assertEquals("1200 duplicates found", en.importIcs.duplicatesFound.fill("n" to 1200))
        assertEquals("1200 duplicados encontrados", pt.importIcs.duplicatesFound.fill("n" to 1200))
        assertEquals("Each event becomes a .md note in Documents/vault.", en.importIcs.whereInfo.fill("folder" to "Documents/vault"))
        assertEquals("Cada evento vira uma nota .md em Documents/vault.", pt.importIcs.whereInfo.fill("folder" to "Documents/vault"))
        assertEquals("Cada evento se convierte en una nota .md en Documents/vault.", es.importIcs.whereInfo.fill("folder" to "Documents/vault"))
    }

    @Test
    fun every_key_is_non_blank_and_the_translations_differ_where_the_word_differs() {
        for (s in listOf(en, pt, es)) {
            val g = s.importIcs
            val texts = listOf(
                g.title, g.eyebrow, g.heading, g.close, g.change, g.fileSummary, g.target, g.targetFromFile, g.ifExists,
                g.skipDuplicates, g.updateExisting, g.createCopy, g.preview, g.previewCount, g.colDate, g.colEvent, g.colFile,
                g.alreadyExists, g.duplicatesFound, g.duplicatesFoundOne, g.whereInfo, g.allDuplicates, g.importN, g.importOne,
                g.nothingToImport, g.importing, g.doneN, g.doneOne, g.doneWithUpdates, g.partial, g.failed, g.decimalSeparator,
            )
            assertTrue(texts.all { it.isNotBlank() })
        }
        assertNotEquals(en.importIcs.title, pt.importIcs.title)
        assertNotEquals(en.importIcs.skipDuplicates, es.importIcs.skipDuplicates)
        assertNotEquals(pt.importIcs.skipDuplicates, es.importIcs.skipDuplicates)
    }

    @Test
    fun the_result_message_uses_singular_and_plural_forms_for_every_count() {
        fun m(lang: Lang, c: Int, u: Int, f: Int, attempted: Int) = importMessage(ImportOutcome(c, u, f), attempted, stringsFor(lang).importIcs)
        // created, updated
        assertEquals("1 event imported, 1 updated.", m(Lang.EN, 1, 1, 0, 2))
        assertEquals("1 event imported, 3 updated.", m(Lang.EN, 1, 3, 0, 4))
        assertEquals("1 event updated.", m(Lang.EN, 0, 1, 0, 1))
        assertEquals("3 events updated.", m(Lang.EN, 0, 3, 0, 3))
        assertEquals("1 evento importado, 1 atualizado.", m(Lang.PT, 1, 1, 0, 2))
        assertEquals("1 evento importado, 3 atualizados.", m(Lang.PT, 1, 3, 0, 4))
        assertEquals("1 evento atualizado.", m(Lang.PT, 0, 1, 0, 1))
        assertEquals("3 eventos atualizados.", m(Lang.PT, 0, 3, 0, 3))
        assertEquals("1 evento importado, 1 actualizado.", m(Lang.ES, 1, 1, 0, 2))
        assertEquals("1 evento importado, 3 actualizados.", m(Lang.ES, 1, 3, 0, 4))
        assertEquals("1 evento actualizado.", m(Lang.ES, 0, 1, 0, 1))
        assertEquals("3 eventos actualizados.", m(Lang.ES, 0, 3, 0, 3))
    }

    @Test
    fun the_partial_message_counts_the_events_that_were_to_be_written_with_singular_failures() {
        fun m(lang: Lang, c: Int, f: Int, attempted: Int) = importMessage(ImportOutcome(c, 0, f), attempted, stringsFor(lang).importIcs)
        assertEquals("1 of 2 events imported; 1 could not be saved.", m(Lang.EN, 1, 1, 2))
        assertEquals("1 de 2 eventos importados; 1 não pôde ser salvo.", m(Lang.PT, 1, 1, 2))
        assertEquals("1 de 2 eventos importados; 1 no se pudo guardar.", m(Lang.ES, 1, 1, 2))
        assertEquals("30 de 38 eventos importados; 8 não puderam ser salvos.", m(Lang.PT, 30, 8, 38))
    }

    @Test
    fun the_default_folder_has_its_own_where_info_sentence_that_never_reads_in_app_folder() {
        assertEquals("Each event becomes a .md note in the app's own folder.", en.importIcs.whereInfoDefault)
        assertEquals("Cada evento vira uma nota .md na pasta própria do app.", pt.importIcs.whereInfoDefault)
        assertEquals("Cada evento se convierte en una nota .md en la carpeta propia de la app.", es.importIcs.whereInfoDefault)
        for (s in listOf(en, pt, es)) {
            assertTrue("{folder}" !in s.importIcs.whereInfoDefault)
            assertTrue(s.shell.defaultFolder !in s.importIcs.whereInfoDefault, "no '${s.shell.defaultFolder}' in the sentence")
        }
    }
}
