package com.adamfoerster.mdcalendar.core.i18n

import com.adamfoerster.mdcalendar.core.releasenotes.ReleaseNotes
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * AC32 (the in-memory half): text that was saved or read with the wrong charset shows up as U+FFFD or as mojibake
 * ("Ã" followed by U+0080-U+00BF, what "ã" or "ç" become when UTF-8 is read as Latin-1). The file half is
 * `SourceEncodingTest` in desktopTest.
 */
class EncodingTest {
    private val mojibake = Regex("[ÃÂ][\u0080-¿]|â€")

    /** The offending snippet, or null when [text] is clean. */
    private fun problem(text: String): String? {
        val bad = text.indexOf('�')
        if (bad >= 0) return "U+FFFD near '" + text.substring(maxOf(0, bad - 20), minOf(text.length, bad + 20)) + "'"
        return mojibake.find(text)?.let { m -> "mojibake '" + m.value + "' near '" + text.substring(maxOf(0, m.range.first - 20), minOf(text.length, m.range.last + 20)) + "'" }
    }

    @Test
    fun the_detector_flags_replacement_characters_and_mojibake() {
        assertTrue(problem("Descri��o") != null)
        assertTrue(problem("DescriÃ§Ã£o") != null) // "Descrição" read as Latin-1
        assertTrue(problem("Evento nÃ£o") != null)
        assertTrue(problem("Itâ€™s") != null)
    }

    @Test
    fun the_detector_accepts_real_accents() {
        assertEquals(null, problem("Descrição, Início, ¿Descartar los cambios? AÇÃO Ãrea"))
    }

    @Test
    fun no_ui_string_in_any_language_has_a_replacement_character_or_mojibake() {
        for (lang in Lang.entries) {
            val text = stringsFor(lang).toString()
            assertTrue(text.length > 2000, "$lang strings were rendered (${text.length} chars)")
            assertEquals(null, problem(text), "$lang strings")
        }
    }

    @Test
    fun no_release_note_has_a_replacement_character_or_mojibake() {
        val text = ReleaseNotes.all.toString() + ReleaseNotes.title + ReleaseNotes.subtitle +
            ReleaseNotes.featuresLabel + ReleaseNotes.fixesLabel + ReleaseNotes.gotIt
        assertTrue(ReleaseNotes.all.size >= 5, "the release notes were rendered")
        assertEquals(null, problem(text), "release notes")
        assertFalse(text.contains('�'))
    }
}
