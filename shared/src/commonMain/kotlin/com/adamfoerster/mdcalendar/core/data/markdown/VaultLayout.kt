package com.adamfoerster.mdcalendar.core.data.markdown

import com.adamfoerster.mdcalendar.core.domain.CalendarEvent

/** Where the notes live in the vault: one folder per start month (`202612`), and `recurring` for the series. */
object VaultLayout {
    const val RECURRING = "recurring"
    private val month = Regex("""\d{4}(0[1-9]|1[0-2])""")

    fun folderFor(event: CalendarEvent): String =
        if (event.recurrence != null || event.hasUnsupportedRule) {
            RECURRING
        } else {
            event.start.year.toString().padStart(4, '0') + (event.start.month.ordinal + 1).toString().padStart(2, '0')
        }

    /** A sync tool's conflict copy is not a note. */
    fun isNote(name: String): Boolean = name.endsWith(".md") && ".sync-conflict-" !in name

    fun isEventFolder(name: String): Boolean = name.equals(RECURRING, ignoreCase = true) || month.matches(name)

    /**
     * The event ids of (folder, file name) pairs, in the input order. An id used in several folders stays with the first
     * folder in name order; the others become `<folder>-<id>`, so saving or deleting one never touches another.
     */
    fun resolveIds(files: List<Pair<String, String>>): List<String> {
        val raw = files.map { MarkdownCodec.idFromFile(it.second) }
        val owner = files.indices.groupBy { raw[it] }.mapValues { (_, list) -> list.minOf { files[it].first } }
        return files.indices.map { if (files[it].first == owner[raw[it]]) raw[it] else "${files[it].first}-${raw[it]}" }
    }
}
