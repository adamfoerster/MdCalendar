package com.adamfoerster.mdcalendar.core.data.storage

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** The app must not name a folder as active when it is no longer writing there. */
class ActiveFolderLabelTest {
    @Test
    fun a_stale_label_is_not_shown_when_no_folder_is_stored() {
        assertNull(activeLabel(null, "Calendar"))
    }

    @Test
    fun the_label_of_the_stored_folder_is_shown_unchanged() {
        assertEquals("Calendar", activeLabel("content://x", "Calendar"))
    }

    @Test
    fun there_is_no_label_for_the_default_folder() {
        assertNull(activeLabel(null, null))
    }
}
