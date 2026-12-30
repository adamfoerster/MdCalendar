package com.adamfoerster.mdcalendar.core.data.markdown

import com.adamfoerster.mdcalendar.core.domain.CalendarEvent

/** The platform-independent part of importing an `.ics` without a preview: parse once, skip what is already stored, save the rest. */
object IcsImporter {
    /**
     * @param existing what the folder already holds (the same `uid`, or the same title and start, is the same event)
     * @param save writes one event; a failure skips that event, it does not stop the import (a cancellation does)
     * @return how many events were saved
     */
    suspend fun import(
        text: String,
        existing: List<CalendarEvent>,
        onProgress: (done: Int, total: Int) -> Unit = { _, _ -> },
        save: suspend (CalendarEvent) -> Unit,
    ): Int {
        val plan = planIcsImport(IcsParser.parse(text).events, existing, DuplicatePolicy.SKIP, ImportTarget.FromFile)
        return runIcsImport(plan, onProgress) { event -> save(event); event }.created
    }
}
