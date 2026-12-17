package com.adamfoerster.mdcalendar.core.releasenotes

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The 1.7.0 entry: search, plus the desktop keys line. */
class ReleaseNotes170Test {
    @Test
    fun the_newest_entry_is_1_7_0_with_two_features_in_every_language() {
        val note = ReleaseNotes.all.first()
        assertEquals("1.7.0", note.version)
        assertEquals(2, note.features.size, "search + the desktop keys")
        assertTrue(note.fixes.isEmpty(), "no fixes in 1.7.0")
        for (t in note.features) assertTrue(t.en.isNotBlank() && t.pt.isNotBlank() && t.es.isNotBlank(), "all three languages: $t")
    }

    @Test
    fun the_notes_talk_about_search_and_the_slash_key() {
        val (search, keys) = ReleaseNotes.all.first().features
        assertTrue("Search" in search.en && "busca" in search.pt && "búsqueda" in search.es, "the search line: $search")
        assertTrue("/" in keys.en && "/" in keys.pt && "/" in keys.es, "the keys line mentions the / key: $keys")
    }
}
