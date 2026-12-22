package com.adamfoerster.mdcalendar.core.data.storage

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** The persistable grant of the picked folder (1.7.1): without it, events end up in the app's private folder. */
class SafHelpersTest {
    @Test
    fun persisting_a_picked_folder_requests_only_read_and_write_and_succeeds() {
        val requested = mutableListOf<Int>()
        val persisted = SafHelpers.persistGrant { flags ->
            requested += flags
            // Android's check in takePersistableUriPermission: only READ (1) and WRITE (2) are accepted.
            if (flags and 3.inv() != 0) throw IllegalArgumentException("Requested flags 0x${flags.toString(16)}")
        }
        assertEquals(listOf(3), requested, "READ | WRITE, asked once")
        assertTrue(persisted, "the grant is persisted")
    }

    @Test
    fun a_refused_grant_reports_false_without_crashing() {
        assertFalse(SafHelpers.persistGrant { throw SecurityException("no grant to persist") })
    }
}
