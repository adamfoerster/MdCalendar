package com.adamfoerster.mdcalendar.feature.calendar

import com.adamfoerster.mdcalendar.core.i18n.CalendarStrings

/** The snackbar text of a one-off calendar event (the ViewModel never reads `Strings`). */
fun calendarMessage(event: CalendarUiEvent, t: CalendarStrings): String = when (event) {
    CalendarUiEvent.FolderChanged -> t.folderChanged
    CalendarUiEvent.UsingDefaultFolder -> t.usingDefaultFolder
    CalendarUiEvent.SaveFailed -> t.saveFailed
    CalendarUiEvent.Deleted -> t.eventDeleted
    CalendarUiEvent.DeleteFailed -> t.deleteFailed
    CalendarUiEvent.Created -> t.eventCreated
    CalendarUiEvent.LoadFailed -> t.loadFailed
}
