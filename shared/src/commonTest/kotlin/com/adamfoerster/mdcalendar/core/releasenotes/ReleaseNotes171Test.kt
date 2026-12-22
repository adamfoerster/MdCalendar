package com.adamfoerster.mdcalendar.core.releasenotes

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The 1.7.1 entry: one fix, the lost folder access on Android. */
class ReleaseNotes171Test {
    @Test
    fun the_newest_entry_is_1_7_1_with_one_fix_in_every_language() {
        val note = ReleaseNotes.all.first()
        assertEquals("1.7.1", note.version)
        assertTrue(note.features.isEmpty(), "no features in 1.7.1")
        assertEquals(1, note.fixes.size, "the folder access fix")
        val fix = note.fixes.single()
        assertTrue(fix.en.isNotBlank() && fix.pt.isNotBlank() && fix.es.isNotBlank(), "all three languages: $fix")
    }
}
