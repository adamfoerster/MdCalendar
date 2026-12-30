package com.adamfoerster.mdcalendar.feature.calendar

import androidx.compose.material3.SnackbarDuration
import kotlin.test.Test
import kotlin.test.assertEquals

class CalendarMessageDurationTest {
    @Test
    fun the_long_folder_blocked_message_stays_longer() {
        assertEquals(SnackbarDuration.Long, calendarMessageDuration(CalendarUiEvent.FolderChangeBlocked(3)))
        assertEquals(SnackbarDuration.Short, calendarMessageDuration(CalendarUiEvent.Created))
    }
}
