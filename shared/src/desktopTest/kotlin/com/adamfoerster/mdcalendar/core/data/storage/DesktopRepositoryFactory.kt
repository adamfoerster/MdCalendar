package com.adamfoerster.mdcalendar.core.data.storage

import com.adamfoerster.mdcalendar.core.domain.Today
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.datetime.LocalDate
import java.io.File
import kotlin.time.Duration

/**
 * The desktop repository as the older tests build it: a zero pause writes before returning. The cache and the outbox sit
 * beside [defaultDir], so two instances over the same folders share them.
 *
 * Assumed desktop classes: `DesktopVaultFiles(settings, defaultDir)`, `FileCacheStore(file)`, `FileOutboxStore(dir)`.
 */
@Suppress("FunctionName")
fun DesktopCalendarRepository(settings: DesktopSettingsStore, defaultDir: File) = MarkdownCalendarRepository(
    DesktopVaultFiles(settings, defaultDir),
    FileCacheStore(defaultDir.resolveSibling("vault-cache.json")),
    VaultOutbox(FileOutboxStore(defaultDir.resolveSibling("outbox"))),
    Today { LocalDate(2026, 12, 29) },
    CoroutineScope(SupervisorJob() + Dispatchers.Unconfined),
    Duration.ZERO,
)
