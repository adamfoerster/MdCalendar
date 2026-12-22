package com.adamfoerster.mdcalendar

import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import com.adamfoerster.mdcalendar.di.initKoinOnce
import com.adamfoerster.mdcalendar.shell.AppRoot

fun main() {
    initKoinOnce()
    application {
        Window(
            onCloseRequest = ::exitApplication,
            title = "MdCalendar",
            icon = painterResource("mdcalendar.png"),
            state = rememberWindowState(size = DpSize(1100.dp, 800.dp)),
        ) {
            AppRoot()
        }
    }
}
