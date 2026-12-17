package com.adamfoerster.mdcalendar.core.data.markdown

import com.adamfoerster.mdcalendar.core.domain.CalendarEvent
import com.adamfoerster.mdcalendar.core.domain.EventCategory
import kotlinx.coroutines.CancellationException

/** What to do with an `.ics` event that already exists in the vault. */
enum class DuplicatePolicy { SKIP, UPDATE, COPY }

/** The calendar (category) the imported events go to. */
sealed interface ImportTarget {
    /** The first `CATEGORIES` label that names a category; labels that match none stay in the note. */
    data object FromFile : ImportTarget
    data object NoCategory : ImportTarget
    data class Category(val category: EventCategory) : ImportTarget
}

/** What the import will do with one event of the file. */
enum class PlanKind { NEW, SKIP, UPDATE, COPY }

/** One event of the file with what will happen to it: [event] is what gets saved, [existing] the note it matched. */
data class PlannedItem(
    val raw: IcsParser.RawEvent,
    val kind: PlanKind,
    val event: CalendarEvent,
    val existing: CalendarEvent?,
)

/** The preview of an import, sorted by start. [total] counts the valid events of the file, [duplicates] those that are not new. */
data class ImportPlan(val items: List<PlannedItem>, val total: Int, val duplicates: Int) {
    val toWrite: Int get() = items.count { it.kind != PlanKind.SKIP }
}

/** How a run went. */
data class ImportOutcome(val created: Int, val updated: Int, val failed: Int)

private const val UID_KEY = "uid"
private const val CATEGORY_KEY = "category"

/** Decides, without touching anything, what importing [raw] into a vault that holds [existing] would do. */
fun planIcsImport(
    raw: List<IcsParser.RawEvent>,
    existing: List<CalendarEvent>,
    policy: DuplicatePolicy,
    target: ImportTarget,
): ImportPlan {
    val valid = raw.filter { buildEvent(it, target).isValid() }.sortedBy { it.start }
    val uidCount = valid.mapNotNull { it.uid }.groupingBy { it }.eachCount()
    val seen = mutableSetOf<List<Any?>>()
    val items = valid.map { r ->
        val fresh = buildEvent(r, target)
        val firstInFile = seen.add(if (r.uid != null) listOf(r.uid, r.start) else listOf(r.title, r.start))
        val match = if (firstInFile) existing.firstOrNull { matches(r, it, (uidCount[r.uid] ?: 0) > 1) } else null
        when {
            !firstInFile -> PlannedItem(r, if (policy == DuplicatePolicy.COPY) PlanKind.COPY else PlanKind.SKIP, fresh, null)
            match == null -> PlannedItem(r, PlanKind.NEW, fresh, null)
            policy == DuplicatePolicy.SKIP -> PlannedItem(r, PlanKind.SKIP, fresh, match)
            policy == DuplicatePolicy.COPY -> PlannedItem(r, PlanKind.COPY, fresh, match)
            else -> PlannedItem(r, PlanKind.UPDATE, merge(match, fresh, r), match)
        }
    }
    return ImportPlan(items, total = items.size, duplicates = items.count { it.kind != PlanKind.NEW })
}

/** Saves what the plan says, in order; a failing save is counted and the run goes on, a cancellation is never swallowed. */
suspend fun runIcsImport(plan: ImportPlan, save: suspend (CalendarEvent) -> CalendarEvent): ImportOutcome {
    var created = 0
    var updated = 0
    var failed = 0
    for (item in plan.items) {
        if (item.kind == PlanKind.SKIP) continue
        try {
            save(item.event)
            if (item.kind == PlanKind.UPDATE) updated++ else created++
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            failed++
        }
    }
    return ImportOutcome(created, updated, failed)
}

/** The same `UID` on both sides, or (when one side has none) the same title and start. [sameUidInFile] also asks for the same start. */
private fun matches(r: IcsParser.RawEvent, e: CalendarEvent, sameUidInFile: Boolean): Boolean {
    val uid = uidOf(e)
    return if (r.uid != null && uid != null) {
        r.uid == uid && (!sameUidInFile || r.start == e.start)
    } else {
        r.title == e.title && r.start == e.start
    }
}

private fun uidOf(e: CalendarEvent): String? =
    Frontmatter.blocks(e.extraFrontmatter).firstOrNull { Frontmatter.keyOf(it.first()) == UID_KEY }
        ?.let { Frontmatter.unquote(Frontmatter.rawValue(it.first())) }

/** A new event (empty id) from the file, with the category lines of [target] and the `uid` line. */
private fun buildEvent(r: IcsParser.RawEvent, target: ImportTarget): CalendarEvent {
    val category = when (target) {
        ImportTarget.FromFile -> r.categories.firstNotNullOfOrNull { CategoryKeys.parse(it) }
        ImportTarget.NoCategory -> null
        is ImportTarget.Category -> target.category
    }
    val labels = if (target == ImportTarget.FromFile && category == null) MarkdownCodec.categoryLabelLines(r.categories) else emptyList()
    return CalendarEvent(
        id = "",
        title = r.title,
        start = r.start,
        end = r.end,
        location = r.location,
        description = r.description,
        allDay = r.allDay,
        category = category,
        extraFrontmatter = labels + listOfNotNull(r.uid?.let { "$UID_KEY: ${Frontmatter.quote(it)}" }),
    )
}

/** [existing] with the fields the file provides: keeps its id, its description and location when the file has none, every unknown line, and swaps its `category` and `uid` lines for the new ones. */
private fun merge(existing: CalendarEvent, fresh: CalendarEvent, r: IcsParser.RawEvent): CalendarEvent {
    val replaced = if (r.uid != null) setOf(CATEGORY_KEY, UID_KEY) else setOf(CATEGORY_KEY)
    val kept = Frontmatter.blocks(existing.extraFrontmatter)
        .filter { Frontmatter.keyOf(it.first()) !in replaced }
        .flatten()
    val labels = fresh.extraFrontmatter.filter { Frontmatter.keyOf(it) == CATEGORY_KEY }
    val uid = fresh.extraFrontmatter.filter { Frontmatter.keyOf(it) == UID_KEY }
    return fresh.copy(
        id = existing.id,
        description = fresh.description ?: existing.description,
        location = fresh.location ?: existing.location,
        extraFrontmatter = kept + labels + uid,
    )
}
