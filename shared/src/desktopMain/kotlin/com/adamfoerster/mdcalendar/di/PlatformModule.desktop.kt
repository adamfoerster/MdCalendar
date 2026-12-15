package com.adamfoerster.mdcalendar.di

import com.adamfoerster.mdcalendar.core.data.storage.DesktopCalendarRepository
import com.adamfoerster.mdcalendar.core.data.storage.DesktopSettingsStore
import com.adamfoerster.mdcalendar.core.domain.AppSettings
import com.adamfoerster.mdcalendar.core.domain.CalendarRepository
import org.koin.core.context.GlobalContext
import org.koin.core.context.startKoin
import org.koin.dsl.module
import java.io.File
import java.util.Locale

/** `%APPDATA%\MdCalendar` on Windows, `~/.mdcalendar` elsewhere. */
private fun settingsFile(): File {
    val appData = System.getenv("APPDATA")
    val dir = if (appData != null) File(appData, "MdCalendar") else File(System.getProperty("user.home"), ".mdcalendar")
    return File(dir, "settings.properties")
}

val platformModule = module {
    single { DesktopSettingsStore(settingsFile()) }
    single<AppSettings> { get<DesktopSettingsStore>() }
    single<CalendarRepository> {
        DesktopCalendarRepository(get(), File(System.getProperty("user.home"), "MdCalendar"))
    }
    single { SystemLanguage { Locale.getDefault().language } }
}

/** Starts Koin once; the desktop entry point calls it before opening the window. */
fun initKoinOnce() {
    if (GlobalContext.getOrNull() == null) startKoin { modules(sharedModule, platformModule) }
}
