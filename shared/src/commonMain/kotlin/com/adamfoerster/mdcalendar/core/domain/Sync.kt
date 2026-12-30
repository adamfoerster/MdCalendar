package com.adamfoerster.mdcalendar.core.domain

/** What a [LoadProgress] is counting. */
enum class LoadPhase { READING, IMPORTING, WRITING }

/** A long job under way. [total] is 0 while it is still being counted. */
data class LoadProgress(val phase: LoadPhase, val done: Int, val total: Int)

/** Edits accepted but not yet on disk; [failing] while the folder refuses some of them. */
data class PendingWrites(val count: Int, val failing: Boolean)

/** How a change of folder went. */
sealed interface FolderChange {
    data object Changed : FolderChange

    /** The current folder still refuses [waiting] changes: nothing was changed. */
    data class Blocked(val waiting: Int) : FolderChange
}
