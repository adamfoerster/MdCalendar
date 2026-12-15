package com.adamfoerster.mdcalendar.di

import com.adamfoerster.mdcalendar.core.data.storage.AndroidCalendarRepository
import com.adamfoerster.mdcalendar.core.data.storage.SharedPrefsAppSettings
import com.adamfoerster.mdcalendar.core.domain.AppSettings
import com.adamfoerster.mdcalendar.core.domain.CalendarRepository
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module
import java.util.Locale

val platformModule = module {
    single<CalendarRepository> { AndroidCalendarRepository(androidContext()) }
    single<AppSettings> { SharedPrefsAppSettings(androidContext()) }
    single { SystemLanguage { Locale.getDefault().language } }
}
