package com.adamfoerster.mdcalendar

import android.app.Application
import com.adamfoerster.mdcalendar.di.platformModule
import com.adamfoerster.mdcalendar.di.sharedModule
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin

class MdCalendarApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        startKoin {
            androidContext(this@MdCalendarApplication)
            modules(sharedModule, platformModule)
        }
    }
}
