package com.adamfoerster.mdcalendar.core.releasenotes

/**
 * Whether the "What's new" popup opens at launch. It does once per updated version that has notes.
 * A fresh install (no version seen yet, onboarding not done) never sees it; an install that predates
 * the popup (no version seen, onboarding done) does.
 */
fun shouldShowReleaseNotes(currentVersion: String, lastSeenVersion: String?, onboardingDone: Boolean): Boolean {
    if (ReleaseNotes.forVersion(currentVersion) == null) return false
    if (lastSeenVersion == currentVersion) return false
    if (lastSeenVersion == null && !onboardingDone) return false
    return true
}
