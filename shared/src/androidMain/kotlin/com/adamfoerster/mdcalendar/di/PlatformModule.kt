package com.adamfoerster.mdcalendar.di

import com.adamfoerster.mdcalendar.core.data.storage.FileCacheStore
import com.adamfoerster.mdcalendar.core.data.storage.FileOutboxStore
import com.adamfoerster.mdcalendar.core.data.storage.MarkdownCalendarRepository
import com.adamfoerster.mdcalendar.core.data.storage.SafVaultFiles
import com.adamfoerster.mdcalendar.core.data.storage.VaultOutbox
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlin.time.Duration.Companion.seconds
import com.adamfoerster.mdcalendar.core.data.storage.SharedPrefsAppSettings
import com.adamfoerster.mdcalendar.core.domain.AppSettings
import com.adamfoerster.mdcalendar.core.domain.CalendarRepository
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module
import java.io.File
import java.util.Locale

val platformModule = module {
    single<CalendarRepository> {
        // Not the cache dir, which the system purges; and a queue must not be restored onto another phone.
        val private = androidContext().noBackupFilesDir
        MarkdownCalendarRepository(
            SafVaultFiles(androidContext()),
            FileCacheStore(File(private, "vault-cache.json")),
            VaultOutbox(FileOutboxStore(File(private, "outbox"))),
            get(),
            // Application-wide, so a write outlives the screen.
            CoroutineScope(SupervisorJob() + Dispatchers.IO),
            1.seconds,
        )
    }
    single<AppSettings> { SharedPrefsAppSettings(androidContext()) }
    single { SystemLanguage { Locale.getDefault().language } }
}
