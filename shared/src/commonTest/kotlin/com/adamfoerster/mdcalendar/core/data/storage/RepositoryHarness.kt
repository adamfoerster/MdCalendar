package com.adamfoerster.mdcalendar.core.data.storage

import com.adamfoerster.mdcalendar.core.domain.CalendarEvent
import com.adamfoerster.mdcalendar.core.domain.Today
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.job
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/** One app process over shared stores. [kill] then [open] again is a relaunch. */
class Process(val repo: MarkdownCalendarRepository, private val job: Job) {
    fun kill() = job.cancel()
}

class Disk {
    val files = FakeVaultFiles()
    val cache = MemoryCacheStore()
    val outbox = MemoryOutboxStore()

    fun TestScope.open(pause: Duration = 1.seconds): Process {
        val job = SupervisorJob(backgroundScope.coroutineContext.job)
        val repo = MarkdownCalendarRepository(
            files, cache, VaultOutbox(outbox), Today { LocalDate(2026, 12, 29) },
            CoroutineScope(backgroundScope.coroutineContext + job), pause,
        )
        return Process(repo, job)
    }

    fun TestScope.launchApp(pause: Duration = 1.seconds): MarkdownCalendarRepository = open(pause).repo
}

/** Moves virtual time and runs what is due, the background writer included. */
@OptIn(ExperimentalCoroutinesApi::class)
fun TestScope.after(millis: Long) {
    advanceTimeBy(millis)
    runCurrent()
}

fun noteText(title: String, day: Int = 20, extra: String = "", body: String = "") =
    "---\nstart: 2026-12-${day}T09:30\nend: 2026-12-${day}T10:30\n$extra---\n# $title\n$body"

fun notePath(id: String, slug: String, day: Int = 20) = "202612/2026-12-${day}_${slug}__$id.md"

fun newEvent(title: String, day: Int = 20) =
    CalendarEvent("", title, LocalDateTime(2026, 12, day, 9, 30), LocalDateTime(2026, 12, day, 10, 30))
