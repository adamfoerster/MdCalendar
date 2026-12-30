package com.adamfoerster.mdcalendar.feature.calendar

import androidx.compose.material3.SnackbarDuration
import com.adamfoerster.mdcalendar.core.i18n.CalendarStrings
import com.adamfoerster.mdcalendar.core.i18n.fill

/** The snackbar text of a one-off calendar event (the ViewModel never reads `Strings`). */
fun calendarMessage(event: CalendarUiEvent, t: CalendarStrings): String = when (event) {
    CalendarUiEvent.FolderChanged -> t.folderChanged
    CalendarUiEvent.UsingDefaultFolder -> t.usingDefaultFolder
    CalendarUiEvent.SaveFailed -> t.saveFailed
    CalendarUiEvent.Deleted -> t.eventDeleted
    CalendarUiEvent.DeleteFailed -> t.deleteFailed
    CalendarUiEvent.Created -> t.eventCreated
    CalendarUiEvent.LoadFailed -> t.loadFailed
    is CalendarUiEvent.FolderChangeBlocked -> t.folderChangeBlocked.fill("n" to event.waiting)
}

/** The blocked-folder message is too long to read in the short time. */
fun calendarMessageDuration(event: CalendarUiEvent): SnackbarDuration =
    if (event is CalendarUiEvent.FolderChangeBlocked) SnackbarDuration.Long else SnackbarDuration.Short
