package com.adamfoerster.mdcalendar.feature.search

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import com.adamfoerster.mdcalendar.core.designsystem.MdIcons
import com.adamfoerster.mdcalendar.core.designsystem.MdSearchDimens
import com.adamfoerster.mdcalendar.core.designsystem.MdTheme
import com.adamfoerster.mdcalendar.core.designsystem.components.MdKbd
import com.adamfoerster.mdcalendar.core.designsystem.components.MdPlaceholder
import com.adamfoerster.mdcalendar.core.designsystem.components.MdSearchField
import com.adamfoerster.mdcalendar.core.designsystem.components.MdSegmented
import com.adamfoerster.mdcalendar.core.designsystem.components.bottomBorder
import com.adamfoerster.mdcalendar.core.designsystem.components.topBorder
import com.adamfoerster.mdcalendar.core.domain.EventCategory
import com.adamfoerster.mdcalendar.core.i18n.fill
import com.adamfoerster.mdcalendar.core.i18n.strings
import com.adamfoerster.mdcalendar.core.presentation.searchImeOverlap

/**
 * m8: the Search tab's page. The field and, with results, the calendar filter on top; the groups and rows under them.
 * [insets] is the navigation bar the tab bar grows over; the keyboard comes from the window.
 */
@Composable
fun PhoneSearchScreen(state: SearchState, onAction: (SearchAction) -> Unit, insets: WindowInsets) {
    val c = MdTheme.colors
    val s = strings
    val t = s.search
    val rows = remember(state.results, state.filter, t) { searchItems(state, t) }
    val shown = remember(state.results, state.filter) { state.visible.size }
    val bottom = searchImeOverlap(
        WindowInsets.ime.asPaddingValues().calculateBottomPadding(),
        insets.asPaddingValues().calculateBottomPadding(),
    )
    Column(modifier = Modifier.fillMaxSize().background(c.bg)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(c.surface)
                .bottomBorder(MdTheme.borders.hairline, c.border)
                .padding(horizontal = MdTheme.spacing.s4, vertical = MdTheme.spacing.s3),
        ) {
            MdSearchField(
                value = state.query,
                onValueChange = { onAction(SearchAction.SetQuery(it)) },
                placeholder = t.placeholder,
                clearLabel = t.clear,
                onClear = { onAction(SearchAction.Clear) },
                autofocus = state.query.isEmpty(),
            )
        }
        if (state.phase == SearchPhase.Results && state.results.counts.isNotEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(c.surface)
                    .bottomBorder(MdTheme.borders.hairline, c.border)
                    .padding(horizontal = MdTheme.spacing.s4, vertical = MdTheme.spacing.s3)
                    .horizontalScroll(rememberScrollState()),
            ) {
                CalendarFilter(state, onAction, height = MdSearchDimens.phoneSegmentHeight, small = false)
            }
        }
        when (state.phase) {
            SearchPhase.Idle -> MdPlaceholder(t.emptyTitle, t.emptyBody, MdIcons.Search)
            SearchPhase.NoResults ->
                MdPlaceholder(t.noResultsTitle, t.noResultsBody.fill("query" to state.query.trim()), MdIcons.Search)
            SearchPhase.Results -> LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = bottom),
            ) {
                item(key = "caption") {
                    Text(
                        resultCaption(shown, s),
                        style = MdTheme.type.caption,
                        color = c.textMuted,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = MdTheme.spacing.s4, end = MdTheme.spacing.s4, top = MdTheme.spacing.s3),
                    )
                }
                items(rows.size, key = { rows[it].key(it) }) { i ->
                    when (val item = rows[i]) {
                        is SearchItem.Heading -> SearchHeading(
                            item.text,
                            Modifier
                                .fillMaxWidth()
                                .padding(
                                    start = MdTheme.spacing.s4, end = MdTheme.spacing.s4,
                                    top = MdTheme.spacing.s4, bottom = MdTheme.spacing.s1,
                                ),
                        )
                        is SearchItem.Result -> SearchRow(
                            hit = item.hit,
                            subtitle = phoneSubtitle(item.hit.event, state.results.today, s),
                            desktop = false,
                            active = false,
                            onClick = { onAction(SearchAction.Open(item.hit.event.id)) },
                        )
                    }
                }
            }
        }
    }
}

/**
 * d7: the body of the search modal (the shell draws the frame). The field, the filter and the caption on top, the rows in the
 * middle (they scroll), the key hints at the bottom. ↑ ↓ Enter in the field move and open; Esc is the frame's.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DesktopSearchPanel(state: SearchState, onAction: (SearchAction) -> Unit) {
    val c = MdTheme.colors
    val s = strings
    val t = s.search
    val rows = remember(state.results, state.filter, t) { searchItems(state, t) }
    val shown = remember(state.results, state.filter) { state.visible.size }
    val listState = rememberLazyListState()
    val active = rows.indexOfFirst { it is SearchItem.Result && it.index == state.activeIndex }
    LaunchedEffect(active, rows) { if (active >= 0) listState.keepInView(active, rows) }

    Column(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .bottomBorder(MdTheme.borders.hairline, c.border)
                .padding(horizontal = MdSearchDimens.desktopPadH, vertical = MdTheme.spacing.s4),
            verticalArrangement = Arrangement.spacedBy(MdTheme.spacing.s3),
        ) {
            MdSearchField(
                value = state.query,
                onValueChange = { onAction(SearchAction.SetQuery(it)) },
                placeholder = t.placeholder,
                clearLabel = t.clear,
                onClear = { onAction(SearchAction.Clear) },
                modifier = Modifier.onPreviewKeyEvent { event ->
                    val action = keyAction(event)
                    if (action != null) onAction(action)
                    action != null
                },
                large = true,
                autofocus = true,
                selectOnFocus = true,
            )
            if (state.phase == SearchPhase.Results) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(MdTheme.spacing.s4, Alignment.Start),
                    verticalArrangement = Arrangement.spacedBy(MdTheme.spacing.s2),
                    itemVerticalAlignment = Alignment.CenterVertically,
                ) {
                    if (state.results.counts.isNotEmpty()) {
                        CalendarFilter(state, onAction, height = MdSearchDimens.desktopSegmentHeight, small = true)
                    }
                    Spacer(Modifier.weight(1f))
                    Text(resultCaption(shown, s), style = MdTheme.type.caption, color = c.textMuted, textAlign = TextAlign.End)
                }
            }
        }
        when (state.phase) {
            SearchPhase.Idle -> EmptyBody { MdPlaceholder(t.emptyTitle, t.emptyBody, MdIcons.Search) }
            SearchPhase.NoResults -> EmptyBody {
                MdPlaceholder(t.noResultsTitle, t.noResultsBody.fill("query" to state.query.trim()), MdIcons.Search)
            }
            SearchPhase.Results -> LazyColumn(state = listState, modifier = Modifier.weight(1f, fill = false)) {
                items(rows.size, key = { rows[it].key(it) }) { i ->
                    when (val item = rows[i]) {
                        is SearchItem.Heading -> SearchHeading(
                            item.text,
                            Modifier
                                .fillMaxWidth()
                                .padding(
                                    start = MdSearchDimens.desktopPadH, end = MdSearchDimens.desktopPadH,
                                    top = MdTheme.spacing.s3, bottom = MdTheme.spacing.s1,
                                ),
                        )
                        is SearchItem.Result -> SearchRow(
                            hit = item.hit,
                            subtitle = desktopSubtitle(item.hit, state.results.today, s),
                            desktop = true,
                            active = item.index == state.activeIndex,
                            onClick = { onAction(SearchAction.Open(item.hit.event.id)) },
                        )
                    }
                }
            }
        }
        KeyHints()
    }
}

/** The empty and no-results states: centred in the body, which grows only so far. */
@Composable
private fun ColumnScope.EmptyBody(content: @Composable () -> Unit) {
    Box(modifier = Modifier.weight(1f, fill = false).heightIn(max = MdSearchDimens.desktopEmptyMaxHeight)) { content() }
}

/** "All" and the calendars that have a hit, each with its count. */
@Composable
private fun CalendarFilter(state: SearchState, onAction: (SearchAction) -> Unit, height: Dp, small: Boolean) {
    val s = strings
    val counts = state.results.counts
    val categories = EventCategory.entries.filter { it in counts }
    val selected = categories.indexOf(state.filter) + 1
    MdSegmented(
        items = listOf(s.search.all) + categories.map { s.category.of(it) },
        selectedIndex = selected,
        onSelect = { onAction(SearchAction.SetFilter(categories.getOrNull(it - 1))) },
        label = s.search.filterLabel,
        counts = listOf(state.results.total) + categories.map { counts.getValue(it) },
        height = height,
        small = small,
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun KeyHints() {
    val c = MdTheme.colors
    val t = strings.search
    FlowRow(
        modifier = Modifier
            .fillMaxWidth()
            .background(c.surface)
            .topBorder(MdTheme.borders.hairline, c.border)
            .padding(horizontal = MdSearchDimens.desktopPadH, vertical = MdTheme.spacing.s3),
        horizontalArrangement = Arrangement.spacedBy(MdSearchDimens.hintGap),
        verticalArrangement = Arrangement.spacedBy(MdTheme.spacing.s2),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        Hint(listOf("↑", "↓"), t.hintNavigate)
        Hint(listOf("Enter"), t.hintOpen)
        Hint(listOf("Esc"), t.hintClose)
    }
}

@Composable
private fun Hint(keys: List<String>, text: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(MdTheme.spacing.s2), verticalAlignment = Alignment.CenterVertically) {
        Row(horizontalArrangement = Arrangement.spacedBy(MdTheme.spacing.s1)) { keys.forEach { MdKbd(it) } }
        Text(text, style = MdTheme.type.caption, color = MdTheme.colors.textMuted)
    }
}

/** ↑ ↓ and Enter in the field, on key down. */
private fun keyAction(event: KeyEvent): SearchAction? {
    if (event.type != KeyEventType.KeyDown) return null
    return when (event.key) {
        Key.DirectionUp -> SearchAction.MoveActive(-1)
        Key.DirectionDown -> SearchAction.MoveActive(1)
        Key.Enter, Key.NumPadEnter -> SearchAction.OpenActive
        else -> null
    }
}

/** Scrolls the least that shows the active row whole; a row that opens its group brings the heading with it. */
private suspend fun LazyListState.keepInView(active: Int, items: List<SearchItem>) {
    val top = if (active > 0 && items[active - 1] is SearchItem.Heading) active - 1 else active
    val info = layoutInfo.visibleItemsInfo.firstOrNull { it.index == active }
    val viewport = layoutInfo.viewportEndOffset - layoutInfo.viewportStartOffset
    when {
        info == null -> scrollToItem(top)
        info.offset < layoutInfo.viewportStartOffset -> scrollToItem(top)
        info.offset + info.size > layoutInfo.viewportEndOffset -> scrollToItem(active, info.size - viewport)
    }
}

/** Unique by position too: two notes can carry the same id. */
private fun SearchItem.key(position: Int): String = when (this) {
    is SearchItem.Heading -> "heading-$text"
    is SearchItem.Result -> "row-$position-${hit.event.id}"
}
