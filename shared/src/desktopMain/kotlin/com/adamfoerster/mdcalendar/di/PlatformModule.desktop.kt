package com.adamfoerster.mdcalendar.di

import com.adamfoerster.mdcalendar.core.data.storage.FileCacheStore
import com.adamfoerster.mdcalendar.core.data.storage.FileOutboxStore
import com.adamfoerster.mdcalendar.core.data.storage.MarkdownCalendarRepository
import com.adamfoerster.mdcalendar.core.data.storage.DesktopVaultFiles
import com.adamfoerster.mdcalendar.core.data.storage.VaultOutbox
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull
import com.adamfoerster.mdcalendar.core.data.storage.DesktopSettingsStore
import com.adamfoerster.mdcalendar.core.domain.AppSettings
import com.adamfoerster.mdcalendar.core.domain.CalendarRepository
import org.koin.core.context.GlobalContext
import org.koin.core.context.startKoin
import org.koin.dsl.module
import java.io.File
import java.util.Locale
import kotlin.time.Duration.Companion.seconds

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
        val private = settingsFile().parentFile
        MarkdownCalendarRepository(
            DesktopVaultFiles(get(), File(System.getProperty("user.home"), "MdCalendar")),
            FileCacheStore(File(private, "vault-cache.json")),
            VaultOutbox(FileOutboxStore(File(private, "outbox"))),
            get(),
            // Application-wide, so a write outlives the screen.
            CoroutineScope(SupervisorJob() + Dispatchers.IO),
            1.seconds,
        )
    }
    single { SystemLanguage { Locale.getDefault().language } }
}

/** Starts Koin once; the desktop entry point calls it before opening the window. */
fun initKoinOnce() {
    if (GlobalContext.getOrNull() == null) startKoin { modules(sharedModule, platformModule) }
}

/** Waits at most 3 s for the pending writes when the window closes; the rest is written at the next launch. */
fun flushBeforeExit() {
    runBlocking { withTimeoutOrNull(3_000) { GlobalContext.get().get<CalendarRepository>().flush() } }
}
