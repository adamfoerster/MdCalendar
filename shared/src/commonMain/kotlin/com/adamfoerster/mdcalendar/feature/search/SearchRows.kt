package com.adamfoerster.mdcalendar.feature.search

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import com.adamfoerster.mdcalendar.core.designsystem.MdSearchDimens
import com.adamfoerster.mdcalendar.core.designsystem.MdTheme
import com.adamfoerster.mdcalendar.core.designsystem.components.MdChip
import com.adamfoerster.mdcalendar.core.designsystem.components.bottomBorder
import com.adamfoerster.mdcalendar.core.designsystem.components.startBorder
import com.adamfoerster.mdcalendar.core.domain.CalendarEvent
import com.adamfoerster.mdcalendar.core.i18n.SearchStrings
import com.adamfoerster.mdcalendar.core.i18n.strings
import com.adamfoerster.mdcalendar.core.presentation.categoryColors

/** One line of the results list: a group heading or a result ([index] is its place among the visible results). */
internal sealed interface SearchItem {
    data class Heading(val text: String) : SearchItem
    data class Result(val hit: SearchHit, val index: Int) : SearchItem
}

/** The list items for [state]: "Upcoming" and "Past", each only when it has a result after the calendar filter. */
internal fun searchItems(state: SearchState, t: SearchStrings): List<SearchItem> {
    val items = mutableListOf<SearchItem>()
    var index = 0
    fun group(title: String, hits: List<SearchHit>) {
        val shown = hits.filter { state.filter == null || it.event.category == state.filter }
        if (shown.isEmpty()) return
        items += SearchItem.Heading(title)
        for (hit in shown) items += SearchItem.Result(hit, index++)
    }
    group(t.upcoming, state.results.upcoming)
    group(t.past, state.results.past)
    return items
}

@Composable
internal fun SearchHeading(text: String, modifier: Modifier = Modifier) {
    Text(text.uppercase(), style = MdTheme.type.overline, color = MdTheme.colors.accentText, modifier = modifier)
}

/**
 * [text] with its [ranges] marked (`.hl`: soft warning background and a 2dp accent underline). With [prefix] the text starts with
 * that label in the same line. It wraps; it is never cut.
 */
@Composable
internal fun HighlightedText(
    text: String,
    ranges: List<IntRange>,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
    prefix: String? = null,
) {
    val c = MdTheme.colors
    val lead = if (prefix == null) "" else "$prefix "
    val marked = remember(text, ranges, lead, c.warningSoft, c.text) {
        buildAnnotatedString {
            append(lead)
            append(text)
            for (r in ranges) {
                addStyle(SpanStyle(background = c.warningSoft, color = c.text), lead.length + r.first, lead.length + r.last + 1)
            }
        }
    }
    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
    val accent = c.accent
    val underline = MdSearchDimens.highlightUnderline
    Text(
        marked,
        style = style,
        color = color,
        onTextLayout = { layout = it },
        modifier = modifier.drawWithContent {
            drawContent()
            layout?.let { drawUnderlines(it, ranges.map { r -> (lead.length + r.first)..(lead.length + r.last) }, accent, underline.toPx()) }
        },
    )
}

private fun DrawScope.drawUnderlines(layout: TextLayoutResult, ranges: List<IntRange>, color: Color, thickness: Float) {
    val last = layout.layoutInput.text.length - 1
    for (range in ranges) {
        var i = range.first
        val end = minOf(range.last, last)
        while (i <= end) {
            val line = layout.getLineForOffset(i)
            var j = i
            while (j + 1 <= end && layout.getLineForOffset(j + 1) == line) j++
            val left = layout.getBoundingBox(i).left
            val right = layout.getBoundingBox(j).right
            drawRect(color, Offset(left, layout.getLineBottom(line) - thickness), Size(right - left, thickness))
            i = j + 1
        }
    }
}

/**
 * One result. [desktop] pads it for the modal, adds the calendar chip and, for the [active] row, the selected background and the
 * 3dp accent bar. The whole row is the touch target.
 */
@Composable
internal fun SearchRow(
    hit: SearchHit,
    subtitle: String,
    desktop: Boolean,
    active: Boolean,
    onClick: () -> Unit,
) {
    val c = MdTheme.colors
    val t = strings.search
    val event = hit.event
    val colors = categoryColors(event.category)
    val titleStyle = MdTheme.type.body.copy(
        fontSize = MdSearchDimens.phoneTitleSize,
        lineHeight = MdSearchDimens.phoneTitleLine,
        fontWeight = FontWeight.W500,
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (active) c.selected else Color.Transparent)
            .then(if (active) Modifier.startBorder(MdSearchDimens.activeBar, c.accent) else Modifier)
            .bottomBorder(MdTheme.borders.hairline, c.border)
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = MdSearchDimens.rowMinHeight)
            .padding(
                horizontal = if (desktop) MdSearchDimens.desktopPadH else MdTheme.spacing.s4,
                vertical = if (desktop) MdSearchDimens.desktopRowPadV else MdSearchDimens.phoneRowPadV,
            ),
        horizontalArrangement = Arrangement.spacedBy(if (desktop) MdTheme.spacing.s4 else MdSearchDimens.rowGap),
    ) {
        DateBlock(event)
        Column(modifier = Modifier.weight(1f)) {
            HighlightedText(event.title, hit.titleRanges, titleStyle, c.text)
            Text(subtitle, style = MdTheme.type.bodySm, color = c.textMuted)
            hit.snippet?.let { snippet ->
                val prefix = if (snippet.field == SnippetField.NOTE) t.notePrefix else t.placePrefix
                HighlightedText(snippet.text, snippet.ranges, MdTheme.type.bodySm, c.textMuted, prefix = prefix)
            }
        }
        val category = event.category
        if (desktop && category != null) {
            MdChip(strings.category.of(category), colors.color, colors.soft, colors.onSoft, modifier = Modifier.align(Alignment.Top))
        }
    }
}

/** The day number (serif, in the calendar's colour) over the month. */
@Composable
private fun DateBlock(event: CalendarEvent) {
    val colors = categoryColors(event.category)
    Column(modifier = Modifier.width(MdSearchDimens.dateBlockWidth)) {
        Text(
            event.start.day.toString(),
            style = MdTheme.type.h3.copy(fontSize = MdSearchDimens.daySize, lineHeight = MdSearchDimens.dayLine),
            color = colors.color,
        )
        Text(strings.common.monthsShort[event.start.month.ordinal], style = MdTheme.type.caption, color = MdTheme.colors.textMuted)
    }
}
