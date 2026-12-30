package com.adamfoerster.mdcalendar.core.data.storage

import android.content.Intent
import kotlin.test.Test
import kotlin.test.assertEquals

class SafHelpersTest {
    /** `takePersistableUriPermission` accepts read and write only; any other bit makes it throw. */
    @Test
    fun only_read_and_write_are_asked_to_persist() {
        assertEquals(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION, SafHelpers.PERSIST_FLAGS)
    }
}
