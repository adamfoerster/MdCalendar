package com.adamfoerster.mdcalendar.core.data.markdown

import com.adamfoerster.mdcalendar.core.domain.CalendarEvent
import kotlinx.coroutines.delay

/** The platform-independent part of importing an `.ics`: parse, skip what is already stored, save the rest. */
object IcsImporter {
    /**
     * @param existing what the folder already holds (same title and start = same event)
     * @param save writes one event; a failure skips that event, it does not stop the import
     * @return how many events were saved
     */
    suspend fun import(text: String, existing: List<CalendarEvent>, save: suspend (CalendarEvent) -> Unit): Int {
        val known = existing.map { it.title to it.start }.toSet()
        var imported = 0
        for (raw in IcsParser.parse(text).events) {
            if ((raw.title to raw.start) in known) continue
            val category = raw.categories.firstNotNullOfOrNull { CategoryKeys.parse(it) }
            val event = CalendarEvent(
                id = "",
                title = raw.title,
                start = raw.start,
                end = raw.end,
                location = raw.location,
                description = raw.description,
                allDay = raw.allDay,
                category = category,
                extraFrontmatter = if (category == null) MarkdownCodec.categoryLabelLines(raw.categories) else emptyList(),
            )
            if (!event.isValid()) continue
            if (runCatching { save(event) }.isSuccess) imported++
            delay(1) // two ids generated in the same millisecond must not collide
        }
        return imported
    }
}
