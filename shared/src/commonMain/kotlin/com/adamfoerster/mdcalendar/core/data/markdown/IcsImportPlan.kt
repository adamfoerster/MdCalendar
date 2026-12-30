package com.adamfoerster.mdcalendar.core.data.markdown

import com.adamfoerster.mdcalendar.core.domain.CalendarEvent
import com.adamfoerster.mdcalendar.core.domain.EventCategory
import com.adamfoerster.mdcalendar.core.domain.occurrenceOn
import kotlinx.coroutines.CancellationException
import kotlinx.datetime.LocalDate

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
private const val RECURRENCE_ID_KEY = "recurrence-id"
private const val RULE_KEY = "rrule"
private const val EXDATE_KEY = "exdate"

/** Decides, without touching anything, what importing [raw] into a vault that holds [existing] would do. */
fun planIcsImport(
    raw: List<IcsParser.RawEvent>,
    existing: List<CalendarEvent>,
    policy: DuplicatePolicy,
    target: ImportTarget,
): ImportPlan {
    // An occurrence changed or cancelled in the file leaves its original date out of the series.
    val replaced = raw.filter { it.uid != null && it.recurrenceId != null }
        .groupBy({ it.uid }, { it.recurrenceId!! })
    fun build(r: IcsParser.RawEvent) =
        buildEvent(r, target, if (r.recurrenceId == null) replaced[r.uid].orEmpty().toSet() else emptySet())
    val valid = raw.filterNot { it.cancelled && it.recurrenceId != null }
        .filter { build(it).isValid() }
        .sortedBy { it.start }
    val uidCount = valid.filter { it.uid != null }.groupingBy { it.uid to it.recurrenceId }.eachCount()
    val seen = mutableSetOf<List<Any?>>()
    // Read once: the matching below is events x notes.
    val known = existing.map { Known(it, uidOf(it), valueOf(it, RECURRENCE_ID_KEY)) }
    val items = valid.map { r ->
        val fresh = build(r)
        val firstInFile = seen.add(if (r.uid != null) listOf(r.uid, r.recurrenceId, r.start) else listOf(r.title, r.start))
        val match = if (firstInFile) known.firstOrNull { matches(r, it, (uidCount[r.uid to r.recurrenceId] ?: 0) > 1) }?.event else null
        // Skipping the series leaves it showing the original date, so a new change of that date is skipped with it.
        val unchanged = if (firstInFile && match == null && policy == DuplicatePolicy.SKIP) seriesStillShowing(r, known) else null
        when {
            unchanged != null -> PlannedItem(r, PlanKind.SKIP, fresh, unchanged)
            !firstInFile -> PlannedItem(r, if (policy == DuplicatePolicy.COPY) PlanKind.COPY else PlanKind.SKIP, fresh, null)
            match == null -> PlannedItem(r, PlanKind.NEW, fresh, null)
            policy == DuplicatePolicy.SKIP -> PlannedItem(r, PlanKind.SKIP, fresh, match)
            policy == DuplicatePolicy.COPY -> PlannedItem(r, PlanKind.COPY, fresh, match)
            else -> PlannedItem(r, PlanKind.UPDATE, merge(match, fresh, r), match)
        }
    }
    return ImportPlan(items, total = items.size, duplicates = items.count { it.kind != PlanKind.NEW })
}

/**
 * Saves what the plan says, in order; a failing save is counted and the run goes on, a cancellation is never swallowed.
 * [onProgress] is called after each event tried.
 */
suspend fun runIcsImport(
    plan: ImportPlan,
    onProgress: (done: Int, total: Int) -> Unit = { _, _ -> },
    save: suspend (CalendarEvent) -> CalendarEvent,
): ImportOutcome {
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
        onProgress(created + updated + failed, plan.toWrite)
    }
    return ImportOutcome(created, updated, failed)
}

/** The same `UID` on both sides, or (when one side has none) the same title and start. [sameUidInFile] also asks for the same start. */
private fun matches(r: IcsParser.RawEvent, known: Known, sameUidInFile: Boolean): Boolean {
    val e = known.event
    val uid = known.uid
    return if (r.uid != null && uid != null) {
        r.uid == uid && r.recurrenceId?.toString() == known.recurrenceId && (!sameUidInFile || r.start == e.start)
    } else {
        r.title == e.title && r.start == e.start
    }
}

/** The series in [existing] that still has the date [r] replaces, or null. */
private fun seriesStillShowing(r: IcsParser.RawEvent, existing: List<Known>): CalendarEvent? {
    val date = r.recurrenceId ?: return null
    val uid = r.uid ?: return null
    return existing.firstOrNull { known ->
        val it = known.event
        known.uid == uid && known.recurrenceId == null &&
            (if (it.recurrence != null) occurrenceOn(it, date) != null else it.hasUnsupportedRule && it.start.date == date)
    }?.event
}

/** A note of the vault with the two keys the matching needs. */
private class Known(val event: CalendarEvent, val uid: String?, val recurrenceId: String?)

private fun uidOf(e: CalendarEvent): String? = valueOf(e, UID_KEY)

private fun valueOf(e: CalendarEvent, key: String): String? =
    Frontmatter.blocks(e.extraFrontmatter).firstOrNull { Frontmatter.keyOf(it.first()) == key }
        ?.let { Frontmatter.unquote(Frontmatter.rawValue(it.first())) }

/** A new event (empty id) from the file, with the category lines of [target] and the `uid` line. */
private fun buildEvent(r: IcsParser.RawEvent, target: ImportTarget, replaced: Set<LocalDate>): CalendarEvent {
    val category = when (target) {
        ImportTarget.FromFile -> r.categories.firstNotNullOfOrNull { CategoryKeys.parse(it) }
        ImportTarget.NoCategory -> null
        is ImportTarget.Category -> target.category
    }
    val labels = if (target == ImportTarget.FromFile && category == null) MarkdownCodec.categoryLabelLines(r.categories) else emptyList()
    // A changed occurrence is an event of its own, whatever it carries.
    val rrule = r.rrule?.takeIf { r.recurrenceId == null }
    val rule = rrule?.let { RRuleCodec.parse(it, r.start, r.allDay) }
    val excluded = if (rrule != null) r.exDates + replaced else emptySet()
    val unsupported = if (rrule != null && rule == null) {
        listOfNotNull(
            "$RULE_KEY: $rrule",
            excluded.takeIf { it.isNotEmpty() }?.let { "$EXDATE_KEY: [${it.sorted().joinToString(", ")}]" },
        )
    } else {
        emptyList()
    }
    return CalendarEvent(
        id = "",
        title = r.title,
        start = r.start,
        end = r.end,
        location = r.location,
        description = r.description,
        allDay = r.allDay,
        category = category,
        extraFrontmatter = labels + listOfNotNull(
            r.uid?.let { "$UID_KEY: ${Frontmatter.quote(it)}" },
            r.recurrenceId?.let { "$RECURRENCE_ID_KEY: $it" },
        ) + unsupported,
        recurrence = rule,
        exDates = if (rule != null) excluded else emptySet(),
    )
}

/**
 * [existing] with the fields the file provides: keeps its id, its description and location when the file has none, every
 * unknown line, and swaps the lines the file replaces. The excluded dates of both sides stay (so local exceptions survive),
 * and the rule stays when the file has none.
 */
private fun merge(existing: CalendarEvent, fresh: CalendarEvent, r: IcsParser.RawEvent): CalendarEvent {
    val replaced = mutableSetOf(CATEGORY_KEY)
    if (r.uid != null) replaced += UID_KEY
    if (r.recurrenceId != null) replaced += RECURRENCE_ID_KEY
    val fileHasRule = r.rrule != null && r.recurrenceId == null
    if (fileHasRule) replaced += listOf(RULE_KEY, EXDATE_KEY)
    val kept = Frontmatter.blocks(existing.extraFrontmatter)
        .filter { Frontmatter.keyOf(it.first()) !in replaced }
        .flatten()
    val rule = if (fileHasRule) fresh.recurrence else existing.recurrence
    var added = fresh.extraFrontmatter
    val excluded = existing.exDates + fresh.exDates + excludedLines(existing) + excludedLines(fresh)
    // A rule the app cannot expand has no `exDates`: both sides go into one `exdate` line.
    if (fileHasRule && rule == null && excluded.isNotEmpty()) {
        added = added.filter { Frontmatter.keyOf(it) != EXDATE_KEY } +
            "$EXDATE_KEY: [${excluded.sorted().joinToString(", ")}]"
    }
    return fresh.copy(
        id = existing.id,
        description = fresh.description ?: existing.description,
        location = fresh.location ?: existing.location,
        extraFrontmatter = kept + added,
        recurrence = rule,
        exDates = if (rule != null) excluded else emptySet(),
    )
}

private val isoDate = Regex("""\d{4}-\d{2}-\d{2}""")

/** The dates written in the `exdate` block of the lines the app keeps verbatim. */
private fun excludedLines(e: CalendarEvent): Set<LocalDate> =
    Frontmatter.blocks(e.extraFrontmatter)
        .filter { Frontmatter.keyOf(it.first()) == EXDATE_KEY }
        .flatten()
        .flatMap { line -> isoDate.findAll(line).map { it.value }.toList() }
        .mapNotNull { runCatching { LocalDate.parse(it) }.getOrNull() }
        .toSet()
