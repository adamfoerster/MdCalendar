package com.adamfoerster.mdcalendar.screens

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.ui.unit.dp
import com.adamfoerster.mdcalendar.core.domain.EditScope
import com.adamfoerster.mdcalendar.core.domain.Frequency
import com.adamfoerster.mdcalendar.core.domain.Recurrence
import com.adamfoerster.mdcalendar.core.domain.RecurrenceEnd
import com.adamfoerster.mdcalendar.core.i18n.Lang
import com.adamfoerster.mdcalendar.feature.calendar.CalendarState
import com.adamfoerster.mdcalendar.feature.calendar.DeleteConfirm
import com.adamfoerster.mdcalendar.feature.calendar.DesktopEditorModal
import com.adamfoerster.mdcalendar.feature.calendar.EditScopeDialog
import com.adamfoerster.mdcalendar.feature.calendar.EditorState
import com.adamfoerster.mdcalendar.feature.calendar.EventForm
import com.adamfoerster.mdcalendar.feature.calendar.PhoneEditorScreen
import com.adamfoerster.mdcalendar.feature.calendar.PhoneEventScreen
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import org.jetbrains.skia.Bitmap
import kotlin.test.Test
import kotlin.test.assertTrue

/** The repeat fields, the repeat row of the Event page and the scope questions (1.8.0). */
class RecurrenceScreenshotTest {
    private val none = WindowInsets(0.dp, 0.dp, 0.dp, 0.dp)
    private val date = LocalDate(2026, 12, 25)

    private val series = ScreenFixtures.editorEvent.copy(
        start = LocalDateTime(2026, 12, 25, 19, 0),
        end = LocalDateTime(2026, 12, 25, 20, 0),
        recurrence = Recurrence(
            Frequency.WEEKLY, interval = 2, weekdays = setOf(DayOfWeek.MONDAY, DayOfWeek.FRIDAY),
            end = RecurrenceEnd.Count(10),
        ),
    )
    private val monthly = series.copy(
        recurrence = Recurrence(
            Frequency.MONTHLY, weekdays = setOf(DayOfWeek.FRIDAY), monthWeek = -1,
            end = RecurrenceEnd.Until(LocalDate(2027, 6, 30)),
        ),
    )

    private fun state() = CalendarState(today = date, cursor = date, events = listOf(series))

    private fun editing(event: com.adamfoerster.mdcalendar.core.domain.CalendarEvent) =
        state().copy(editor = EditorState(event, EventForm.from(event), scope = EditScope.ALL, series = event))

    private fun Bitmap.differs(other: Bitmap): Boolean =
        (0 until height step 4).any { y -> (0 until width step 4).any { x -> getColor(x, y) != other.getColor(x, y) } }

    @Test
    fun the_editor_shows_the_repeat_fields_on_phone_and_desktop() {
        for (lang in Lang.entries) {
            val tag = lang.name.lowercase()
            val plain = renderPng("repeat-editor-none-$tag", 360, 1400, lang = lang) {
                PhoneEditorScreen(editing(series.copy(recurrence = null)), onAction = {}, insets = none, ime = none)
            }
            val weekly = renderPng("repeat-editor-weekly-$tag", 360, 1400, lang = lang) {
                PhoneEditorScreen(editing(series), onAction = {}, insets = none, ime = none)
            }
            assertTrue(plain.differs(weekly), "$lang: the weekly fields are drawn")
            renderPng("repeat-editor-desktop-$tag", 1280, 1400, lang = lang) { DesktopEditorModal(editing(monthly), onAction = {}) }
        }
    }

    @Test
    fun the_event_page_and_the_scope_questions_render() {
        for (lang in Lang.entries) {
            val tag = lang.name.lowercase()
            val open = state().copy(openEventId = series.id, openOccurrence = date)
            val page = renderPng("repeat-event-$tag", 360, 1000, lang = lang) { PhoneEventScreen(open, onAction = {}, insets = none) }
            val plain = renderPng("repeat-event-none-$tag", 360, 1000, lang = lang) {
                PhoneEventScreen(open.copy(events = listOf(series.copy(recurrence = null))), onAction = {}, insets = none)
            }
            assertTrue(page.differs(plain), "$lang: the repeat row is drawn")
            val later = series.copy(start = LocalDateTime(2027, 1, 4, 19, 0), occurrence = LocalDate(2027, 1, 4))
            renderPng("repeat-scope-edit-$tag", 360, 800, lang = lang) {
                EditScopeDialog(state().copy(pendingEdit = later), onAction = {})
            }
            renderPng("repeat-scope-delete-$tag", 360, 800, lang = lang) {
                DeleteConfirm(state().copy(pendingDelete = later), onAction = {})
            }
        }
    }
}
