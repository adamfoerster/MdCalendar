package com.adamfoerster.mdcalendar.core.releasenotes

import com.adamfoerster.mdcalendar.AppVersion
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ReleaseNotesTest {
    @Test
    fun `the newest note is the installed version`() {
        assertEquals(AppVersion.NAME, ReleaseNotes.all.first().version)
    }

    @Test
    fun `versions are unique and every text exists in the three languages`() {
        assertEquals(ReleaseNotes.all.size, ReleaseNotes.all.map { it.version }.toSet().size)
        ReleaseNotes.all.flatMap { it.features + it.fixes }.forEach {
            assertTrue(it.en.isNotBlank() && it.pt.isNotBlank() && it.es.isNotBlank(), it.en)
        }
    }

    @Test
    fun `an update with notes shows the popup once`() {
        assertTrue(shouldShowReleaseNotes(AppVersion.NAME, lastSeenVersion = "0.1.0", onboardingDone = true))
        assertFalse(shouldShowReleaseNotes(AppVersion.NAME, lastSeenVersion = AppVersion.NAME, onboardingDone = true))
    }

    @Test
    fun `a fresh install does not show it, an install from before the popup does`() {
        assertFalse(shouldShowReleaseNotes(AppVersion.NAME, lastSeenVersion = null, onboardingDone = false))
        assertTrue(shouldShowReleaseNotes(AppVersion.NAME, lastSeenVersion = null, onboardingDone = true))
    }

    @Test
    fun `a version without notes shows nothing`() {
        assertFalse(shouldShowReleaseNotes("9.9.9", lastSeenVersion = "0.1.0", onboardingDone = true))
    }
}
