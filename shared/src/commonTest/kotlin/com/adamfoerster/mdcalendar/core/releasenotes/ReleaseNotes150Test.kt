package com.adamfoerster.mdcalendar.core.releasenotes

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** 1.5.0 is the newest entry: the new editor, plus the two fixes (double save, a failed write no longer loses the note). */
class ReleaseNotes150Test {
    @Test
    fun the_newest_entry_is_1_5_0_with_a_feature_and_two_fixes_in_every_language() {
        val note = ReleaseNotes.all.first()
        assertEquals("1.5.0", note.version)
        assertTrue(note.features.isNotEmpty(), "a feature note")
        assertTrue(note.fixes.size >= 2, "double save + the write-before-delete fix: ${note.fixes.size}")
        for (t in note.features + note.fixes) {
            assertTrue(t.en.isNotBlank() && t.pt.isNotBlank() && t.es.isNotBlank(), "all three languages: $t")
        }
    }

    @Test
    fun the_versions_are_unique_and_newest_first() {
        val versions = ReleaseNotes.all.map { it.version }
        assertEquals(versions.distinct(), versions)
        fun key(v: String) = v.split(".").map { it.toInt() }.let { it[0] * 10000 + it[1] * 100 + it[2] }
        assertEquals(versions.sortedByDescending { key(it) }, versions)
    }
}
